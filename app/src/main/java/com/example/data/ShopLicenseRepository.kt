package com.example.data

import android.content.Context
import com.example.R
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud license & single-device activation repository.
 * Restaurant bills and menu items remain 100% local in Room for offline shops.
 */
class ShopLicenseRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    suspend fun fetchCurrentShopLicense(): Result<ShopLicense?> {
        var docPath = "shops/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "shops/$uid"
            val snapshot = db.collection("shops").document(uid).get().await()
            val license = if (snapshot.exists()) {
                snapshot.toObject(
                    ShopLicense::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            Result.success(license)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun registerNewShop(
        shopName: String,
        phone: String,
        deviceIdHash: String,
        deviceLabel: String
    ): Result<ShopLicense> {
        var docPath = "shops/unauthenticated"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Please sign in with Google first."))
            val uid = user.uid
            val email = user.email.orEmpty().trim()
            val displayName = user.displayName.orEmpty().trim().take(80)
            val cleanShopName = shopName.trim().take(80)
            val cleanPhone = phone.trim().take(20)
            val cleanLabel = deviceLabel.trim().take(80)

            require(cleanShopName.isNotEmpty()) { "Please enter your shop name." }
            require(email.length >= 3) { "Verified Google email is required." }
            require(deviceIdHash.length == 64) { "Unable to compute device fingerprint." }

            docPath = "shops/$uid"
            val trialEndsAt = System.currentTimeMillis() + TRIAL_DURATION_MILLIS
            val payload = mapOf(
                "ownerUid" to uid,
                "email" to email,
                "displayName" to displayName,
                "shopName" to cleanShopName,
                "phone" to cleanPhone,
                "deviceIdHash" to deviceIdHash,
                "deviceLabel" to cleanLabel,
                "plan" to ShopPlan.TRIAL.code,
                "status" to LicenseStatus.ACTIVE.code,
                "trialEndsAtMillis" to trialEndsAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("shops").document(uid).set(payload).await()
            val created = ShopLicense(
                id = uid,
                ownerUid = uid,
                email = email,
                displayName = displayName,
                shopName = cleanShopName,
                phone = cleanPhone,
                deviceIdHash = deviceIdHash,
                deviceLabel = cleanLabel,
                plan = ShopPlan.TRIAL.code,
                status = LicenseStatus.ACTIVE.code,
                trialEndsAtMillis = trialEndsAt
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Claims a device slot ONLY after Admin has cleared deviceIdHash to "" for a phone switch.
     */
    suspend fun claimResetDeviceSlot(
        currentLicense: ShopLicense,
        newDeviceHash: String,
        newDeviceLabel: String
    ): Result<ShopLicense> {
        var docPath = "shops/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "shops/$uid"
            val cleanLabel = newDeviceLabel.trim().take(80)
            db.collection("shops").document(uid).update(
                mapOf(
                    "deviceIdHash" to newDeviceHash,
                    "deviceLabel" to cleanLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                currentLicense.copy(
                    deviceIdHash = newDeviceHash,
                    deviceLabel = cleanLabel
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOwnContactInfo(shopName: String, phone: String): Result<Unit> {
        var docPath = "shops/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "shops/$uid"
            val cleanName = shopName.trim().take(80)
            val cleanPhone = phone.trim().take(20)
            if (cleanName.isEmpty()) return Result.success(Unit)
            db.collection("shops").document(uid).update(
                mapOf(
                    "shopName" to cleanName,
                    "phone" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin Operations (enforced by Firestore rules via verified admin email) ---

    fun observeAllShops(): Flow<List<ShopLicense>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("shops")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ShopLicense::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, "shops")
                    }
                    throw error
                }
        )
    }

    suspend fun adminUpdatePlan(shopUid: String, plan: ShopPlan): Result<Unit> {
        val docPath = "shops/$shopUid"
        return try {
            requireUserId()
            db.collection("shops").document(shopUid).update(
                mapOf(
                    "plan" to plan.code,
                    "status" to LicenseStatus.ACTIVE.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateStatus(shopUid: String, status: LicenseStatus): Result<Unit> {
        val docPath = "shops/$shopUid"
        return try {
            requireUserId()
            db.collection("shops").document(shopUid).update(
                mapOf(
                    "status" to status.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminResetDevice(shopUid: String): Result<Unit> {
        val docPath = "shops/$shopUid"
        return try {
            requireUserId()
            db.collection("shops").document(shopUid).update(
                mapOf(
                    "deviceIdHash" to "",
                    "deviceLabel" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}

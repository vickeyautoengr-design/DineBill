package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_OWNER_EMAIL = "vickeyautoengr@gmail.com"
const val TRIAL_DURATION_MILLIS = 7L * 24L * 60L * 60L * 1000L

enum class ShopPlan(val code: String) {
    TRIAL("TRIAL"),
    OFFLINE("OFFLINE"),
    SUBSCRIPTION("SUBSCRIPTION");

    companion object {
        fun fromRaw(raw: String): ShopPlan =
            entries.firstOrNull { it.code.equals(raw.trim(), ignoreCase = true) } ?: TRIAL
    }
}

enum class LicenseStatus(val code: String) {
    ACTIVE("ACTIVE"),
    SUSPENDED("SUSPENDED"),
    EXPIRED("EXPIRED");

    companion object {
        fun fromRaw(raw: String): LicenseStatus =
            entries.firstOrNull { it.code.equals(raw.trim(), ignoreCase = true) } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class ShopLicense(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val email: String = "",
    val displayName: String = "",
    val shopName: String = "",
    val phone: String = "",
    val deviceIdHash: String = "",
    val deviceLabel: String = "",
    val plan: String = ShopPlan.TRIAL.code,
    val status: String = LicenseStatus.ACTIVE.code,
    val trialEndsAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPlan: ShopPlan get() = ShopPlan.fromRaw(plan)
    val parsedStatus: LicenseStatus get() = LicenseStatus.fromRaw(status)

    fun trialDaysRemaining(nowMillis: Long = System.currentTimeMillis()): Int {
        if (parsedPlan != ShopPlan.TRIAL) return 0
        val diff = trialEndsAtMillis - nowMillis
        if (diff <= 0L) return 0
        return ((diff + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
    }

    fun isTrialExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        parsedPlan == ShopPlan.TRIAL && trialEndsAtMillis in 1..nowMillis
}

sealed interface LicenseAccessState {
    data object Checking : LicenseAccessState
    data object NeedsSignIn : LicenseAccessState
    data class NeedsRegistration(val email: String, val displayName: String) : LicenseAccessState
    data class DeviceMismatch(val license: ShopLicense) : LicenseAccessState
    data class Suspended(val license: ShopLicense) : LicenseAccessState
    data class TrialExpired(val license: ShopLicense) : LicenseAccessState
    data class Error(val message: String) : LicenseAccessState
    data class Allowed(val license: ShopLicense, val isAdmin: Boolean) : LicenseAccessState
}

fun isVerifiedAdminEmail(email: String?, isVerified: Boolean): Boolean =
    isVerified && email.orEmpty().trim().equals(ADMIN_OWNER_EMAIL, ignoreCase = true)

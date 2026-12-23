package com.example.data

import android.content.Context

/**
 * Local integrity-sealed license cache so activated shops (especially OFFLINE buyers)
 * can open and bill immediately without internet while staying locked to their single phone.
 */
class LocalLicenseCache(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(license: ShopLicense, currentDeviceHash: String) {
        val now = System.currentTimeMillis()
        val prevSeen = prefs.getLong(KEY_LAST_SEEN, 0L)
        val safeSeen = maxOf(now, prevSeen)
        val seal = computeSeal(
            uid = license.ownerUid,
            deviceHash = currentDeviceHash,
            plan = license.plan,
            status = license.status,
            trialEnds = license.trialEndsAtMillis
        )
        prefs.edit()
            .putString(KEY_UID, license.ownerUid)
            .putString(KEY_EMAIL, license.email)
            .putString(KEY_DISPLAY_NAME, license.displayName)
            .putString(KEY_SHOP_NAME, license.shopName)
            .putString(KEY_PHONE, license.phone)
            .putString(KEY_DEVICE_HASH, currentDeviceHash)
            .putString(KEY_DEVICE_LABEL, license.deviceLabel)
            .putString(KEY_PLAN, license.plan)
            .putString(KEY_STATUS, license.status)
            .putLong(KEY_TRIAL_ENDS, license.trialEndsAtMillis)
            .putLong(KEY_LAST_SEEN, safeSeen)
            .putString(KEY_SEAL, seal)
            .apply()
    }

    fun readValidFor(uid: String, currentDeviceHash: String): ShopLicense? {
        val savedUid = prefs.getString(KEY_UID, null) ?: return null
        val savedDevice = prefs.getString(KEY_DEVICE_HASH, null) ?: return null
        if (savedUid != uid || savedDevice != currentDeviceHash) return null

        val plan = prefs.getString(KEY_PLAN, ShopPlan.TRIAL.code) ?: ShopPlan.TRIAL.code
        val status = prefs.getString(KEY_STATUS, LicenseStatus.ACTIVE.code) ?: LicenseStatus.ACTIVE.code
        val trialEnds = prefs.getLong(KEY_TRIAL_ENDS, 0L)
        val savedSeal = prefs.getString(KEY_SEAL, null) ?: return null
        val expectedSeal = computeSeal(uid, currentDeviceHash, plan, status, trialEnds)
        if (savedSeal != expectedSeal) return null

        return ShopLicense(
            id = savedUid,
            ownerUid = savedUid,
            email = prefs.getString(KEY_EMAIL, "").orEmpty(),
            displayName = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty(),
            shopName = prefs.getString(KEY_SHOP_NAME, "").orEmpty(),
            phone = prefs.getString(KEY_PHONE, "").orEmpty(),
            deviceIdHash = savedDevice,
            deviceLabel = prefs.getString(KEY_DEVICE_LABEL, "").orEmpty(),
            plan = plan,
            status = status,
            trialEndsAtMillis = trialEnds
        )
    }

    fun effectiveNowMillis(): Long {
        val now = System.currentTimeMillis()
        val lastSeen = prefs.getLong(KEY_LAST_SEEN, 0L)
        val effective = maxOf(now, lastSeen)
        if (now > lastSeen) {
            prefs.edit().putLong(KEY_LAST_SEEN, now).apply()
        }
        return effective
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun computeSeal(
        uid: String,
        deviceHash: String,
        plan: String,
        status: String,
        trialEnds: Long
    ): String = DeviceIdentity.sha256Hex("dinebill-v1|$uid|$deviceHash|$plan|$status|$trialEnds")

    companion object {
        private const val PREFS_NAME = "dinebill_license_prefs"
        private const val KEY_UID = "uid"
        private const val KEY_EMAIL = "email"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_SHOP_NAME = "shop_name"
        private const val KEY_PHONE = "phone"
        private const val KEY_DEVICE_HASH = "device_hash"
        private const val KEY_DEVICE_LABEL = "device_label"
        private const val KEY_PLAN = "plan"
        private const val KEY_STATUS = "status"
        private const val KEY_TRIAL_ENDS = "trial_ends"
        private const val KEY_LAST_SEEN = "last_seen"
        private const val KEY_SEAL = "seal"
    }
}

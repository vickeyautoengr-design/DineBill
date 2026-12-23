package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest

/**
 * Generates a privacy-safe SHA-256 device lock fingerprint using ANDROID_ID
 * (scoped per device + app signing key, zero extra permissions required).
 */
object DeviceIdentity {
    @SuppressLint("HardwareIds")
    fun deviceIdHash(context: Context): String {
        val rawId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ).orEmpty().ifBlank { "fallback-${Build.BOARD}-${Build.MODEL}" }
        return sha256Hex("dinebill-device:$rawId")
    }

    fun deviceLabel(): String {
        val maker = Build.MANUFACTURER.orEmpty().trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        val model = Build.MODEL.orEmpty().trim()
        val combined = when {
            maker.isBlank() && model.isBlank() -> "Android Phone"
            model.startsWith(maker, ignoreCase = true) -> model
            else -> "$maker $model".trim()
        }
        return combined.take(80)
    }

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(bytes.size * 2) {
            for (b in bytes) {
                append(String.format("%02x", b))
            }
        }
    }
}

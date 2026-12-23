package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.ADMIN_OWNER_EMAIL
import com.example.data.ShopLicense
import com.example.ui.components.Button3D
import com.example.ui.components.TactilePalettes
import com.example.ui.theme.JetBrainsMono

@Composable
fun LicenseCheckingScreen() {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEAF0ED))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 6.dp,
            modifier = Modifier.padding(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF0E7D54),
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = strings.licenseCheckingText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun GoogleActivationScreen(
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEAF0ED))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Language toggle top-right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button3D(
                text = if (currentLanguage == AppLanguage.ENGLISH) "தமிழ்" else "English",
                icon = Icons.Rounded.Translate,
                palette = TactilePalettes.RoyalBlue,
                height = 38.dp,
                depth = 3.dp,
                cornerRadius = 11.dp,
                onClick = onToggleLanguage,
                modifier = Modifier.width(116.dp),
                testTag = "activation_language_toggle"
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 60.dp, start = 18.dp, end = 18.dp, bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .border(1.dp, Color(0xFFD5E0DA), RoundedCornerShape(26.dp))
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Branded Hero Badge
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF149E6A), Color(0xFF0A6644))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = "DineBill",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "DineBill",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0E4D36)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.activationTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.activationSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(18.dp))

                    // 3 Clear Value Highlights
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActivationBenefitRow(
                            icon = Icons.Rounded.VerifiedUser,
                            tint = Color(0xFF0E7D54),
                            bgTint = Color(0xFFECF9F2),
                            text = strings.activationPointOneTime
                        )
                        ActivationBenefitRow(
                            icon = Icons.Rounded.PhoneAndroid,
                            tint = Color(0xFF2B56D1),
                            bgTint = Color(0xFFEEF3FF),
                            text = strings.activationPointDeviceLock
                        )
                        ActivationBenefitRow(
                            icon = Icons.Rounded.Security,
                            tint = Color(0xFF723CC9),
                            bgTint = Color(0xFFF3ECFC),
                            text = strings.activationPointLocalData
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = Color(0xFFFFF0F0),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFEFAFAF), RoundedCornerShape(12.dp))
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB3261E),
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Button3D(
                        text = if (isLoading) strings.signingIn else strings.signInWithGoogleButton,
                        icon = Icons.Rounded.CloudDone,
                        palette = TactilePalettes.Emerald,
                        enabled = !isLoading,
                        height = 50.dp,
                        depth = 5.dp,
                        cornerRadius = 15.dp,
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            launchGoogleSignIn(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "google_sign_in_button"
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = strings.activationFooterHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivationBenefitRow(
    icon: ImageVector,
    tint: Color,
    bgTint: Color,
    text: String
) {
    Surface(
        color = bgTint,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, tint.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1F2E28)
            )
        }
    }
}

@Composable
fun ShopRegistrationScreen(
    email: String,
    defaultShopName: String,
    deviceLabel: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onSubmit: (shopName: String, phone: String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    var shopName by remember(defaultShopName) { mutableStateOf(defaultShopName) }
    var phone by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEAF0ED))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(18.dp)
                .border(1.dp, Color(0xFFD5E0DA), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFECF9F2)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = Color(0xFF0E7D54),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.registerShopTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = email,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = strings.registerShopSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = shopName,
                    onValueChange = { if (it.length <= 80) shopName = it },
                    label = { Text(strings.restaurantNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 20) phone = it },
                    label = { Text(strings.phoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    color = Color(0xFFEEF3FF),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFCAD6F7), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color(0xFF2B56D1),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.deviceLockNote(deviceLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF1A3A9C)
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB3261E)
                    )
                }

                Button3D(
                    text = if (isSubmitting) strings.activatingText else strings.activateShopButton,
                    icon = Icons.Rounded.CheckCircle,
                    palette = TactilePalettes.Emerald,
                    enabled = !isSubmitting && shopName.isNotBlank(),
                    height = 48.dp,
                    depth = 4.dp,
                    onClick = { onSubmit(shopName.trim(), phone.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "activate_shop_button"
                )

                Button3D(
                    text = strings.signOutButton,
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    palette = TactilePalettes.Neutral,
                    enabled = !isSubmitting,
                    height = 42.dp,
                    depth = 3.dp,
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "registration_sign_out_button"
                )
            }
        }
    }
}

enum class LicenseBlockReason { DEVICE_MISMATCH, SUSPENDED, TRIAL_EXPIRED, ERROR }

@Composable
fun LicenseBlockedScreen(
    reason: LicenseBlockReason,
    license: ShopLicense?,
    errorMessage: String? = null,
    onRetry: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val (icon, accent, title, body) = when (reason) {
        LicenseBlockReason.DEVICE_MISMATCH -> Quad(
            Icons.Rounded.Lock,
            Color(0xFFD96414),
            strings.deviceMismatchTitle,
            strings.deviceMismatchBody(license?.deviceLabel?.ifBlank { "another phone" } ?: "another phone")
        )
        LicenseBlockReason.SUSPENDED -> Quad(
            Icons.Rounded.Block,
            Color(0xFFC5322C),
            strings.licenseSuspendedTitle,
            strings.licenseSuspendedBody
        )
        LicenseBlockReason.TRIAL_EXPIRED -> Quad(
            Icons.Rounded.HourglassTop,
            Color(0xFF723CC9),
            strings.trialExpiredTitle,
            strings.trialExpiredBody
        )
        LicenseBlockReason.ERROR -> Quad(
            Icons.Rounded.Refresh,
            Color(0xFF2B56D1),
            strings.activationCheckFailedTitle,
            errorMessage ?: strings.activationCheckFailedBody
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEAF0ED))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .padding(20.dp)
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF394943),
                    textAlign = TextAlign.Center
                )
                if (license != null && license.email.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${license.shopName.ifBlank { "Shop" }} • ${license.email}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Admin: $ADMIN_OWNER_EMAIL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(18.dp))
                Button3D(
                    text = strings.retryCheckButton,
                    icon = Icons.Rounded.Refresh,
                    palette = TactilePalettes.RoyalBlue,
                    height = 46.dp,
                    depth = 4.dp,
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "license_retry_button"
                )
                Spacer(Modifier.height(10.dp))
                Button3D(
                    text = strings.signOutButton,
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    palette = TactilePalettes.Neutral,
                    height = 42.dp,
                    depth = 3.dp,
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "license_sign_out_button"
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

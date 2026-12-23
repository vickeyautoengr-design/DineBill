package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.LicenseStatus
import com.example.data.ShopLicense
import com.example.data.ShopLicenseRepository
import com.example.data.ShopPlan
import com.example.ui.components.Button3D
import com.example.ui.components.TactilePalettes
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Built-in Admin Shop Manager visible ONLY to the verified owner email.
 * Shares the exact same Firestore `/shops` collection your future website Admin Panel will read.
 */
@Composable
fun AdminShopsDialog(
    repository: ShopLicenseRepository,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var shops by remember { mutableStateOf<List<ShopLicense>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var busyUid by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(repository) {
        repository.observeAllShops()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                isLoading = false
                errorMsg = error.localizedMessage ?: "Failed to load shops."
            }
            .collect { list ->
                shops = list
                isLoading = false
                errorMsg = null
            }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = Color(0xFF723CC9),
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.adminShopsTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${shops.size} registered",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                Spacer(Modifier.height(10.dp))

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color(0xFF723CC9))
                        }
                    }
                    errorMsg != null -> {
                        Text(
                            text = errorMsg!!,
                            color = Color(0xFFB3261E),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                    shops.isEmpty() -> {
                        Text(
                            text = strings.adminNoShops,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 460.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(shops, key = { it.id.ifEmpty { it.ownerUid } }) { shop ->
                                val uid = shop.ownerUid.ifEmpty { shop.id }
                                val isBusy = busyUid == uid
                                val isSuspended = shop.parsedStatus == LicenseStatus.SUSPENDED
                                val planColor = when (shop.parsedPlan) {
                                    ShopPlan.OFFLINE -> Color(0xFF0E7D54)
                                    ShopPlan.SUBSCRIPTION -> Color(0xFF2B56D1)
                                    ShopPlan.TRIAL -> Color(0xFFD96414)
                                }

                                Surface(
                                    color = Color(0xFFF6F9F7),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, Color(0xFFD5E0DA), RoundedCornerShape(16.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = shop.shopName.ifBlank { "Unnamed Shop" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                color = planColor.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = if (isSuspended) "BLOCKED" else shop.plan,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSuspended) Color(0xFFC5322C) else planColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = shop.email,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (shop.phone.isNotBlank()) {
                                            Text(
                                                text = "Ph: ${shop.phone}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.PhoneAndroid,
                                                contentDescription = null,
                                                tint = Color(0xFF4F5E58),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (shop.deviceIdHash.isBlank()) {
                                                    "Device reset — waiting for new phone"
                                                } else {
                                                    "Locked: ${shop.deviceLabel.ifBlank { "Phone" }}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (shop.deviceIdHash.isBlank()) Color(0xFFD96414) else Color(0xFF394943)
                                            )
                                        }

                                        Spacer(Modifier.height(2.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Button3D(
                                                text = "Offline",
                                                palette = if (shop.parsedPlan == ShopPlan.OFFLINE) TactilePalettes.Emerald else TactilePalettes.Neutral,
                                                enabled = !isBusy,
                                                height = 34.dp,
                                                depth = 2.dp,
                                                cornerRadius = 9.dp,
                                                onClick = {
                                                    scope.launch {
                                                        busyUid = uid
                                                        repository.adminUpdatePlan(uid, ShopPlan.OFFLINE)
                                                            .onSuccess { onShowToast("${shop.shopName} → OFFLINE") }
                                                            .onFailure { onShowToast(it.localizedMessage ?: "Failed") }
                                                        busyUid = null
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            Button3D(
                                                text = "Sub",
                                                palette = if (shop.parsedPlan == ShopPlan.SUBSCRIPTION) TactilePalettes.RoyalBlue else TactilePalettes.Neutral,
                                                enabled = !isBusy,
                                                height = 34.dp,
                                                depth = 2.dp,
                                                cornerRadius = 9.dp,
                                                onClick = {
                                                    scope.launch {
                                                        busyUid = uid
                                                        repository.adminUpdatePlan(uid, ShopPlan.SUBSCRIPTION)
                                                            .onSuccess { onShowToast("${shop.shopName} → SUBSCRIPTION") }
                                                            .onFailure { onShowToast(it.localizedMessage ?: "Failed") }
                                                        busyUid = null
                                                    }
                                                },
                                                modifier = Modifier.weight(0.9f)
                                            )
                                            Button3D(
                                                text = "Reset",
                                                icon = Icons.Rounded.PhonelinkErase,
                                                palette = TactilePalettes.Saffron,
                                                enabled = !isBusy && shop.deviceIdHash.isNotBlank(),
                                                height = 34.dp,
                                                depth = 2.dp,
                                                cornerRadius = 9.dp,
                                                onClick = {
                                                    scope.launch {
                                                        busyUid = uid
                                                        repository.adminResetDevice(uid)
                                                            .onSuccess { onShowToast("Device unlocked for ${shop.shopName}") }
                                                            .onFailure { onShowToast(it.localizedMessage ?: "Failed") }
                                                        busyUid = null
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        Button3D(
                                            text = if (isSuspended) "Activate Shop" else "Block Shop",
                                            icon = if (isSuspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                            palette = if (isSuspended) TactilePalettes.Emerald else TactilePalettes.CoralRed,
                                            enabled = !isBusy,
                                            height = 34.dp,
                                            depth = 2.dp,
                                            cornerRadius = 9.dp,
                                            onClick = {
                                                scope.launch {
                                                    busyUid = uid
                                                    val next = if (isSuspended) LicenseStatus.ACTIVE else LicenseStatus.SUSPENDED
                                                    repository.adminUpdateStatus(uid, next)
                                                        .onSuccess { onShowToast("${shop.shopName} → ${next.code}") }
                                                        .onFailure { onShowToast(it.localizedMessage ?: "Failed") }
                                                    busyUid = null
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

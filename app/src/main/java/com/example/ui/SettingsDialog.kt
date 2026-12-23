package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.RestaurantSettings
import com.example.data.ShopLicense
import com.example.data.ShopPlan
import com.example.data.formatGstPercent
import com.example.data.todayDateKey
import com.example.ui.components.Button3D
import com.example.ui.components.TactilePalettes
import com.example.ui.theme.JetBrainsMono
import com.example.util.BackupAndExportManager
import com.example.util.PairedPrinter
import com.example.util.ThermalPrinterManager
import kotlinx.coroutines.launch
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Lock

@Composable
fun RestaurantSettingsDialog(
    settings: RestaurantSettings,
    currentLanguage: AppLanguage,
    isSaving: Boolean,
    billCount: Int,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
    onSave: (RestaurantSettings) -> Unit,
    onBuildBackupJson: suspend () -> Result<String>,
    onRestoreBackupJson: (String) -> Unit,
    onBuildAllBillsCsv: () -> String,
    onShowToast: (String) -> Unit,
    shopLicense: ShopLicense? = null,
    isAdmin: Boolean = false,
    onOpenAdminShops: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Shop & GST, 1 = Printer, 2 = Backup

    var name by remember(settings) { mutableStateOf(settings.restaurantName) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var footer by remember(settings) { mutableStateOf(settings.receiptFooter) }

    var gstEnabled by remember(settings) { mutableStateOf(settings.gstEnabled) }
    var gstPercentText by remember(settings) { mutableStateOf(formatGstPercent(settings.gstPercent)) }
    var gstNumber by remember(settings) { mutableStateOf(settings.gstNumber) }

    var paperWidthMm by remember(settings) { mutableIntStateOf(settings.thermalPaperWidthMm) }
    var printerAddress by remember(settings) { mutableStateOf(settings.thermalPrinterAddress) }
    var printerName by remember(settings) { mutableStateOf(settings.thermalPrinterName) }
    var shopPlanLabel by remember(settings) { mutableStateOf(settings.shopPlanLabel) }
    var supportPhone by remember(settings) { mutableStateOf(settings.supportPhone) }

    var showPrinterPicker by remember { mutableStateOf(false) }
    var pairedPrinters by remember { mutableStateOf<List<PairedPrinter>>(emptyList()) }
    var isTestingPrint by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    fun openPairedPrinterPicker() {
        ThermalPrinterManager.listPairedPrinters(context)
            .onSuccess { list ->
                if (list.isEmpty()) {
                    onShowToast(strings.noPairedPrintersHint)
                } else {
                    pairedPrinters = list
                    showPrinterPicker = true
                }
            }
            .onFailure { e ->
                onShowToast(e.localizedMessage ?: strings.noPairedPrintersHint)
            }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            openPairedPrinterPicker()
        } else {
            onShowToast(strings.bluetoothPermissionNeeded)
        }
    }

    val backupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonResult = onBuildBackupJson()
                jsonResult.onSuccess { json ->
                    BackupAndExportManager.writeTextToUri(context, uri, json)
                        .onSuccess { onShowToast(strings.backupSavedToast) }
                        .onFailure { e -> onShowToast(e.localizedMessage ?: "Backup failed") }
                }.onFailure { e ->
                    onShowToast(e.localizedMessage ?: "Backup failed")
                }
            }
        }
    }

    val restoreOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                BackupAndExportManager.readTextFromUri(context, uri)
                    .onSuccess { raw -> pendingRestoreJson = raw }
                    .onFailure { e -> onShowToast(e.localizedMessage ?: "Could not read file") }
            }
        }
    }

    val csvCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = onBuildAllBillsCsv()
                BackupAndExportManager.writeTextToUri(context, uri, csv)
                    .onSuccess { onShowToast(strings.csvExportedToast(billCount)) }
                    .onFailure { e -> onShowToast(e.localizedMessage ?: "CSV export failed") }
            }
        }
    }

    fun buildCurrentSettings(): RestaurantSettings {
        val parsedGst = gstPercentText.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 5.0
        return settings.copy(
            restaurantName = name.trim().ifEmpty { "DineBill Kitchen" },
            address = address.trim(),
            phone = phone.trim(),
            receiptFooter = footer.trim(),
            gstEnabled = gstEnabled,
            gstPercent = parsedGst,
            gstNumber = gstNumber.trim().uppercase(),
            thermalPaperWidthMm = if (paperWidthMm == 80) 80 else 58,
            thermalPrinterAddress = printerAddress.trim(),
            thermalPrinterName = printerName.trim(),
            shopPlanLabel = shopPlanLabel.ifBlank { "Free" },
            supportPhone = supportPhone.trim()
        )
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 22.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.restaurantSettingsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onDismiss, enabled = !isSaving) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 3D Tab Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button3D(
                        text = strings.tabShopInfo,
                        palette = if (selectedTab == 0) TactilePalettes.Emerald else TactilePalettes.Neutral,
                        height = 38.dp,
                        depth = 3.dp,
                        cornerRadius = 11.dp,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1.1f),
                        testTag = "settings_tab_shop"
                    )
                    Button3D(
                        text = strings.tabPrinter,
                        palette = if (selectedTab == 1) TactilePalettes.RoyalBlue else TactilePalettes.Neutral,
                        height = 38.dp,
                        depth = 3.dp,
                        cornerRadius = 11.dp,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f),
                        testTag = "settings_tab_printer"
                    )
                    Button3D(
                        text = strings.tabBackup,
                        palette = if (selectedTab == 2) TactilePalettes.Plum else TactilePalettes.Neutral,
                        height = 38.dp,
                        depth = 3.dp,
                        cornerRadius = 11.dp,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.weight(1f),
                        testTag = "settings_tab_backup"
                    )
                }

                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            // Language Selector
                            Text(
                                text = strings.languageLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button3D(
                                    text = AppLanguage.ENGLISH.nativeLabel,
                                    palette = if (currentLanguage == AppLanguage.ENGLISH) {
                                        TactilePalettes.RoyalBlue
                                    } else {
                                        TactilePalettes.Neutral
                                    },
                                    height = 42.dp,
                                    depth = 3.dp,
                                    onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "select_language_english"
                                )
                                Button3D(
                                    text = AppLanguage.TAMIL.nativeLabel,
                                    palette = if (currentLanguage == AppLanguage.TAMIL) {
                                        TactilePalettes.RoyalBlue
                                    } else {
                                        TactilePalettes.Neutral
                                    },
                                    height = 42.dp,
                                    depth = 3.dp,
                                    onClick = { onSelectLanguage(AppLanguage.TAMIL) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "select_language_tamil"
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                            OutlinedTextField(
                                value = name,
                                onValueChange = { if (it.length <= 80) name = it },
                                label = { Text(strings.restaurantNameLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = address,
                                onValueChange = { if (it.length <= 200) address = it },
                                label = { Text(strings.addressLabel) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { if (it.length <= 20) phone = it },
                                label = { Text(strings.phoneLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = footer,
                                onValueChange = { if (it.length <= 120) footer = it },
                                label = { Text(strings.receiptFooterLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                            // GST Section
                            Text(
                                text = strings.gstSectionTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0E7D54)
                            )
                            Surface(
                                color = Color(0xFFF1FBF6),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFFC5E3D5), RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.enableGstLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = gstEnabled,
                                        onCheckedChange = { gstEnabled = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = Color(0xFF0E7D54)
                                        ),
                                        modifier = Modifier.testTag("gst_toggle_switch")
                                    )
                                }
                            }
                            if (gstEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf("5", "12", "18").forEach { pct ->
                                        FilterChip(
                                            selected = gstPercentText == pct,
                                            onClick = { gstPercentText = pct },
                                            label = { Text("$pct%") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = Color(0xFF0E7D54),
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = gstPercentText,
                                    onValueChange = { next ->
                                        if (next.matches(Regex("^\\d{0,2}\\.?\\d{0,1}$"))) {
                                            gstPercentText = next
                                        }
                                    },
                                    label = { Text(strings.gstPercentLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = gstNumber,
                                    onValueChange = { if (it.length <= 20) gstNumber = it.uppercase() },
                                    label = { Text(strings.gstinLabel) },
                                    placeholder = { Text(strings.gstinPlaceholder) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        1 -> {
                            Text(
                                text = strings.thermalPrinterSectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2B56D1)
                            )
                            Text(
                                text = strings.paperWidthLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button3D(
                                    text = "58mm",
                                    palette = if (paperWidthMm == 58) TactilePalettes.RoyalBlue else TactilePalettes.Neutral,
                                    height = 44.dp,
                                    depth = 3.dp,
                                    onClick = { paperWidthMm = 58 },
                                    modifier = Modifier.weight(1f),
                                    testTag = "paper_width_58"
                                )
                                Button3D(
                                    text = "80mm",
                                    palette = if (paperWidthMm == 80) TactilePalettes.RoyalBlue else TactilePalettes.Neutral,
                                    height = 44.dp,
                                    depth = 3.dp,
                                    onClick = { paperWidthMm = 80 },
                                    modifier = Modifier.weight(1f),
                                    testTag = "paper_width_80"
                                )
                            }

                            Surface(
                                color = Color(0xFFF1F5FF),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFFCAD6F7), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        tint = Color(0xFF2B56D1),
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.selectedPrinterLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (printerName.isNotBlank()) printerName else strings.noPrinterSelected,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (printerAddress.isNotBlank()) {
                                            Text(
                                                text = printerAddress,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (printerAddress.isNotBlank()) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF0E7D54)
                                        )
                                    }
                                }
                            }

                            Button3D(
                                text = strings.selectPrinterButton,
                                icon = Icons.Rounded.Bluetooth,
                                palette = TactilePalettes.RoyalBlue,
                                height = 46.dp,
                                depth = 4.dp,
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                        !ThermalPrinterManager.hasBluetoothPermission(context)
                                    ) {
                                        btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                    } else {
                                        openPairedPrinterPicker()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "pick_thermal_printer_button"
                            )

                            Button3D(
                                text = if (isTestingPrint) strings.printingThermal else strings.testPrintButton,
                                icon = Icons.Outlined.Print,
                                palette = TactilePalettes.Emerald,
                                enabled = printerAddress.isNotBlank() && !isTestingPrint,
                                height = 46.dp,
                                depth = 4.dp,
                                onClick = {
                                    scope.launch {
                                        isTestingPrint = true
                                        val res = ThermalPrinterManager.printTestReceipt(
                                            context = context,
                                            settings = buildCurrentSettings()
                                        )
                                        isTestingPrint = false
                                        res.onSuccess { onShowToast(strings.thermalPrintSuccess) }
                                            .onFailure { e -> onShowToast(e.localizedMessage ?: "Print failed") }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "test_thermal_print_button"
                            )

                            Text(
                                text = strings.noPairedPrintersHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        2 -> {
                            Text(
                                text = strings.backupSectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF723CC9)
                            )
                            Button3D(
                                text = strings.backupDataButton,
                                icon = Icons.Outlined.CloudUpload,
                                palette = TactilePalettes.Emerald,
                                height = 46.dp,
                                depth = 4.dp,
                                onClick = {
                                    backupCreateLauncher.launch("dinebill-backup-${todayDateKey()}.json")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "backup_json_button"
                            )
                            Button3D(
                                text = strings.restoreDataButton,
                                icon = Icons.Outlined.CloudDownload,
                                palette = TactilePalettes.Saffron,
                                height = 46.dp,
                                depth = 4.dp,
                                onClick = {
                                    restoreOpenLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "restore_json_button"
                            )
                            Button3D(
                                text = strings.exportAllCsvButton,
                                icon = Icons.Outlined.TableChart,
                                palette = TactilePalettes.RoyalBlue,
                                height = 46.dp,
                                depth = 4.dp,
                                onClick = {
                                    csvCreateLauncher.launch("dinebill-bills-${todayDateKey()}.csv")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "export_all_csv_button"
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Text(
                                text = strings.shopPlanSectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0E7D54)
                            )
                            Text(
                                text = strings.shopPlanLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Free", "Trial", "Basic", "Pro").forEach { plan ->
                                    FilterChip(
                                        selected = shopPlanLabel.equals(plan, ignoreCase = true),
                                        onClick = { shopPlanLabel = plan },
                                        label = { Text(plan) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF723CC9),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = supportPhone,
                                onValueChange = { if (it.length <= 20) supportPhone = it },
                                label = { Text(strings.supportPhoneLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = strings.shopPlanNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (shopLicense != null) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                Text(
                                    text = strings.accountLicenseTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1A3A9C)
                                )
                                Surface(
                                    color = Color(0xFFF1F5FF),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, Color(0xFFCAD6F7), RoundedCornerShape(14.dp))
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = shopLicense.plan,
                                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = when (shopLicense.parsedPlan) {
                                                    ShopPlan.OFFLINE -> Color(0xFF0E7D54)
                                                    ShopPlan.SUBSCRIPTION -> Color(0xFF2B56D1)
                                                    ShopPlan.TRIAL -> Color(0xFFD96414)
                                                }
                                            )
                                            if (shopLicense.parsedPlan == ShopPlan.TRIAL) {
                                                Text(
                                                    text = "${shopLicense.trialDaysRemaining()} days left",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFD96414),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Text(
                                            text = shopLicense.email,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = Color(0xFF2B56D1),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Locked: ${shopLicense.deviceLabel.ifBlank { "This Phone" }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF1A3A9C)
                                            )
                                        }
                                    }
                                }

                                if (isAdmin) {
                                    Button3D(
                                        text = strings.manageShopsAdminButton,
                                        icon = Icons.Rounded.AdminPanelSettings,
                                        palette = TactilePalettes.Plum,
                                        height = 44.dp,
                                        depth = 3.dp,
                                        onClick = {
                                            onDismiss()
                                            onOpenAdminShops()
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "open_admin_shops_button"
                                    )
                                }

                                Button3D(
                                    text = strings.signOutButton,
                                    icon = Icons.AutoMirrored.Rounded.Logout,
                                    palette = TactilePalettes.Neutral,
                                    height = 42.dp,
                                    depth = 3.dp,
                                    onClick = {
                                        onDismiss()
                                        onSignOut()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "settings_sign_out_button"
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button3D(
                        text = strings.close,
                        palette = TactilePalettes.Neutral,
                        enabled = !isSaving,
                        height = 46.dp,
                        depth = 3.dp,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    Button3D(
                        text = if (isSaving) strings.saving else strings.save,
                        palette = TactilePalettes.Emerald,
                        enabled = !isSaving && name.isNotBlank(),
                        height = 46.dp,
                        depth = 4.dp,
                        onClick = { onSave(buildCurrentSettings()) },
                        modifier = Modifier.weight(1.3f),
                        testTag = "save_settings_button"
                    )
                }
            }
        }
    }

    if (showPrinterPicker) {
        AlertDialog(
            onDismissRequest = { showPrinterPicker = false },
            containerColor = Color.White,
            title = { Text(strings.choosePrinterTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pairedPrinters.forEach { printer ->
                        Surface(
                            color = Color(0xFFF3F7F5),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFD0DDD6), RoundedCornerShape(12.dp))
                                .clickable {
                                    printerName = printer.name
                                    printerAddress = printer.address
                                    showPrinterPicker = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(printer.name, fontWeight = FontWeight.Bold)
                                Text(
                                    printer.address,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrinterPicker = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    pendingRestoreJson?.let { raw ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            containerColor = Color.White,
            title = { Text(strings.restoreConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.restoreConfirmBody) },
            confirmButton = {
                Button3D(
                    text = strings.restoreAction,
                    palette = TactilePalettes.Saffron,
                    height = 42.dp,
                    depth = 3.dp,
                    onClick = {
                        pendingRestoreJson = null
                        onRestoreBackupJson(raw)
                    },
                    modifier = Modifier.width(126.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

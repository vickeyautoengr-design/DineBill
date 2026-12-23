package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.credentials.CredentialManager
import com.example.data.DeviceIdentity
import com.example.data.LicenseAccessState
import com.example.data.LicenseStatus
import com.example.data.LocalLicenseCache
import com.example.data.ShopLicense
import com.example.data.ShopLicenseRepository
import com.example.data.ShopPlan
import com.example.data.isVerifiedAdminEmail
import com.example.ui.AdminShopsDialog
import com.example.ui.GoogleActivationScreen
import com.example.ui.LicenseBlockReason
import com.example.ui.LicenseBlockedScreen
import com.example.ui.LicenseCheckingScreen
import com.example.ui.ShopRegistrationScreen
import com.example.ui.attemptSilentGoogleSignIn
import com.example.ui.signOutGoogleAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.RestaurantRepository
import com.example.data.RestaurantSettings
import com.example.data.UiState
import com.example.ui.AppLanguage
import com.example.ui.AppStrings
import com.example.ui.BillHistoryScreen
import com.example.ui.BillingScreen
import com.example.ui.DashboardScreen
import com.example.ui.LocalAppLanguage
import com.example.ui.LocalAppStrings
import com.example.ui.MainViewModel
import com.example.ui.MenuManagementScreen
import com.example.ui.PaymentBottomSheet
import com.example.ui.ReceiptDialog
import com.example.ui.ReportsScreen
import com.example.ui.RestaurantSettingsDialog
import com.example.ui.stringsForLanguage
import com.example.ui.theme.DineBillTheme

private enum class AppTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    DASHBOARD(Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_home"),
    BILLING(Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale, "nav_billing"),
    MENU(Icons.Rounded.RestaurantMenu, Icons.Outlined.RestaurantMenu, "nav_menu"),
    REPORTS(Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    HISTORY(Icons.Rounded.History, Icons.Outlined.History, "nav_history");

    fun label(strings: AppStrings): String = when (this) {
        DASHBOARD -> strings.navHome
        BILLING -> strings.navBill
        MENU -> strings.navMenu
        REPORTS -> strings.navReports
        HISTORY -> strings.navHistory
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DineBillTheme {
                DineBillAuthAndLicenseGate()
            }
        }
    }
}

@Composable
private fun DineBillAuthAndLicenseGate() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val licenseRepo = remember(context) { ShopLicenseRepository(context) }
    val licenseCache = remember(context) { LocalLicenseCache(context) }
    val deviceHash = remember(context) { DeviceIdentity.deviceIdHash(context) }
    val deviceLabel = remember { DeviceIdentity.deviceLabel() }

    var currentLanguage by remember { mutableStateOf(AppLanguage.load(context)) }
    val strings = remember(currentLanguage) { stringsForLanguage(currentLanguage) }
    val setLanguage: (AppLanguage) -> Unit = { lang ->
        currentLanguage = lang
        AppLanguage.save(context, lang)
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var silentCheckDone by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptSilentGoogleSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    silentCheckDone = true
                },
                onUnauthenticated = {
                    silentCheckDone = true
                }
            )
        }
    }

    val performSignOut: () -> Unit = {
        licenseCache.clear()
        signOutGoogleAccount(credentialManager, scope) {
            currentUser = null
        }
    }

    CompositionLocalProvider(
        LocalAppLanguage provides currentLanguage,
        LocalAppStrings provides strings
    ) {
        val user = currentUser
        if (user == null) {
            if (!silentCheckDone) {
                LicenseCheckingScreen()
            } else {
                GoogleActivationScreen(
                    currentLanguage = currentLanguage,
                    onToggleLanguage = { setLanguage(currentLanguage.toggled()) },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            }
        } else {
            val uid = user.uid
            val isAdmin = isVerifiedAdminEmail(user.email, user.isEmailVerified)
            key(uid) {
                var accessState by remember { mutableStateOf<LicenseAccessState>(LicenseAccessState.Checking) }
                var refreshTrigger by remember { mutableStateOf(0) }
                var isRegistering by remember { mutableStateOf(false) }
                var registrationError by remember { mutableStateOf<String?>(null) }

                fun evaluateLicense(license: ShopLicense, hasAdminAccess: Boolean): LicenseAccessState {
                    if (license.deviceIdHash.isNotBlank() && license.deviceIdHash != deviceHash) {
                        return if (hasAdminAccess) {
                            LicenseAccessState.Allowed(license, isAdmin = true)
                        } else {
                            LicenseAccessState.DeviceMismatch(license)
                        }
                    }
                    if (!hasAdminAccess) {
                        if (license.parsedStatus == LicenseStatus.SUSPENDED) {
                            return LicenseAccessState.Suspended(license)
                        }
                        if (license.parsedStatus == LicenseStatus.EXPIRED ||
                            license.isTrialExpired(licenseCache.effectiveNowMillis())
                        ) {
                            return LicenseAccessState.TrialExpired(license)
                        }
                    }
                    return LicenseAccessState.Allowed(license, isAdmin = hasAdminAccess)
                }

                LaunchedEffect(uid, refreshTrigger) {
                    val cached = licenseCache.readValidFor(uid, deviceHash)
                    if (cached != null) {
                        val cachedEval = evaluateLicense(cached, isAdmin)
                        accessState = cachedEval
                    } else {
                        accessState = LicenseAccessState.Checking
                    }

                    // Background/online verification against Firestore `/shops/{uid}`
                    val remoteResult = licenseRepo.fetchCurrentShopLicense()
                    remoteResult.onSuccess { remote ->
                        if (remote == null) {
                            if (cached == null) {
                                accessState = LicenseAccessState.NeedsRegistration(
                                    email = user.email.orEmpty(),
                                    displayName = user.displayName.orEmpty()
                                )
                            }
                        } else if (remote.deviceIdHash.isBlank()) {
                            // Admin cleared device lock — claim this phone slot once!
                            licenseRepo.claimResetDeviceSlot(remote, deviceHash, deviceLabel)
                                .onSuccess { claimed ->
                                    licenseCache.save(claimed, deviceHash)
                                    accessState = evaluateLicense(claimed, isAdmin)
                                }
                                .onFailure { err ->
                                    if (cached == null) {
                                        accessState = LicenseAccessState.Error(
                                            err.localizedMessage ?: strings.activationCheckFailedBody
                                        )
                                    }
                                }
                        } else {
                            val evaluated = evaluateLicense(remote, isAdmin)
                            if (evaluated is LicenseAccessState.Allowed) {
                                licenseCache.save(remote, deviceHash)
                            } else if (evaluated is LicenseAccessState.DeviceMismatch ||
                                evaluated is LicenseAccessState.Suspended ||
                                evaluated is LicenseAccessState.TrialExpired
                            ) {
                                licenseCache.clear()
                            }
                            accessState = evaluated
                        }
                    }.onFailure { err ->
                        if (cached == null) {
                            accessState = LicenseAccessState.Error(
                                err.localizedMessage ?: strings.activationCheckFailedBody
                            )
                        }
                    }
                }

                when (val state = accessState) {
                    LicenseAccessState.Checking -> LicenseCheckingScreen()
                    LicenseAccessState.NeedsSignIn -> GoogleActivationScreen(
                        currentLanguage = currentLanguage,
                        onToggleLanguage = { setLanguage(currentLanguage.toggled()) },
                        onAuthSuccess = { refreshTrigger++ }
                    )
                    is LicenseAccessState.NeedsRegistration -> ShopRegistrationScreen(
                        email = state.email,
                        defaultShopName = "",
                        deviceLabel = deviceLabel,
                        isSubmitting = isRegistering,
                        errorMessage = registrationError,
                        onSubmit = { shopName, phone ->
                            scope.launch {
                                isRegistering = true
                                registrationError = null
                                licenseRepo.registerNewShop(
                                    shopName = shopName,
                                    phone = phone,
                                    deviceIdHash = deviceHash,
                                    deviceLabel = deviceLabel
                                ).onSuccess { created ->
                                    licenseCache.save(created, deviceHash)
                                    // Seed shop name & phone into local Room settings immediately
                                    val localRepo = RestaurantRepository(context)
                                    val currentSettings = RestaurantSettings(
                                        restaurantName = shopName,
                                        phone = phone,
                                        shopPlanLabel = created.plan
                                    )
                                    localRepo.updateSettings(currentSettings)
                                    accessState = LicenseAccessState.Allowed(created, isAdmin = isAdmin)
                                }.onFailure { err ->
                                    registrationError = err.localizedMessage ?: strings.activationCheckFailedBody
                                }
                                isRegistering = false
                            }
                        },
                        onSignOut = performSignOut
                    )
                    is LicenseAccessState.DeviceMismatch -> LicenseBlockedScreen(
                        reason = LicenseBlockReason.DEVICE_MISMATCH,
                        license = state.license,
                        onRetry = { refreshTrigger++ },
                        onSignOut = performSignOut
                    )
                    is LicenseAccessState.Suspended -> LicenseBlockedScreen(
                        reason = LicenseBlockReason.SUSPENDED,
                        license = state.license,
                        onRetry = { refreshTrigger++ },
                        onSignOut = performSignOut
                    )
                    is LicenseAccessState.TrialExpired -> LicenseBlockedScreen(
                        reason = LicenseBlockReason.TRIAL_EXPIRED,
                        license = state.license,
                        onRetry = { refreshTrigger++ },
                        onSignOut = performSignOut
                    )
                    is LicenseAccessState.Error -> LicenseBlockedScreen(
                        reason = LicenseBlockReason.ERROR,
                        license = null,
                        errorMessage = state.message,
                        onRetry = { refreshTrigger++ },
                        onSignOut = performSignOut
                    )
                    is LicenseAccessState.Allowed -> DineBillAppShell(
                        userKey = uid,
                        currentLanguage = currentLanguage,
                        onSelectLanguage = setLanguage,
                        shopLicense = state.license,
                        isAdmin = state.isAdmin,
                        licenseRepo = licenseRepo,
                        onSignOut = performSignOut
                    )
                }
            }
        }
    }
}

@Composable
private fun DineBillAppShell(
    userKey: String,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    shopLicense: ShopLicense,
    isAdmin: Boolean,
    licenseRepo: ShopLicenseRepository,
    onSignOut: () -> Unit
) {
    val viewModel: MainViewModel = viewModel(
        key = userKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                MainViewModel(RestaurantRepository(app))
            }
        }
    )

    val strings = remember(currentLanguage) { stringsForLanguage(currentLanguage) }
    SideEffect { viewModel.strings = strings }
    val setLanguage = onSelectLanguage

    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val menuState by viewModel.menuState.collectAsStateWithLifecycle()
    val billsState by viewModel.billsState.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val cartQuantities by viewModel.cartQuantities.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartGstBreakdown by viewModel.cartGstBreakdown.collectAsStateWithLifecycle()
    val cartTotalPaise by viewModel.cartTotalPaise.collectAsStateWithLifecycle()
    val cartTotalCount by viewModel.cartTotalCount.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val activeReceipt by viewModel.activeReceipt.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    var showPaymentSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAdminShopsDialog by remember { mutableStateOf(false) }

    if (currentTab != AppTab.DASHBOARD) {
        BackHandler { currentTab = AppTab.DASHBOARD }
    }

    val settings = (settingsState as? UiState.Success)?.data ?: RestaurantSettings()
    val menuItems = (menuState as? UiState.Success)?.data ?: emptyList()
    val allBills = (billsState as? UiState.Success)?.data ?: emptyList()
    val isBillsLoading = billsState is UiState.Loading
    val billsError = (billsState as? UiState.Error)?.message

    CompositionLocalProvider(
        LocalAppLanguage provides currentLanguage,
        LocalAppStrings provides strings
    ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == AppTab.BILLING && cartTotalCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge { Text(cartTotalCount.toString()) }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label(strings)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label(strings)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        tab.label(strings),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight(),
                        header = {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Restaurant,
                                        contentDescription = "DineBill",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    ) {
                        Spacer(Modifier.weight(1f))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == AppTab.BILLING && cartTotalCount > 0) {
                                        BadgedBox(badge = { Badge { Text(cartTotalCount.toString()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label(strings)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label(strings)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        tab.label(strings),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when (currentTab) {
                        AppTab.DASHBOARD -> DashboardScreen(
                            settings = settings,
                            metrics = metrics,
                            isLoading = isBillsLoading,
                            errorMessage = billsError,
                            onStartNewBill = { currentTab = AppTab.BILLING },
                            onOpenMenu = { currentTab = AppTab.MENU },
                            onOpenReports = { currentTab = AppTab.REPORTS },
                            onOpenHistory = { currentTab = AppTab.HISTORY },
                            onOpenSettings = { showSettingsDialog = true },
                            onToggleLanguage = { setLanguage(currentLanguage.toggled()) },
                            onBillClick = { viewModel.openReceipt(it) }
                        )

                        AppTab.BILLING -> BillingScreen(
                            menuItems = menuItems,
                            cartQuantities = cartQuantities,
                            cartItems = cartItems,
                            gstBreakdown = cartGstBreakdown,
                            totalItemCount = cartTotalCount,
                            onIncrement = viewModel::incrementItem,
                            onDecrement = viewModel::decrementItem,
                            onRemove = viewModel::removeFromCart,
                            onClearCart = viewModel::clearCart,
                            onProceedToPayment = { showPaymentSheet = true },
                            onOpenMenu = { currentTab = AppTab.MENU }
                        )

                        AppTab.MENU -> MenuManagementScreen(
                            menuItems = menuItems,
                            isSaving = isSaving,
                            onAddItem = viewModel::addMenuItem,
                            onUpdateItem = viewModel::updateMenuItem,
                            onToggleAvailability = viewModel::toggleItemAvailability,
                            onDeleteItem = viewModel::deleteMenuItem
                        )

                        AppTab.REPORTS -> ReportsScreen(
                            allBills = allBills,
                            onBillClick = { viewModel.openReceipt(it) },
                            onBuildCsv = viewModel::buildCsvForBills,
                            onShowToast = viewModel::emitToast
                        )

                        AppTab.HISTORY -> BillHistoryScreen(
                            allBills = allBills,
                            onBillClick = { viewModel.openReceipt(it) },
                            onBuildCsv = viewModel::buildCsvForBills,
                            onShowToast = viewModel::emitToast
                        )
                    }
                }
            }
        }
    }

    if (showPaymentSheet && cartItems.isNotEmpty()) {
        PaymentBottomSheet(
            totalPaise = cartTotalPaise,
            itemCount = cartTotalCount,
            isSaving = isSaving,
            onDismiss = { showPaymentSheet = false },
            onConfirmPayment = { method, cashReceivedPaise, upiRef ->
                viewModel.completePayment(
                    method = method,
                    cashReceivedPaise = cashReceivedPaise,
                    upiReference = upiRef,
                    onSuccess = { showPaymentSheet = false }
                )
            }
        )
    }

    activeReceipt?.let { bill ->
        ReceiptDialog(
            bill = bill,
            settings = settings,
            onDismiss = viewModel::dismissReceipt,
            onShowToast = viewModel::emitToast
        )
    }

    if (showSettingsDialog) {
        RestaurantSettingsDialog(
            settings = settings,
            currentLanguage = currentLanguage,
            isSaving = isSaving,
            billCount = allBills.size,
            onSelectLanguage = setLanguage,
            onDismiss = { showSettingsDialog = false },
            onSave = { updated ->
                viewModel.saveSettings(updated) {
                    showSettingsDialog = false
                }
            },
            onBuildBackupJson = { viewModel.buildBackupJson() },
            onRestoreBackupJson = { raw ->
                viewModel.restoreFromBackupJson(raw) {
                    showSettingsDialog = false
                }
            },
            onBuildAllBillsCsv = { viewModel.buildCsvForBills(allBills) },
            onShowToast = viewModel::emitToast,
            shopLicense = shopLicense,
            isAdmin = isAdmin,
            onOpenAdminShops = { showAdminShopsDialog = true },
            onSignOut = onSignOut
        )
    }

    if (showAdminShopsDialog && isAdmin) {
        AdminShopsDialog(
            repository = licenseRepo,
            onDismiss = { showAdminShopsDialog = false },
            onShowToast = viewModel::emitToast
        )
    }
    }
}

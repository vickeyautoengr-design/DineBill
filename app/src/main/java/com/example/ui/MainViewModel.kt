package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Bill
import com.example.data.CartItem
import com.example.data.GstBreakdown
import com.example.data.MenuItem
import com.example.data.MonthlyReport
import com.example.data.PaymentMethod
import com.example.data.RestaurantRepository
import com.example.data.RestaurantSettings
import com.example.data.RevenueSummary
import com.example.data.UiState
import com.example.data.buildMonthlyReport
import com.example.data.computeGstBreakdown
import com.example.data.currentMonthKey
import com.example.data.summarizeBills
import com.example.data.todayDateKey
import com.example.util.BackupAndExportManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val today: RevenueSummary = RevenueSummary(),
    val monthly: RevenueSummary = RevenueSummary(),
    val monthlyReport: MonthlyReport = MonthlyReport(
        monthKey = currentMonthKey(),
        summary = RevenueSummary(),
        dayWiseRows = emptyList()
    ),
    val recentBills: List<Bill> = emptyList()
)

class MainViewModel(
    private val repository: RestaurantRepository
) : ViewModel() {

    @Volatile
    var strings: AppStrings = EnglishStrings

    val settingsState: StateFlow<UiState<RestaurantSettings>> =
        repository.observeSettings()
            .map<RestaurantSettings, UiState<RestaurantSettings>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing settings", error)
                emit(UiState.Error(error.localizedMessage ?: strings.failedToLoadSettings))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val menuState: StateFlow<UiState<List<MenuItem>>> =
        repository.observeMenuItems()
            .map<List<MenuItem>, UiState<List<MenuItem>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing menu items", error)
                emit(UiState.Error(error.localizedMessage ?: strings.failedToLoadMenu))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val billsState: StateFlow<UiState<List<Bill>>> =
        repository.observeBills()
            .map<List<Bill>, UiState<List<Bill>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing bills", error)
                emit(UiState.Error(error.localizedMessage ?: strings.failedToLoadBills))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val dashboardMetrics: StateFlow<DashboardMetrics> = billsState
        .map { state ->
            val allBills = (state as? UiState.Success)?.data ?: emptyList()
            val todayKey = todayDateKey()
            val monthKey = currentMonthKey()
            val todayBills = allBills.filter { it.dateKey == todayKey }
            val monthBills = allBills.filter { it.monthKey == monthKey }
            DashboardMetrics(
                today = summarizeBills(todayBills),
                monthly = summarizeBills(monthBills),
                monthlyReport = buildMonthlyReport(monthKey, allBills),
                recentBills = allBills.take(5)
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DashboardMetrics()
        )

    private val _cartQuantities = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cartQuantities: StateFlow<Map<String, Int>> = _cartQuantities.asStateFlow()

    val cartItems: StateFlow<List<CartItem>> = combine(
        menuState,
        _cartQuantities
    ) { menuUi, qtyMap ->
        val items = (menuUi as? UiState.Success)?.data ?: emptyList()
        val itemById = items.associateBy { it.id }
        qtyMap.entries.mapNotNull { (id, qty) ->
            val menuItem = itemById[id]
            if (menuItem != null && qty > 0 && menuItem.available) {
                CartItem(menuItem = menuItem, quantity = qty)
            } else {
                null
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val cartSubtotalPaise: StateFlow<Long> = cartItems
        .map { list -> list.sumOf { it.lineTotalPaise } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0L
        )

    val cartGstBreakdown: StateFlow<GstBreakdown> = combine(
        cartSubtotalPaise,
        settingsState
    ) { subtotal, sState ->
        val settings = (sState as? UiState.Success)?.data ?: RestaurantSettings()
        computeGstBreakdown(subtotal, settings.gstEnabled, settings.gstPercent)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = GstBreakdown(0L, false, 0.0, 0L, 0L, 0L, 0L)
    )

    val cartTotalPaise: StateFlow<Long> = cartGstBreakdown
        .map { it.grandTotalPaise }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0L
        )

    val cartTotalCount: StateFlow<Int> = cartItems
        .map { list -> list.sumOf { it.quantity } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0
        )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _activeReceipt = MutableStateFlow<Bill?>(null)
    val activeReceipt: StateFlow<Bill?> = _activeReceipt.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitializedAndSeedMenu()
                .onFailure { e ->
                    Log.w(TAG, "Initial menu seed failed: ${e.message}")
                }
        }
    }

    fun incrementItem(itemId: String) {
        _cartQuantities.update { current ->
            val next = (current[itemId] ?: 0) + 1
            current + (itemId to next.coerceAtMost(999))
        }
    }

    fun decrementItem(itemId: String) {
        _cartQuantities.update { current ->
            val existing = current[itemId] ?: 0
            if (existing <= 1) {
                current - itemId
            } else {
                current + (itemId to (existing - 1))
            }
        }
    }

    fun removeFromCart(itemId: String) {
        _cartQuantities.update { it - itemId }
    }

    fun clearCart() {
        _cartQuantities.value = emptyMap()
    }

    fun openReceipt(bill: Bill) {
        _activeReceipt.value = bill
    }

    fun dismissReceipt() {
        _activeReceipt.value = null
    }

    fun addMenuItem(
        name: String,
        pricePaise: Long,
        category: String,
        available: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addMenuItem(name, pricePaise, category, available)
            _isSaving.value = false
            result
                .onSuccess {
                    _toastEvents.tryEmit(strings.addedItemToast(strings.foodName(name)))
                    onDone()
                }
                .onFailure { e ->
                    _toastEvents.tryEmit(e.localizedMessage ?: strings.couldNotAddItem)
                }
        }
    }

    fun updateMenuItem(
        itemId: String,
        name: String,
        pricePaise: Long,
        category: String,
        available: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateMenuItem(itemId, name, pricePaise, category, available)
            _isSaving.value = false
            if (!available) {
                _cartQuantities.update { it - itemId }
            }
            result
                .onSuccess {
                    _toastEvents.tryEmit(strings.updatedItemToast(strings.foodName(name)))
                    onDone()
                }
                .onFailure { e ->
                    _toastEvents.tryEmit(e.localizedMessage ?: strings.couldNotUpdateItem)
                }
        }
    }

    fun toggleItemAvailability(item: MenuItem) {
        updateMenuItem(
            itemId = item.id,
            name = item.name,
            pricePaise = item.pricePaise,
            category = item.category,
            available = !item.available
        )
    }

    fun deleteMenuItem(item: MenuItem) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteMenuItem(item.id)
            _isSaving.value = false
            _cartQuantities.update { it - item.id }
            result
                .onSuccess { _toastEvents.tryEmit(strings.deletedItemToast(strings.foodName(item.name))) }
                .onFailure { e -> _toastEvents.tryEmit(e.localizedMessage ?: strings.couldNotDeleteItem) }
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    fun completePayment(
        method: PaymentMethod,
        cashReceivedPaise: Long,
        upiReference: String,
        onSuccess: (Bill) -> Unit
    ) {
        val currentCart = cartItems.value
        if (currentCart.isEmpty()) {
            _toastEvents.tryEmit(strings.addAtLeastOneItem)
            return
        }
        val currentSettings = (settingsState.value as? UiState.Success)?.data ?: RestaurantSettings()
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.completeBill(
                cartItems = currentCart,
                settings = currentSettings,
                paymentMethod = method,
                cashReceivedPaise = cashReceivedPaise,
                upiReference = upiReference
            )
            _isSaving.value = false
            result
                .onSuccess { bill ->
                    clearCart()
                    _activeReceipt.value = bill
                    _toastEvents.tryEmit(strings.billPaidToast(bill.billCode))
                    onSuccess(bill)
                }
                .onFailure { e ->
                    _toastEvents.tryEmit(e.localizedMessage ?: strings.failedToSaveBill)
                }
        }
    }

    fun saveSettings(
        settings: RestaurantSettings,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateSettings(settings)
            _isSaving.value = false
            result
                .onSuccess {
                    _toastEvents.tryEmit(strings.settingsSavedToast)
                    onDone()
                }
                .onFailure { e ->
                    _toastEvents.tryEmit(e.localizedMessage ?: strings.failedToSaveSettings)
                }
        }
    }

    suspend fun buildBackupJson(): Result<String> {
        return repository.getBackupSnapshot().map { snapshot ->
            BackupAndExportManager.encodeSnapshotToJson(snapshot)
        }
    }

    fun restoreFromBackupJson(rawJson: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val parsed = BackupAndExportManager.decodeSnapshotFromJson(rawJson)
            if (parsed.isFailure) {
                _isSaving.value = false
                _toastEvents.tryEmit(parsed.exceptionOrNull()?.localizedMessage ?: "Invalid backup file.")
                return@launch
            }
            val snapshot = parsed.getOrThrow()
            val result = repository.restoreBackupSnapshot(snapshot)
            _isSaving.value = false
            result
                .onSuccess {
                    clearCart()
                    _toastEvents.tryEmit(
                        strings.restoreSuccessToast(snapshot.menuItems.size, snapshot.bills.size)
                    )
                    onDone()
                }
                .onFailure { e ->
                    _toastEvents.tryEmit(e.localizedMessage ?: "Failed to restore backup.")
                }
        }
    }

    fun buildCsvForBills(bills: List<Bill>): String {
        val currentSettings = (settingsState.value as? UiState.Success)?.data ?: RestaurantSettings()
        return BackupAndExportManager.buildBillsCsv(bills, currentSettings.restaurantName)
    }

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

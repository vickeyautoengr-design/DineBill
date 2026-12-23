package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RestaurantRepository(
    private val dao: RestaurantDao
) {
    constructor(context: Context) : this(AppDatabase.getInstance(context).restaurantDao())

    fun observeSettings(): Flow<RestaurantSettings> =
        dao.observeSettings().map { entity ->
            if (entity == null) {
                RestaurantSettings()
            } else {
                RestaurantSettings(
                    id = "profile",
                    restaurantName = entity.restaurantName,
                    address = entity.address,
                    phone = entity.phone,
                    receiptFooter = entity.receiptFooter,
                    nextBillNumber = entity.nextBillNumber,
                    menuSeeded = entity.menuSeeded,
                    gstEnabled = entity.gstEnabled,
                    gstPercent = entity.gstPercent,
                    gstNumber = entity.gstNumber,
                    thermalPaperWidthMm = entity.thermalPaperWidthMm,
                    thermalPrinterAddress = entity.thermalPrinterAddress,
                    thermalPrinterName = entity.thermalPrinterName,
                    shopPlanLabel = entity.shopPlanLabel,
                    supportPhone = entity.supportPhone
                )
            }
        }

    fun observeMenuItems(): Flow<List<MenuItem>> =
        dao.observeMenuItems().map { list ->
            list.map { entity ->
                MenuItem(
                    id = entity.id,
                    name = entity.name,
                    pricePaise = entity.pricePaise,
                    category = entity.category,
                    available = entity.available
                )
            }
        }

    fun observeBills(): Flow<List<Bill>> =
        dao.observeBills().map { list ->
            list.map { it.toDomain() }
        }

    suspend fun ensureInitializedAndSeedMenu(): Result<Unit> = try {
        val settings = dao.getSettingsOnce()
        if (settings?.menuSeeded == true) {
            Result.success(Unit)
        } else {
            if (dao.countMenuItems() == 0) {
                val now = System.currentTimeMillis()
                val starters = STARTER_MENU_ITEMS.mapIndexed { idx, s ->
                    MenuItemEntity(
                        id = UUID.randomUUID().toString(),
                        name = s.name,
                        pricePaise = s.pricePaise,
                        category = s.category,
                        available = true,
                        createdAtMillis = now + idx
                    )
                }
                dao.insertMenuItems(starters)
            }
            dao.upsertSettings((settings ?: SettingsEntity(id = 1)).copy(menuSeeded = true))
            Result.success(Unit)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addMenuItem(
        name: String,
        pricePaise: Long,
        category: String,
        available: Boolean
    ): Result<Unit> = try {
        val cleanName = name.trim()
        val cleanCategory = category.trim().ifEmpty { "Tiffin" }
        require(cleanName.length in 1..60) { "Item name must be 1 to 60 characters." }
        require(pricePaise in 1L..10_000_000L) { "Price must be greater than ₹0." }
        require(cleanCategory.length in 1..40) { "Category must be 1 to 40 characters." }

        dao.insertMenuItem(
            MenuItemEntity(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                pricePaise = pricePaise,
                category = cleanCategory,
                available = available,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateMenuItem(
        itemId: String,
        name: String,
        pricePaise: Long,
        category: String,
        available: Boolean
    ): Result<Unit> = try {
        val cleanName = name.trim()
        val cleanCategory = category.trim().ifEmpty { "Tiffin" }
        require(itemId.isNotBlank()) { "Item ID is required." }
        require(cleanName.length in 1..60) { "Item name must be 1 to 60 characters." }
        require(pricePaise in 1L..10_000_000L) { "Price must be greater than ₹0." }

        val existing = dao.getMenuItemById(itemId)
        val updated = MenuItemEntity(
            id = itemId,
            name = cleanName,
            pricePaise = pricePaise,
            category = cleanCategory,
            available = available,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
        )
        dao.updateMenuItem(updated)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteMenuItem(itemId: String): Result<Unit> = try {
        require(itemId.isNotBlank()) { "Item ID is required." }
        dao.deleteMenuItemById(itemId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateSettings(settings: RestaurantSettings): Result<Unit> = try {
        val cleanName = settings.restaurantName.trim()
        require(cleanName.length in 1..80) { "Restaurant name must be 1 to 80 characters." }
        val existing = dao.getSettingsOnce() ?: SettingsEntity(id = 1)
        dao.upsertSettings(
            existing.copy(
                restaurantName = cleanName,
                address = settings.address.trim().take(200),
                phone = settings.phone.trim().take(20),
                receiptFooter = settings.receiptFooter.trim().take(120),
                gstEnabled = settings.gstEnabled,
                gstPercent = settings.gstPercent.coerceIn(0.0, 50.0),
                gstNumber = settings.gstNumber.trim().uppercase().take(25),
                thermalPaperWidthMm = if (settings.thermalPaperWidthMm == 80) 80 else 58,
                thermalPrinterAddress = settings.thermalPrinterAddress.trim().take(40),
                thermalPrinterName = settings.thermalPrinterName.trim().take(80),
                shopPlanLabel = settings.shopPlanLabel.trim().ifEmpty { "Free" }.take(20),
                supportPhone = settings.supportPhone.trim().take(20)
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun completeBill(
        cartItems: List<CartItem>,
        settings: RestaurantSettings,
        paymentMethod: PaymentMethod,
        cashReceivedPaise: Long,
        upiReference: String
    ): Result<Bill> = try {
        require(cartItems.isNotEmpty()) { "Add at least one item to create a bill." }
        require(cartItems.size <= 100) { "Maximum 100 line items per bill." }

        val lineItems = cartItems.map { cart ->
            BillLineItem(
                itemId = cart.menuItem.id,
                name = cart.menuItem.name.take(60),
                unitPricePaise = cart.menuItem.pricePaise,
                quantity = cart.quantity.toLong(),
                lineTotalPaise = cart.lineTotalPaise
            )
        }
        val itemCount = lineItems.sumOf { it.quantity }
        val subtotalPaise = lineItems.sumOf { it.lineTotalPaise }
        val gst = computeGstBreakdown(subtotalPaise, settings.gstEnabled, settings.gstPercent)
        val grandTotalPaise = gst.grandTotalPaise
        require(grandTotalPaise >= 1L) { "Bill total must be greater than ₹0." }

        val finalCashReceived: Long
        val balanceReturned: Long
        if (paymentMethod == PaymentMethod.CASH) {
            require(cashReceivedPaise >= grandTotalPaise) {
                "Cash received must be at least ${formatRupees(grandTotalPaise)}."
            }
            finalCashReceived = cashReceivedPaise
            balanceReturned = cashReceivedPaise - grandTotalPaise
        } else {
            finalCashReceived = 0L
            balanceReturned = 0L
        }

        val dateKey = todayDateKey()
        val monthKey = currentMonthKey()
        val displayTime = currentTimeDisplay()
        val cleanUpiRef = if (paymentMethod == PaymentMethod.UPI) upiReference.trim().take(60) else ""
        val itemsJson = encodeLineItems(lineItems)
        val createdAtMillis = System.currentTimeMillis()
        val newId = UUID.randomUUID().toString()

        val savedEntity = dao.createBillAtomically { billNumber ->
            BillEntity(
                id = newId,
                billNumber = billNumber,
                billCode = formatBillCode(billNumber),
                dateKey = dateKey,
                monthKey = monthKey,
                displayTime = displayTime,
                itemsJson = itemsJson,
                itemCount = itemCount,
                subtotalPaise = subtotalPaise,
                grandTotalPaise = grandTotalPaise,
                paymentMethod = paymentMethod.name,
                paymentStatus = "PAID",
                cashReceivedPaise = finalCashReceived,
                balanceReturnedPaise = balanceReturned,
                upiReference = cleanUpiRef,
                createdAtMillis = createdAtMillis,
                gstEnabled = gst.gstEnabled,
                gstPercent = gst.gstPercent,
                cgstPaise = gst.cgstPaise,
                sgstPaise = gst.sgstPaise,
                taxPaise = gst.totalTaxPaise,
                gstNumber = if (gst.gstEnabled) settings.gstNumber.trim() else ""
            )
        }
        Result.success(savedEntity.toDomain())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getBackupSnapshot(): Result<BackupSnapshot> = try {
        val s = dao.getSettingsOnce() ?: SettingsEntity(id = 1)
        val menu = dao.getAllMenuItemsOnce()
        val bills = dao.getAllBillsOnce()
        Result.success(
            BackupSnapshot(
                settings = s,
                menuItems = menu,
                bills = bills
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun restoreBackupSnapshot(snapshot: BackupSnapshot): Result<Unit> = try {
        dao.restoreSnapshotAtomically(
            settings = snapshot.settings,
            menuItems = snapshot.menuItems,
            bills = snapshot.bills
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun BillEntity.toDomain(): Bill = Bill(
        id = id,
        billNumber = billNumber,
        billCode = billCode,
        dateKey = dateKey,
        monthKey = monthKey,
        displayTime = displayTime,
        items = decodeLineItems(itemsJson),
        itemCount = itemCount,
        subtotalPaise = subtotalPaise,
        grandTotalPaise = grandTotalPaise,
        gstEnabled = gstEnabled,
        gstPercent = gstPercent,
        cgstPaise = cgstPaise,
        sgstPaise = sgstPaise,
        taxPaise = taxPaise,
        gstNumber = gstNumber,
        paymentMethod = paymentMethod,
        paymentStatus = paymentStatus,
        cashReceivedPaise = cashReceivedPaise,
        balanceReturnedPaise = balanceReturnedPaise,
        upiReference = upiReference,
        createdAtMillis = createdAtMillis
    )
}

data class BackupSnapshot(
    val settings: SettingsEntity,
    val menuItems: List<MenuItemEntity>,
    val bills: List<BillEntity>
)

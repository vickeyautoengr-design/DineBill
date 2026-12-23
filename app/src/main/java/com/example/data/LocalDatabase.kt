package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "restaurant_settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val restaurantName: String = "DineBill Kitchen",
    val address: String = "",
    val phone: String = "",
    val receiptFooter: String = "Thank you! Visit again.",
    val nextBillNumber: Long = 1L,
    val menuSeeded: Boolean = false,
    val gstEnabled: Boolean = false,
    val gstPercent: Double = 5.0,
    val gstNumber: String = "",
    val thermalPaperWidthMm: Int = 58,
    val thermalPrinterAddress: String = "",
    val thermalPrinterName: String = "",
    val shopPlanLabel: String = "Free",
    val supportPhone: String = ""
)

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val pricePaise: Long,
    val category: String,
    val available: Boolean,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey val id: String,
    val billNumber: Long,
    val billCode: String,
    val dateKey: String,
    val monthKey: String,
    val displayTime: String,
    val itemsJson: String,
    val itemCount: Long,
    val subtotalPaise: Long,
    val grandTotalPaise: Long,
    val paymentMethod: String,
    val paymentStatus: String,
    val cashReceivedPaise: Long,
    val balanceReturnedPaise: Long,
    val upiReference: String,
    val createdAtMillis: Long,
    val gstEnabled: Boolean = false,
    val gstPercent: Double = 0.0,
    val cgstPaise: Long = 0L,
    val sgstPaise: Long = 0L,
    val taxPaise: Long = 0L,
    val gstNumber: String = ""
)

@Dao
interface RestaurantDao {

    @Query("SELECT * FROM restaurant_settings WHERE id = 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM restaurant_settings WHERE id = 1")
    suspend fun getSettingsOnce(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)

    @Query("SELECT * FROM menu_items ORDER BY LOWER(category) ASC, LOWER(name) ASC")
    fun observeMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun countMenuItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItem(item: MenuItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItems(items: List<MenuItemEntity>)

    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)

    @Query("SELECT * FROM menu_items WHERE id = :itemId")
    suspend fun getMenuItemById(itemId: String): MenuItemEntity?

    @Query("DELETE FROM menu_items WHERE id = :itemId")
    suspend fun deleteMenuItemById(itemId: String)

    @Query("SELECT * FROM bills ORDER BY billNumber DESC")
    fun observeBills(): Flow<List<BillEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBill(bill: BillEntity)

    @Query("SELECT * FROM menu_items ORDER BY LOWER(category) ASC, LOWER(name) ASC")
    suspend fun getAllMenuItemsOnce(): List<MenuItemEntity>

    @Query("SELECT * FROM bills ORDER BY billNumber DESC")
    suspend fun getAllBillsOnce(): List<BillEntity>

    @Query("DELETE FROM menu_items")
    suspend fun deleteAllMenuItems()

    @Query("DELETE FROM bills")
    suspend fun deleteAllBills()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBills(bills: List<BillEntity>)

    @Transaction
    suspend fun createBillAtomically(
        buildBill: (billNumber: Long) -> BillEntity
    ): BillEntity {
        val current = getSettingsOnce() ?: SettingsEntity(id = 1)
        val nextNum = current.nextBillNumber.coerceAtLeast(1L)
        val bill = buildBill(nextNum)
        insertBill(bill)
        upsertSettings(current.copy(nextBillNumber = nextNum + 1L))
        return bill
    }

    @Transaction
    suspend fun restoreSnapshotAtomically(
        settings: SettingsEntity,
        menuItems: List<MenuItemEntity>,
        bills: List<BillEntity>
    ) {
        deleteAllBills()
        deleteAllMenuItems()
        val maxBillNum = bills.maxOfOrNull { it.billNumber } ?: 0L
        val safeNextBill = maxOf(settings.nextBillNumber, maxBillNum + 1L).coerceAtLeast(1L)
        upsertSettings(settings.copy(id = 1, nextBillNumber = safeNextBill, menuSeeded = true))
        if (menuItems.isNotEmpty()) insertMenuItems(menuItems)
        if (bills.isNotEmpty()) insertBills(bills)
    }
}

@Database(
    entities = [SettingsEntity::class, MenuItemEntity::class, BillEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun restaurantDao(): RestaurantDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE restaurant_settings ADD COLUMN gstEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE restaurant_settings ADD COLUMN gstPercent REAL NOT NULL DEFAULT 5.0")
                db.execSQL("ALTER TABLE restaurant_settings ADD COLUMN gstNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE restaurant_settings ADD COLUMN thermalPaperWidthMm INTEGER NOT NULL DEFAULT 58")
                db.execSQL("ALTER TABLE restaurant_settings ADD COLUMN thermalPrinterAddress TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE restaurant_settings ADD COLUMN thermalPrinterName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE restaurant_settings ADD COLUMN shopPlanLabel TEXT NOT NULL DEFAULT 'Free'")
                db.execSQL("ALTER TABLE restaurant_settings ADD COLUMN supportPhone TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE bills ADD COLUMN gstEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bills ADD COLUMN gstPercent REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE bills ADD COLUMN cgstPaise INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bills ADD COLUMN sgstPaise INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bills ADD COLUMN taxPaise INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bills ADD COLUMN gstNumber TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dinebill.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

internal fun encodeLineItems(items: List<BillLineItem>): String {
    val array = JSONArray()
    for (item in items) {
        array.put(
            JSONObject().apply {
                put("itemId", item.itemId)
                put("name", item.name)
                put("unitPricePaise", item.unitPricePaise)
                put("quantity", item.quantity)
                put("lineTotalPaise", item.lineTotalPaise)
            }
        )
    }
    return array.toString()
}

internal fun decodeLineItems(json: String): List<BillLineItem> {
    return try {
        val array = JSONArray(json)
        buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    BillLineItem(
                        itemId = obj.optString("itemId", ""),
                        name = obj.optString("name", ""),
                        unitPricePaise = obj.optLong("unitPricePaise", 0L),
                        quantity = obj.optLong("quantity", 0L),
                        lineTotalPaise = obj.optLong("lineTotalPaise", 0L)
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

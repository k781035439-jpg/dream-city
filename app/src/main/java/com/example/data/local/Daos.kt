package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MenuDao {
    @Query("SELECT * FROM menu_items ORDER BY id ASC")
    fun observeAll(): Flow<List<MenuItemEntity>>

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun count(): Int

    @Query("SELECT name FROM menu_items")
    suspend fun getAllNames(): List<String>

    @Query("SELECT * FROM menu_items ORDER BY id ASC")
    suspend fun getAll(): List<MenuItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MenuItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MenuItemEntity): Long

    @Update
    suspend fun update(item: MenuItemEntity)

    @Delete
    suspend fun delete(item: MenuItemEntity)

    @Query("UPDATE menu_items SET category = :newCategory WHERE category = :oldCategory")
    suspend fun renameCategory(oldCategory: String, newCategory: String)

    @Query("UPDATE menu_items SET price = CAST(ROUND(price * :factor / 50.0) * 50 AS INTEGER)")
    suspend fun bulkAdjustPrices(factor: Double)
}

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items")
    fun observeAll(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE menuItemId = :menuItemId LIMIT 1")
    suspend fun getByItemId(menuItemId: Int): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE menuItemId = :menuItemId")
    suspend fun deleteItem(menuItemId: Int)

    @Query("DELETE FROM cart_items")
    suspend fun clear()
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<OrderEntity?>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): OrderEntity?

    @Query("SELECT * FROM orders WHERE type = 'table' AND tableNumber = :tableNumber AND status != 'closed' LIMIT 1")
    suspend fun getOpenTableOrder(tableNumber: String): OrderEntity?

    @Query("SELECT MAX(orderNumber) FROM orders")
    suspend fun getMaxOrderNumber(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: OrderEntity)

    @Update
    suspend fun update(order: OrderEntity)

    @Query("DELETE FROM orders WHERE status = 'closed'")
    suspend fun deleteClosed()

    @Query("DELETE FROM orders WHERE id = :orderId")
    suspend fun deleteById(orderId: String)
}

@Dao
interface OrderMessageDao {
    @Query("SELECT * FROM order_messages WHERE orderId = :orderId ORDER BY createdAt ASC")
    fun observeByOrder(orderId: String): Flow<List<OrderMessageEntity>>

    @Query("SELECT * FROM order_messages ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<OrderMessageEntity>>

    @Query("SELECT * FROM order_messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): OrderMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: OrderMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<OrderMessageEntity>)

    @Query("DELETE FROM order_messages WHERE orderId = :orderId")
    suspend fun deleteByOrderId(orderId: String)
}

@Dao
interface KitchenMessageDao {
    @Query("SELECT * FROM kitchen_messages ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<KitchenMessageEntity>>

    @Query("SELECT * FROM kitchen_messages WHERE tableNumber = :tableNumber ORDER BY createdAt DESC")
    fun observeByTable(tableNumber: String): Flow<List<KitchenMessageEntity>>

    @Query("SELECT * FROM kitchen_messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): KitchenMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: KitchenMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<KitchenMessageEntity>)

    @Update
    suspend fun update(message: KitchenMessageEntity)
}

@Dao
interface DriverDao {
    @Query("SELECT * FROM drivers ORDER BY id ASC")
    fun observeAll(): Flow<List<DriverEntity>>

    @Query("SELECT * FROM drivers ORDER BY id ASC")
    suspend fun getAll(): List<DriverEntity>

    @Query("SELECT COUNT(*) FROM drivers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(driver: DriverEntity)

    @Update
    suspend fun update(driver: DriverEntity)

    @Delete
    suspend fun delete(driver: DriverEntity)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)
}

@Dao
interface StaffAccessDao {
    @Query("SELECT * FROM staff_access_requests ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<StaffAccessRequestEntity>>

    @Query("SELECT * FROM staff_access_requests WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): StaffAccessRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(request: StaffAccessRequestEntity): Long

    @Update
    suspend fun update(request: StaffAccessRequestEntity)

    @Delete
    suspend fun delete(request: StaffAccessRequestEntity)
}

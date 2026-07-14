package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KiosDao {
    // --- Items ---
    @Query("SELECT * FROM items ORDER BY name ASC")
    fun getAllItems(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getItemById(id: Int): ItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ItemEntity): Long

    @Update
    suspend fun updateItem(item: ItemEntity)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteItemById(id: Int)

    // --- Transactions ---
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId")
    suspend fun getItemsForTransaction(transactionId: Int): List<TransactionItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionItem(item: TransactionItemEntity): Long

    // --- Complex Transaction Operations ---
    @Transaction
    suspend fun createSaleTransaction(
        itemsToBuy: List<Pair<ItemEntity, Int>> // Item and Quantity
    ) {
        var totalAmount = 0.0
        var totalProfit = 0.0
        
        // 1. Calculate totals
        for (pair in itemsToBuy) {
            val item = pair.first
            val qty = pair.second
            totalAmount += item.price * qty
            totalProfit += (item.price - item.costPrice) * qty
        }

        // 2. Insert transaction
        val txId = insertTransaction(
            TransactionEntity(
                totalAmount = totalAmount,
                totalProfit = totalProfit
            )
        ).toInt()

        // 3. For each item: insert detail, and decrease stock
        for (pair in itemsToBuy) {
            val item = pair.first
            val qty = pair.second
            
            insertTransactionItem(
                TransactionItemEntity(
                    transactionId = txId,
                    itemId = item.id,
                    itemName = item.name,
                    quantity = qty,
                    price = item.price,
                    costPrice = item.costPrice
                )
            )

            // Update item stock
            val updatedStock = (item.stock - qty).coerceAtLeast(0)
            updateItem(item.copy(stock = updatedStock))
        }
    }
}

@Database(
    entities = [ItemEntity::class, TransactionEntity::class, TransactionItemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KiosDatabase : RoomDatabase() {
    abstract fun kiosDao(): KiosDao

    companion object {
        @Volatile
        private var INSTANCE: KiosDatabase? = null

        fun getDatabase(context: Context): KiosDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KiosDatabase::class.java,
                    "kios_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}

package com.example.data

import kotlinx.coroutines.flow.Flow

class KiosRepository(private val kiosDao: KiosDao) {
    val allItems: Flow<List<ItemEntity>> = kiosDao.getAllItems()
    val allTransactions: Flow<List<TransactionEntity>> = kiosDao.getAllTransactions()

    suspend fun getItemById(id: Int): ItemEntity? = kiosDao.getItemById(id)
    suspend fun insertItem(item: ItemEntity): Long = kiosDao.insertItem(item)
    suspend fun updateItem(item: ItemEntity) = kiosDao.updateItem(item)
    suspend fun deleteItemById(id: Int) = kiosDao.deleteItemById(id)

    suspend fun getItemsForTransaction(transactionId: Int): List<TransactionItemEntity> =
        kiosDao.getItemsForTransaction(transactionId)

    suspend fun recordSale(itemsToBuy: List<Pair<ItemEntity, Int>>) {
        kiosDao.createSaleTransaction(itemsToBuy)
    }
}

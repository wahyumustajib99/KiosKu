package com.example.data

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class KiosViewModel(private val app: Application) : AndroidViewModel(app) {
    // --- Notification System ---
    private val CHANNEL_ID = "kiosku_stock_alerts"
    private val NOTIFICATION_ID_BASE = 1000

    private val repository: KiosRepository

    init {
        val database = KiosDatabase.getDatabase(app)
        repository = KiosRepository(database.kiosDao())
        createNotificationChannel()

        // Auto-populate sample items on first startup
        viewModelScope.launch {
            try {
                val currentItems = repository.allItems.first()
                if (currentItems.isEmpty()) {
                    repository.insertItem(ItemEntity(name = "Susu Kotak UHT 250ml", stock = 12, minStock = 3, price = 6500.0, costPrice = 5000.0, category = "Minuman", sku = "89912345"))
                    repository.insertItem(ItemEntity(name = "Roti Tawar Kupas", stock = 8, minStock = 2, price = 15000.0, costPrice = 12000.0, category = "Makanan", sku = "89954321"))
                    repository.insertItem(ItemEntity(name = "Beras Premium 5kg", stock = 15, minStock = 4, price = 72000.0, costPrice = 64000.0, category = "Sembako", sku = "89998765"))
                    repository.insertItem(ItemEntity(name = "Kopi Hitam Instan Sachet", stock = 24, minStock = 5, price = 2500.0, costPrice = 1800.0, category = "Minuman", sku = "89932165"))
                    // Set low stock of 2 (minStock is 5) to trigger alert immediately so the user can see the low stock notification!
                    repository.insertItem(ItemEntity(name = "Pensil 2B Biru", stock = 2, minStock = 5, price = 4000.0, costPrice = 2500.0, category = "Alat Tulis", sku = "89911122"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // --- State Streams ---
    val allItems: StateFlow<List<ItemEntity>> = repository.allItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- Active Search and Filtering ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Semua")
    val selectedCategory = _selectedCategory.asStateFlow()

    // Filtered Products
    val filteredItems: StateFlow<List<ItemEntity>> = combine(
        allItems,
        searchQuery,
        selectedCategory
    ) { items, query, category ->
        items.filter { item ->
            val matchesQuery = item.name.contains(query, ignoreCase = true) || 
                               item.sku.contains(query, ignoreCase = true)
            val matchesCategory = category == "Semua" || item.category == category
            matchesQuery && matchesCategory
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Low stock items list
    val lowStockItems: StateFlow<List<ItemEntity>> = allItems
        .combine(allItems) { items, _ ->
            items.filter { it.stock <= it.minStock }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- Active Transaction Cart ---
    // Maps ItemId to Quantity
    private val _cart = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val cart = _cart.asStateFlow()

    // UI state for in-app floating notifications
    private val _inAppAlerts = MutableStateFlow<List<String>>(emptyList())
    val inAppAlerts = _inAppAlerts.asStateFlow()

    fun addInAppAlert(message: String) {
        _inAppAlerts.value = _inAppAlerts.value + message
    }

    fun dismissAlert(index: Int) {
        val current = _inAppAlerts.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            _inAppAlerts.value = current
        }
    }

    // --- Product Actions ---
    fun addItem(
        name: String,
        stock: Int,
        minStock: Int,
        price: Double,
        costPrice: Double,
        category: String,
        sku: String
    ) {
        viewModelScope.launch {
            val item = ItemEntity(
                name = name,
                stock = stock,
                minStock = minStock,
                price = price,
                costPrice = costPrice,
                category = category.ifBlank { "Umum" },
                sku = sku
            )
            repository.insertItem(item)
            checkStockAlert(item)
        }
    }

    fun updateItem(item: ItemEntity) {
        viewModelScope.launch {
            repository.updateItem(item)
            checkStockAlert(item)
        }
    }

    fun deleteItem(item: ItemEntity) {
        viewModelScope.launch {
            repository.deleteItemById(item.id)
            // Remove from cart if it was there
            if (_cart.value.containsKey(item.id)) {
                val current = _cart.value.toMutableMap()
                current.remove(item.id)
                _cart.value = current
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    // --- Cart Actions ---
    fun addToCart(item: ItemEntity) {
        val current = _cart.value.toMutableMap()
        val currentQty = current[item.id] ?: 0
        if (currentQty < item.stock) {
            current[item.id] = currentQty + 1
            _cart.value = current
        } else {
            addInAppAlert("Stok untuk ${item.name} tidak mencukupi!")
        }
    }

    fun removeFromCart(item: ItemEntity) {
        val current = _cart.value.toMutableMap()
        current.remove(item.id)
        _cart.value = current
    }

    fun updateCartQty(item: ItemEntity, quantity: Int) {
        val current = _cart.value.toMutableMap()
        if (quantity <= 0) {
            current.remove(item.id)
        } else if (quantity <= item.stock) {
            current[item.id] = quantity
        } else {
            current[item.id] = item.stock
            addInAppAlert("Stok maksimal untuk ${item.name} adalah ${item.stock}")
        }
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    // --- Checkout ---
    fun checkoutCart() {
        val currentCart = _cart.value
        if (currentCart.isEmpty()) return

        viewModelScope.launch {
            val itemsToBuy = mutableListOf<Pair<ItemEntity, Int>>()
            for ((itemId, qty) in currentCart) {
                val item = allItems.value.find { it.id == itemId }
                if (item != null) {
                    itemsToBuy.add(Pair(item, qty))
                }
            }

            if (itemsToBuy.isNotEmpty()) {
                repository.recordSale(itemsToBuy)
                // Clear cart
                _cart.value = emptyMap()

                // Inspect updated stocks and trigger system notifications
                // Room update completes asynchronously, wait a moment or use the original quantities
                for (pair in itemsToBuy) {
                    val item = pair.first
                    val qty = pair.second
                    val remainingStock = item.stock - qty
                    if (remainingStock <= item.minStock) {
                        triggerLowStockNotification(item.name, remainingStock)
                        addInAppAlert("Peringatan! Stok ${item.name} sisa $remainingStock unit (Hampir Habis)")
                    }
                }
            }
        }
    }

    // --- Fetch Transaction Details ---
    fun getItemsForTransaction(transactionId: Int, onResult: (List<TransactionItemEntity>) -> Unit) {
        viewModelScope.launch {
            val items = repository.getItemsForTransaction(transactionId)
            onResult(items)
        }
    }

    // --- Low Stock Checks ---
    private fun checkStockAlert(item: ItemEntity) {
        if (item.stock <= item.minStock) {
            triggerLowStockNotification(item.name, item.stock)
            addInAppAlert("Stok ${item.name} menipis! Sisa ${item.stock} unit.")
        }
    }

    // --- Notification System ---

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "KiosKu Stock Alerts"
            val descriptionText = "Notifikasi ketika stok barang hampir habis"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun triggerLowStockNotification(itemName: String, currentStock: Int) {
        val context = app
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat) // Standard Android system icon fallback
            .setContentTitle("Stok Hampir Habis!")
            .setContentText("Stok barang '$itemName' sisa $currentStock unit. Segera isi ulang!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        notificationManager.notify(
            NOTIFICATION_ID_BASE + itemName.hashCode(),
            builder.build()
        )
    }

    // --- Reporting Helpers ---
    fun getStartOfToday(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}

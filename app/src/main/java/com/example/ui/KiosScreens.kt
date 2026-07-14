package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ItemEntity
import com.example.data.KiosViewModel
import com.example.data.TransactionEntity
import com.example.data.TransactionItemEntity
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

// --- Format Helpers ---
fun Double.formatRupiah(): String {
    val format = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
    return format.format(this).replace("Rp", "Rp ").replace(",00", "")
}

fun Long.formatDateTime(): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
    return sdf.format(Date(this))
}

fun Long.formatDateOnly(): String {
    val sdf = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID"))
    return sdf.format(Date(this))
}

// --- Main Navigation Tabs ---
enum class KiosTab(val label: String, val icon: ImageVector, val tag: String) {
    DASHBOARD("Beranda", Icons.Default.Dashboard, "tab_dashboard"),
    CASHIER("Kasir", Icons.Default.ShoppingCart, "tab_cashier"),
    STOCK("Stok", Icons.Default.Inventory, "tab_stock"),
    REPORTS("Laporan", Icons.Default.Assessment, "tab_reports")
}

// --- Root Composable ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KiosMainScreen(viewModel: KiosViewModel) {
    var currentTab by remember { mutableStateOf(KiosTab.DASHBOARD) }
    val inAppAlerts by viewModel.inAppAlerts.collectAsStateWithLifecycle()
    val lowStockItems by viewModel.lowStockItems.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier.testTag("bottom_nav_bar")
            ) {
                KiosTab.values().forEach { tab ->
                    val isSelected = currentTab == tab
                    val badgeCount = if (tab == KiosTab.STOCK) lowStockItems.size else 0

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentTab = tab },
                        modifier = Modifier.testTag(tab.tag),
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (badgeCount > 0) {
                                        Badge(
                                            containerColor = WarningOrange,
                                            contentColor = Color.White
                                        ) {
                                            Text(
                                                text = badgeCount.toString(),
                                                modifier = Modifier.testTag("low_stock_badge_count")
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            }
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.sp
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SkyBackground)
                .padding(innerPadding)
        ) {
            // Main content based on selected Tab
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                },
                label = "TabTransition"
            ) { targetTab ->
                when (targetTab) {
                    KiosTab.DASHBOARD -> DashboardTab(viewModel = viewModel, onNavigateToTab = { currentTab = it })
                    KiosTab.CASHIER -> CashierTab(viewModel = viewModel)
                    KiosTab.STOCK -> StockTab(viewModel = viewModel)
                    KiosTab.REPORTS -> ReportsTab(viewModel = viewModel)
                }
            }

            // Floating in-app Alerts Banner List (Notification System)
            FloatingInAppAlerts(
                alerts = inAppAlerts,
                onDismiss = { index -> viewModel.dismissAlert(index) }
            )
        }
    }
}

// --- Floating Alerts View ---
@Composable
fun BoxScope.FloatingInAppAlerts(
    alerts: List<String>,
    onDismiss: (Int) -> Unit
) {
    if (alerts.isNotEmpty()) {
        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp, start = 16.dp, end = 16.dp)
                .fillMaxWidth(0.9f)
                .testTag("floating_alerts_card"),
            colors = CardDefaults.cardColors(containerColor = SoftWarningBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, WarningOrange.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                alerts.forEachIndexed { index, alert ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Warning",
                                tint = WarningOrange,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = alert,
                                style = MaterialTheme.typography.bodySmall,
                                color = SkyOnBackground,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        IconButton(
                            onClick = { onDismiss(index) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = SkyOnBackground.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (index < alerts.lastIndex) {
                        HorizontalDivider(color = WarningOrange.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }
}

// --- DASHBOARD TAB ---
@Composable
fun DashboardTab(
    viewModel: KiosViewModel,
    onNavigateToTab: (KiosTab) -> Unit
) {
    val items by viewModel.allItems.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val lowStockItems by viewModel.lowStockItems.collectAsStateWithLifecycle()

    // Calculate metrics for Today
    val startOfToday = viewModel.getStartOfToday()
    val todayTransactions = remember(transactions) {
        transactions.filter { it.timestamp >= startOfToday }
    }
    val todayRevenue = remember(todayTransactions) {
        todayTransactions.sumOf { it.totalAmount }
    }
    val todayProfit = remember(todayTransactions) {
        todayTransactions.sumOf { it.totalProfit }
    }

    // Top Categories or stats
    val categoryStats = remember(items) {
        items.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.stock } }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_scrollable"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. GREETING HEADER
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(SkyPrimary, SkySecondary)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Selamat Datang di KiosKu!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = System.currentTimeMillis().formatDateOnly(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(Color.White.copy(alpha = 0.2f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = "Store",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. STOCK ALERT BANNER (If items run low)
        if (lowStockItems.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToTab(KiosTab.STOCK) }
                        .testTag("dashboard_stock_alert_card"),
                    colors = CardDefaults.cardColors(containerColor = SoftWarningBg),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, WarningOrange.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(WarningOrange.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Alert",
                                tint = WarningOrange
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ada ${lowStockItems.size} Barang Hampir Habis!",
                                style = MaterialTheme.typography.titleSmall,
                                color = WarningOrange,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ketuk untuk melihat detail stok barang dan segera restock.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SkyOnBackground.copy(alpha = 0.8f)
                              )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Details",
                            tint = WarningOrange
                        )
                    }
                }
            }
        }

        // 3. STATS GRID (Revenue, Profit, Transactions)
        item {
            Text(
                text = "Ringkasan Penjualan Hari Ini",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SkyOnBackground
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Today Revenue Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("today_revenue_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = "Revenue",
                            tint = SkyPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Omset",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = todayRevenue.formatRupiah(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SkyOnBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Today Profit Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("today_profit_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = "Profit",
                            tint = Color(0xFF10B981), // Solid emerald green
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Untung",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = todayProfit.formatRupiah(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Today Tx Count
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("today_tx_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = "Transactions",
                            tint = SkySecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Transaksi",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${todayTransactions.size} Transaksi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SkyOnBackground
                        )
                    }
                }

                // Inventory Value Card
                val totalInventoryValue = remember(items) {
                    items.sumOf { it.stock * it.price }
                }
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("inventory_value_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(
                            imageVector = Icons.Default.Store,
                            contentDescription = "Stock Value",
                            tint = SkyTertiary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Nilai Stok",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = totalInventoryValue.formatRupiah(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SkyOnBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. QUICK ACTION SHORTCUTS
        item {
            Text(
                text = "Pintasan Cepat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SkyOnBackground
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onNavigateToTab(KiosTab.CASHIER) }
                            .padding(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(SkyPrimary.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AddShoppingCart, "Kasir", tint = SkyPrimary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Buka Kasir", style = MaterialTheme.typography.labelMedium)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onNavigateToTab(KiosTab.STOCK) }
                            .padding(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(SkySecondary.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AddBox, "Tambah Stok", tint = SkySecondary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Kelola Stok", style = MaterialTheme.typography.labelMedium)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onNavigateToTab(KiosTab.REPORTS) }
                            .padding(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color(0xFF10B981).copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Assessment, "Laporan", tint = Color(0xFF10B981))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Laporan", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // 5. CHART / CATEGORY STOCKS
        item {
            Text(
                text = "Grafik Distribusi Stok per Kategori",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SkyOnBackground
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (categoryStats.isEmpty()) {
                        Text(
                            text = "Belum ada barang terdaftar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        val maxStockVal = categoryStats.values.maxOrNull() ?: 1
                        categoryStats.forEach { (category, stockValue) ->
                            val percent = (stockValue.toFloat() / maxStockVal.toFloat()).coerceIn(0f, 1f)
                            val animatedProgress by animateFloatAsState(
                                targetValue = percent,
                                animationSpec = tween(1000)
                            )
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SkyOnBackground
                                    )
                                    Text(
                                        text = "$stockValue unit",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SkyPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp)),
                                    color = SkyPrimary,
                                    trackColor = SkyPrimary.copy(alpha = 0.12f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- CASHIER TAB (Kasir Penjualan) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashierTab(viewModel: KiosViewModel) {
    val items by viewModel.filteredItems.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

    var showInvoiceDialog by remember { mutableStateOf<List<Pair<ItemEntity, Int>>?>(null) }
    var invoiceTotal by remember { mutableStateOf(0.0) }

    // Categories
    val categories = listOf("Semua", "Makanan", "Minuman", "Sembako", "Alat Tulis", "Lainnya")

    // Calculate Cart Totals
    val totalCartItems = cart.values.sum()
    val totalCartAmount = cart.entries.sumOf { (itemId, qty) ->
        val item = viewModel.allItems.value.find { it.id == itemId }
        (item?.price ?: 0.0) * qty
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Search Bar & Categories
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Cari barang atau scan SKU...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cashier_search_input"),
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, "Clear")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories) { category ->
                            val isSelected = selectedCategory == category
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setSelectedCategory(category) },
                                modifier = Modifier.testTag("category_chip_$category"),
                                label = { Text(category) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkyPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // 2. Product Grid
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = "Empty",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Barang tidak ditemukan.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cashier_product_grid")
                ) {
                    items(items) { item ->
                        val qtyInCart = cart[item.id] ?: 0
                        ProductGridItem(
                            item = item,
                            qtyInCart = qtyInCart,
                            onAddToCart = { viewModel.addToCart(item) },
                            onRemoveFromCart = { viewModel.removeFromCart(item) },
                            onUpdateQty = { qty -> viewModel.updateCartQty(item, qty) }
                        )
                    }
                }
            }

            // 3. Cart Summary Bar at Bottom
            if (totalCartItems > 0) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cashier_cart_bar"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    border = BorderStroke(1.dp, SkyPrimary.copy(alpha = 0.2f))
                ) {
                    var showCartDetailsSheet by remember { mutableStateOf(false) }

                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCartDetailsSheet = true }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(SkyPrimary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = totalCartItems.toString(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Total Belanja",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Text(
                                        text = totalCartAmount.formatRupiah(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SkyPrimary
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    // Complete Sale and Save Invoice
                                    val checkoutItems = cart.mapNotNull { (id, qty) ->
                                        val prod = viewModel.allItems.value.find { it.id == id }
                                        prod?.let { Pair(it, qty) }
                                    }
                                    invoiceTotal = totalCartAmount
                                    showInvoiceDialog = checkoutItems
                                    viewModel.checkoutCart()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                                modifier = Modifier.testTag("checkout_button")
                            ) {
                                Icon(Icons.Default.Check, "Checkout")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bayar", fontWeight = FontWeight.Bold)
                            }
                        }

                        // Sliding Modal Bottom Sheet or inline detail expanded section
                        if (showCartDetailsSheet) {
                            Dialog(
                                onDismissRequest = { showCartDetailsSheet = false },
                                properties = DialogProperties(usePlatformDefaultWidth = false)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(0.7f)
                                            .testTag("cart_sheet_dialog"),
                                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Detail Keranjang",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(onClick = { showCartDetailsSheet = false }) {
                                                Icon(Icons.Default.Close, "Close")
                                            }
                                        }

                                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                                        LazyColumn(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            cart.forEach { (itemId, qty) ->
                                                val prod = viewModel.allItems.value.find { it.id == itemId }
                                                prod?.let { item ->
                                                    item {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = item.name,
                                                                    style = MaterialTheme.typography.bodyLarge,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                Text(
                                                                    text = "${item.price.formatRupiah()} x $qty",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.outline
                                                                )
                                                            }
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                IconButton(
                                                                    onClick = { viewModel.updateCartQty(item, qty - 1) },
                                                                    colors = IconButtonDefaults.iconButtonColors(containerColor = SkyBackground)
                                                                ) {
                                                                    Icon(Icons.Default.Remove, "Kurang")
                                                                }
                                                                Text(
                                                                    text = qty.toString(),
                                                                    style = MaterialTheme.typography.bodyLarge,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                IconButton(
                                                                    onClick = { viewModel.updateCartQty(item, qty + 1) },
                                                                    colors = IconButtonDefaults.iconButtonColors(containerColor = SkyBackground)
                                                                ) {
                                                                    Icon(Icons.Default.Add, "Tambah")
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Total Tagihan:",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = totalCartAmount.formatRupiah(),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = SkyPrimary
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(16.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.clearCart()
                                                    showCartDetailsSheet = false
                                                },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningOrange),
                                                border = BorderStroke(1.dp, WarningOrange),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Kosongkan")
                                            }

                                            Button(
                                                onClick = {
                                                    val checkoutItems = cart.mapNotNull { (id, qty) ->
                                                        val prod = viewModel.allItems.value.find { it.id == id }
                                                        prod?.let { Pair(it, qty) }
                                                    }
                                                    invoiceTotal = totalCartAmount
                                                    showInvoiceDialog = checkoutItems
                                                    viewModel.checkoutCart()
                                                    showCartDetailsSheet = false
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Bayar Sekarang")
                                            }
                                        }
                                    } // Card
                                } // Box
                            } // Dialog
                        }
                        }
                    }
                }
            }
        }

        // 4. Success Invoice Receipt Dialog
        showInvoiceDialog?.let { checkedItems ->
            Dialog(
                onDismissRequest = { showInvoiceDialog = null },
                properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .padding(16.dp)
                        .testTag("invoice_success_dialog"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .background(Color(0xFF10B981).copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Success",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Transaksi Sukses!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )

                        Text(
                            text = "Stok barang otomatis berkurang",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                        // Receipt Details
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            checkedItems.forEach { (item, qty) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${item.name} x $qty",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = (item.price * qty).formatRupiah(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SkyOnBackground
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "TOTAL",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = invoiceTotal.formatRupiah(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SkyPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = { showInvoiceDialog = null },
                            colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invoice_close_button")
                        ) {
                            Text("Selesai")
                        }
                    }
                }
            }
        }
    }
}

// --- Product Grid Item Composable ---
@Composable
fun ProductGridItem(
    item: ItemEntity,
    qtyInCart: Int,
    onAddToCart: () -> Unit,
    onRemoveFromCart: () -> Unit,
    onUpdateQty: (Int) -> Unit
) {
    val isOutOfStock = item.stock <= 0
    val isLowStock = item.stock <= item.minStock && !isOutOfStock

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_item_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (qtyInCart > 0) 2.dp else if (isLowStock) 1.dp else 0.5.dp,
            color = if (qtyInCart > 0) SkyPrimary else if (isLowStock) WarningOrange.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Category Badge
            Box(
                modifier = Modifier
                    .background(SkyPrimary.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = item.category,
                    fontSize = 10.sp,
                    color = SkyPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Name
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SkyOnBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Price
            Text(
                text = item.price.formatRupiah(),
                style = MaterialTheme.typography.bodyMedium,
                color = SkyPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Stock Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isOutOfStock) {
                    Text(
                        text = "Habis",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningOrange,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = "Stock",
                            tint = if (isLowStock) WarningOrange else SkyOnBackground.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Stok: ${item.stock}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLowStock) WarningOrange else SkyOnBackground.copy(alpha = 0.7f),
                            fontWeight = if (isLowStock) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Actions (Add or Quantity selector)
            if (qtyInCart == 0) {
                Button(
                    onClick = onAddToCart,
                    enabled = !isOutOfStock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .testTag("add_to_cart_btn_${item.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onUpdateQty(qtyInCart - 1) },
                        modifier = Modifier
                            .size(32.dp)
                            .background(SkyBackground, CircleShape)
                            .testTag("cart_dec_btn_${item.id}")
                    ) {
                        Icon(Icons.Default.Remove, "Less", modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = qtyInCart.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = SkyOnBackground
                    )
                    IconButton(
                        onClick = { onUpdateQty(qtyInCart + 1) },
                        modifier = Modifier
                            .size(32.dp)
                            .background(SkyBackground, CircleShape)
                            .testTag("cart_inc_btn_${item.id}")
                    ) {
                        Icon(Icons.Default.Add, "More", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

// --- INVENTORY / STOCK TAB ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockTab(viewModel: KiosViewModel) {
    val items by viewModel.filteredItems.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var itemToEdit by remember { mutableStateOf<ItemEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<ItemEntity?>(null) }

    val categories = listOf("Semua", "Makanan", "Minuman", "Sembako", "Alat Tulis", "Lainnya")

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Search Bar & Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Kelola Stok Barang",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = SkyOnBackground
                        )
                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                            modifier = Modifier.testTag("add_item_fab_dashboard")
                        ) {
                            Icon(Icons.Default.Add, "Tambah")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Barang")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Cari barang atau scan SKU...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stock_search_input"),
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories) { category ->
                            val isSelected = selectedCategory == category
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setSelectedCategory(category) },
                                label = { Text(category) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkyPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // 2. Product List
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Category,
                            contentDescription = "Empty",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Belum ada barang di kategori ini.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("stock_item_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items) { item ->
                        StockListItem(
                            item = item,
                            onEdit = { itemToEdit = item },
                            onDelete = { itemToDelete = item }
                        )
                    }
                }
            }
        }

        // --- Add Item Dialog ---
        if (showAddDialog) {
            ItemFormDialog(
                title = "Tambah Barang Baru",
                onDismiss = { showAddDialog = false },
                onSave = { name, stock, minStock, price, costPrice, cat, sku ->
                    viewModel.addItem(name, stock, minStock, price, costPrice, cat, sku)
                    showAddDialog = false
                }
            )
        }

        // --- Edit Item Dialog ---
        itemToEdit?.let { item ->
            ItemFormDialog(
                title = "Edit Barang",
                item = item,
                onDismiss = { itemToEdit = null },
                onSave = { name, stock, minStock, price, costPrice, cat, sku ->
                    viewModel.updateItem(
                        item.copy(
                            name = name,
                            stock = stock,
                            minStock = minStock,
                            price = price,
                            costPrice = costPrice,
                            category = cat,
                            sku = sku
                        )
                    )
                    itemToEdit = null
                }
            )
        }

        // --- Delete Confirmation Dialog ---
        itemToDelete?.let { item ->
            AlertDialog(
                onDismissRequest = { itemToDelete = null },
                title = { Text("Hapus Barang?") },
                text = { Text("Apakah Anda yakin ingin menghapus '${item.name}' dari database? Tindakan ini tidak dapat dibatalkan.") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteItem(item)
                            itemToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WarningOrange),
                        modifier = Modifier.testTag("delete_confirm_btn")
                    ) {
                        Text("Hapus", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { itemToDelete = null }) {
                        Text("Batal")
                    }
                },
                modifier = Modifier.testTag("delete_confirm_dialog")
            )
        }
    }
}

// --- Stock List Item Row ---
@Composable
fun StockListItem(
    item: ItemEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isLowStock = item.stock <= item.minStock

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stock_row_item_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isLowStock) 1.5.dp else 0.5.dp,
            color = if (isLowStock) WarningOrange else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SkyOnBackground
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(SkyPrimary.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(item.category, fontSize = 9.sp, color = SkyPrimary, fontWeight = FontWeight.Bold)
                    }
                }

                if (item.sku.isNotEmpty()) {
                    Text(
                        text = "SKU: ${item.sku}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column {
                        Text("Harga Jual", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                        Text(item.price.formatRupiah(), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Column {
                        Text("Harga Modal", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                        Text(item.costPrice.formatRupiah(), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Column {
                        Text("Stok Aktif", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = "${item.stock} / ${item.minStock} min",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isLowStock) WarningOrange else SkyPrimary
                        )
                    }
                }

                // If low stock, show an active red alert
                if (isLowStock) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(SoftWarningBg, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Warning",
                            tint = WarningOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Peringatan! Stok hampir habis",
                            fontSize = 10.sp,
                            color = WarningOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Edit / Delete buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_btn_${item.id}")
                ) {
                    Icon(Icons.Default.Edit, "Edit", tint = SkyPrimary)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_btn_${item.id}")
                ) {
                    Icon(Icons.Default.Delete, "Hapus", tint = WarningOrange)
                }
            }
        }
    }
}

// --- Reusable Item Input Dialog Form ---
@Composable
fun ItemFormDialog(
    title: String,
    item: ItemEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, stock: Int, minStock: Int, price: Double, costPrice: Double, category: String, sku: String) -> Unit
) {
    var name by remember { mutableStateOf(item?.name ?: "") }
    var sku by remember { mutableStateOf(item?.sku ?: "") }
    var stockStr by remember { mutableStateOf(item?.stock?.toString() ?: "") }
    var minStockStr by remember { mutableStateOf(item?.minStock?.toString() ?: "5") }
    var priceStr by remember { mutableStateOf(item?.price?.toInt()?.toString() ?: "") }
    var costPriceStr by remember { mutableStateOf(item?.costPrice?.toInt()?.toString() ?: "") }
    var category by remember { mutableStateOf(item?.category ?: "Makanan") }

    val categories = listOf("Makanan", "Minuman", "Sembako", "Alat Tulis", "Lainnya")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("item_form_dialog"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SkyPrimary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Barang") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_item_name"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("SKU / Barcode (Opsional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_item_sku"),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = stockStr,
                        onValueChange = { stockStr = it },
                        label = { Text("Stok Awal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_item_stock"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = minStockStr,
                        onValueChange = { minStockStr = it },
                        label = { Text("Stok Minimum") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_item_min_stock"),
                        singleLine = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Harga Jual (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_item_price"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = costPriceStr,
                        onValueChange = { costPriceStr = it },
                        label = { Text("Harga Modal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_item_cost"),
                        singleLine = true
                    )
                }

                // Category selection dropdown/tabs
                Text("Kategori:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { cat ->
                        val isSel = category == cat
                        ElevatedFilterChip(
                            selected = isSel,
                            onClick = { category = cat },
                            modifier = Modifier.testTag("form_category_$cat"),
                            label = { Text(cat) },
                            colors = FilterChipDefaults.elevatedFilterChipColors(
                                selectedContainerColor = SkyPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal")
                    }

                    Button(
                        onClick = {
                            val stock = stockStr.toIntOrNull() ?: 0
                            val minStock = minStockStr.toIntOrNull() ?: 5
                            val price = priceStr.toDoubleOrNull() ?: 0.0
                            val costPrice = costPriceStr.toDoubleOrNull() ?: 0.0

                            if (name.isNotBlank() && price > 0.0) {
                                onSave(name, stock, minStock, price, costPrice, category, sku)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_item_button"),
                        enabled = name.isNotBlank() && priceStr.isNotBlank()
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- AUTOMATED DAILY REPORTS TAB ---
@Composable
fun ReportsTab(viewModel: KiosViewModel) {
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val allItems by viewModel.allItems.collectAsStateWithLifecycle()

    var selectedTransactionForDetails by remember { mutableStateOf<TransactionEntity?>(null) }
    var transactionDetailsList by remember { mutableStateOf<List<TransactionItemEntity>>(emptyList()) }

    // Computations
    val startOfToday = viewModel.getStartOfToday()
    val todayTransactions = remember(transactions) {
        transactions.filter { it.timestamp >= startOfToday }
    }
    val totalRevenue = remember(todayTransactions) {
        todayTransactions.sumOf { it.totalAmount }
    }
    val totalProfit = remember(todayTransactions) {
        todayTransactions.sumOf { it.totalProfit }
    }

    // Effect to fetch transaction items when selected
    LaunchedEffect(selectedTransactionForDetails) {
        selectedTransactionForDetails?.let { tx ->
            viewModel.getItemsForTransaction(tx.id) { details ->
                transactionDetailsList = details
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reports_scrollable"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Report Main Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, SkyPrimary.copy(alpha = 0.15f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Laporan Transaksi Harian",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = SkySecondary
                            )
                            Text(
                                text = "Dibuat otomatis pada ${System.currentTimeMillis().formatDateTime()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.AutoGraph,
                            contentDescription = "Auto",
                            tint = Color(0xFF10B981)
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Total Transaksi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                text = "${todayTransactions.size} Transaksi",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SkyOnBackground
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Margin Keuntungan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            val profitMarginPercent = if (totalRevenue > 0.0) {
                                (totalProfit / totalRevenue * 100).toInt()
                            } else {
                                0
                            }
                            Text(
                                text = "$profitMarginPercent% Profit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Big Revenue Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SkyBackground, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "OMSET HARI INI",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SkySecondary
                                )
                                Text(
                                    text = totalRevenue.formatRupiah(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = SkyPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "PROFIT BERSIH",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                                Text(
                                    text = totalProfit.formatRupiah(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Transaction List Header
        item {
            Text(
                text = "Riwayat Transaksi Hari Ini",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SkyOnBackground
            )
        }

        // 3. Transactions rows
        if (todayTransactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "No Tx",
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Belum ada transaksi hari ini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        } else {
            items(todayTransactions) { tx ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedTransactionForDetails = tx }
                        .testTag("tx_history_item_${tx.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color(0xFF10B981).copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Receipt,
                                    contentDescription = "Receipt",
                                    tint = Color(0xFF10B981)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "TX-${tx.id}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SkyOnBackground
                                )
                                Text(
                                    text = tx.timestamp.formatDateTime(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = tx.totalAmount.formatRupiah(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SkyPrimary
                            )
                            Text(
                                text = "+${tx.totalProfit.formatRupiah()} profit",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF10B981),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Past Transaction Details Invoice Dialog
    selectedTransactionForDetails?.let { tx ->
        Dialog(onDismissRequest = { selectedTransactionForDetails = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .padding(16.dp)
                    .testTag("tx_detail_dialog"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Detail Transaksi TX-${tx.id}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SkyPrimary
                    )
                    Text(
                        text = tx.timestamp.formatDateTime(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    if (transactionDetailsList.isEmpty()) {
                        CircularProgressIndicator(color = SkyPrimary)
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            transactionDetailsList.forEach { detail ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = detail.itemName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${detail.price.formatRupiah()} x ${detail.quantity}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                    Text(
                                        text = (detail.price * detail.quantity).formatRupiah(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SkyOnBackground
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Total Pembayaran",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tx.totalAmount.formatRupiah(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SkyPrimary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Keuntungan Bersih",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = tx.totalProfit.formatRupiah(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { selectedTransactionForDetails = null },
                        colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("close_detail_btn")
                    ) {
                        Text("Tutup")
                    }
                }
            }
        }
    }
}

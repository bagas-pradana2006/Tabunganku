package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.components.TransactionItemRow
import com.example.ui.theme.*
import com.example.util.Formatters

enum class TransactionSortOrder(val label: String) {
    NEWEST_FIRST("Terbaru"),
    OLDEST_FIRST("Terlama"),
    HIGHEST_AMOUNT("Nominal Terbesar"),
    LOWEST_AMOUNT("Nominal Terkecil")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onDeleteTransactionClick: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var selectedGoalFilter by remember { mutableStateOf<Long?>(null) }
    var sortOrder by remember { mutableStateOf(TransactionSortOrder.NEWEST_FIRST) }
    var showSortMenu by remember { mutableStateOf(false) }

    // Filter & Sort logic
    val filteredTransactions = remember(
        transactions,
        searchQuery,
        selectedTypeFilter,
        selectedCategoryFilter,
        selectedGoalFilter,
        sortOrder
    ) {
        transactions
            .filter { tx ->
                // Type filter
                val matchType = selectedTypeFilter == null || tx.type == selectedTypeFilter
                // Category filter
                val matchCategory = selectedCategoryFilter == null || tx.categoryName.equals(selectedCategoryFilter, ignoreCase = true)
                // Goal filter
                val matchGoal = selectedGoalFilter == null || tx.savingsGoalId == selectedGoalFilter
                // Search query
                val matchSearch = searchQuery.isBlank() ||
                        tx.description.contains(searchQuery, ignoreCase = true) ||
                        tx.categoryName.contains(searchQuery, ignoreCase = true) ||
                        (tx.savingsGoalName?.contains(searchQuery, ignoreCase = true) == true) ||
                        tx.amount.toString().contains(searchQuery)

                matchType && matchCategory && matchGoal && matchSearch
            }
            .let { list ->
                when (sortOrder) {
                    TransactionSortOrder.NEWEST_FIRST -> list.sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.time }.thenByDescending { it.id })
                    TransactionSortOrder.OLDEST_FIRST -> list.sortedWith(compareBy<TransactionEntity> { it.date }.thenBy { it.time }.thenBy { it.id })
                    TransactionSortOrder.HIGHEST_AMOUNT -> list.sortedByDescending { it.amount }
                    TransactionSortOrder.LOWEST_AMOUNT -> list.sortedBy { it.amount }
                }
            }
    }

    // Group transactions by date for scannability
    val groupedTransactions = remember(filteredTransactions) {
        filteredTransactions.groupBy { it.date }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("transactions_screen"),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTransactionClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .padding(bottom = 60.dp)
                    .testTag("fab_add_transaction")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Transaksi")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search & Sort Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari catatan, kategori...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Hapus Pencarian", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_transaction_input")
                )

                // Sort Button
                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .testTag("btn_sort_transactions")
                    ) {
                        Icon(Icons.Default.Sort, contentDescription = "Urutkan")
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        TransactionSortOrder.values().forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = order.label,
                                        fontWeight = if (sortOrder == order) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sortOrder == order) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    sortOrder = order
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Type Filter Chips Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedTypeFilter == null,
                        onClick = { selectedTypeFilter = null },
                        label = { Text("Semua (${transactions.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTypeFilter == TransactionType.INCOME,
                        onClick = { selectedTypeFilter = if (selectedTypeFilter == TransactionType.INCOME) null else TransactionType.INCOME },
                        label = { Text("🟢 Pemasukan") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTypeFilter == TransactionType.EXPENSE,
                        onClick = { selectedTypeFilter = if (selectedTypeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE },
                        label = { Text("🔴 Pengeluaran") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTypeFilter == TransactionType.SAVE,
                        onClick = { selectedTypeFilter = if (selectedTypeFilter == TransactionType.SAVE) null else TransactionType.SAVE },
                        label = { Text("🔵 Menabung") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTypeFilter == TransactionType.WITHDRAW,
                        onClick = { selectedTypeFilter = if (selectedTypeFilter == TransactionType.WITHDRAW) null else TransactionType.WITHDRAW },
                        label = { Text("🟠 Ambil Tabungan") }
                    )
                }
            }

            // Transaction List
            if (filteredTransactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = "🔍", fontSize = 42.sp)
                        Text(
                            text = if (searchQuery.isNotBlank() || selectedTypeFilter != null) "Tidak ada transaksi yang cocok." else "Belum ada transaksi.",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (searchQuery.isNotBlank() || selectedTypeFilter != null) "Coba sesuaikan kata kunci atau filter pencarian." else "Tekan tombol + untuk mulai mencatat keuanganmu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groupedTransactions.forEach { (dateStr, dateTxs) ->
                        item(key = "header_$dateStr") {
                            val dayTotalExpense = dateTxs.filter { it.type == TransactionType.EXPENSE || it.type == TransactionType.PURCHASE }.sumOf { it.amount }
                            val dayTotalIncome = dateTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = Formatters.getRelativeDateLabel(dateStr),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (dayTotalIncome > 0) {
                                        Text(
                                            text = "+${Formatters.formatRupiah(dayTotalIncome)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = IncomeGreen
                                        )
                                    }
                                    if (dayTotalExpense > 0) {
                                        Text(
                                            text = "-${Formatters.formatRupiah(dayTotalExpense)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ExpenseRed
                                        )
                                    }
                                }
                            }
                        }

                        items(dateTxs, key = { it.id }) { tx ->
                            TransactionItemRow(
                                transaction = tx,
                                onClick = { onTransactionClick(tx) }
                            )
                        }
                    }
                }
            }
        }
    }
}

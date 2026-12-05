package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.window.Dialog
import com.example.data.model.GoalAllocationEntity
import com.example.data.model.SOURCE_DAILY
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionType
import com.example.ui.components.CurrencyInputField
import com.example.ui.components.SavingsGoalCard
import com.example.ui.theme.*
import com.example.util.Formatters

@Composable
fun SavingsGoalsScreen(
    activeGoals: List<SavingsGoalEntity>,
    allGoals: List<SavingsGoalEntity>,
    savingsBalance: Long,
    totalAllocated: Long,
    unallocatedSavings: Long,
    onAddGoalClick: () -> Unit,
    onGoalClick: (SavingsGoalEntity) -> Unit,
    onAddFundsToGoal: (SavingsGoalEntity) -> Unit,
    onPurchaseGoal: (SavingsGoalEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Aktif, 1 = Sudah Dibeli, 2 = Arsip

    val displayedGoals = remember(allGoals, selectedTab) {
        when (selectedTab) {
            0 -> allGoals.filter { !it.isArchived && !it.isPurchased }
            1 -> allGoals.filter { it.isPurchased }
            else -> allGoals.filter { it.isArchived && !it.isPurchased }
        }
    }

    val isOverAllocated = totalAllocated > savingsBalance

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("savings_goals_screen"),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddGoalClick,
                containerColor = SaveBlue,
                contentColor = Color.White,
                modifier = Modifier
                    .padding(bottom = 60.dp)
                    .testTag("fab_add_goal")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Target Tabungan")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Target Tabungan",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Kumpulkan uang untuk barang atau impianmu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Savings Balance Overview Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_overview_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SaveBlueLight.copy(alpha = 0.6f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Saldo Tabungan",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = SaveBlue
                            )
                            Text(
                                text = Formatters.formatRupiah(savingsBalance),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = SaveBlue
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Divider(color = SaveBlue.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Dialokasikan ke Target",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.formatRupiah(totalAllocated),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOverAllocated) ExpenseRed else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Tabungan Bebas (Unallocated)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.formatRupiah(unallocatedSavings),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldGreen
                                )
                            }
                        }

                        if (isOverAllocated) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = ExpenseRedLight,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Alokasi target melebihi Saldo Tabungan (${Formatters.formatRupiah(totalAllocated - savingsBalance)}).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ExpenseRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tab Selector (Aktif / Sudah Dibeli / Arsip)
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    divider = {}
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Aktif (${allGoals.count { !it.isArchived && !it.isPurchased }})", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Dibeli (${allGoals.count { it.isPurchased }})", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Arsip (${allGoals.count { it.isArchived && !it.isPurchased }})", fontWeight = FontWeight.Bold) }
                    )
                }
            }

            // Goal Items
            if (displayedGoals.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = when (selectedTab) {
                                    0 -> "🎯"
                                    1 -> "🛍️"
                                    else -> "📦"
                                },
                                fontSize = 42.sp
                            )
                            Text(
                                text = when (selectedTab) {
                                    0 -> "Belum ada target tabungan aktif."
                                    1 -> "Belum ada barang yang dibeli."
                                    else -> "Belum ada target yang diarsipkan."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when (selectedTab) {
                                    0 -> "Buat target untuk barang yang ingin kamu beli agar lebih termotivasi."
                                    1 -> "Barang target yang sudah dibeli dengan Saldo Tabungan atau Sehari-hari akan muncul di sini."
                                    else -> "Target yang dibatalkan dapat diarsipkan di sini."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (selectedTab == 0) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = onAddGoalClick,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SaveBlue)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("+ Buat Target Baru")
                                }
                            }
                        }
                    }
                }
            } else {
                items(displayedGoals, key = { it.id }) { goal ->
                    SavingsGoalCard(
                        goal = goal,
                        onClick = { onGoalClick(goal) },
                        onAddFundsClick = if (!goal.isPurchased && !goal.isArchived) { { onAddFundsToGoal(goal) } } else null,
                        onPurchaseClick = if (!goal.isPurchased && !goal.isArchived) { { onPurchaseGoal(goal) } } else null
                    )
                }
            }
        }
    }
}

@Composable
fun GoalDetailDialog(
    goal: SavingsGoalEntity,
    onDismiss: () -> Unit,
    onEditGoal: () -> Unit,
    onToggleArchive: () -> Unit,
    onDeleteGoal: () -> Unit,
    onAddFunds: () -> Unit,
    onPurchaseItem: () -> Unit,
    /** Riwayat alokasi dana target ini (terbaru dulu). */
    allocations: List<GoalAllocationEntity> = emptyList(),
    /** Batalkan alokasi penanda (yang tidak berasal dari transaksi). */
    onCancelAllocation: (GoalAllocationEntity) -> Unit = {}
) {
    var pendingCancel by remember { mutableStateOf<GoalAllocationEntity?>(null) }
    var confirmDeleteGoal by remember { mutableStateOf(false) }
    val progress = if (goal.targetAmount > 0) {
        (goal.currentAmount.toFloat() / goal.targetAmount.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val percentage = (progress * 100).toInt()
    val isCompleted = goal.currentAmount >= goal.targetAmount
    val remaining = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0L)
    val isPurchased = goal.isPurchased

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_detail_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header with Emoji
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isPurchased -> MaterialTheme.colorScheme.primaryContainer
                                        isCompleted -> IncomeGreenLight
                                        else -> SaveBlueLight
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = goal.icon.ifBlank { "🎯" }, fontSize = 24.sp)
                        }
                        Column {
                            Text(
                                text = goal.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (isPurchased) {
                                Text(
                                    text = "🛍️ Sudah Dibeli (${Formatters.formatIndoDate(goal.purchaseDate ?: "")})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            } else if (isCompleted) {
                                Text(
                                    text = "🎉 Target tercapai (100%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IncomeGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (!isPurchased) {
                    // Progress Bar
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = if (isCompleted) IncomeGreen else SaveBlue,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Numbers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Terkumpul", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text(text = Formatters.formatRupiah(goal.currentAmount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SaveBlue)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "Target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text(text = Formatters.formatRupiah(goal.targetAmount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "Kurang", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text(text = Formatters.formatRupiah(remaining), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isCompleted) IncomeGreen else ExpenseRed)
                        }
                    }
                } else {
                    // Purchase Info
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Harga Beli:", style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatRupiah(goal.purchasePrice ?: goal.targetAmount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            if ((goal.fundedFromSavings ?: 0L) > 0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Dari Saldo Tabungan:", style = MaterialTheme.typography.bodySmall)
                                    Text(Formatters.formatRupiah(goal.fundedFromSavings ?: 0L), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = SaveBlue)
                                }
                            }
                            if ((goal.fundedFromDaily ?: 0L) > 0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Dari Saldo Sehari-hari:", style = MaterialTheme.typography.bodySmall)
                                    Text(Formatters.formatRupiah(goal.fundedFromDaily ?: 0L), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = EmeraldGreen)
                                }
                            }
                        }
                    }
                }

                if (goal.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = goal.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (goal.targetDate != null && goal.targetDate.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "📅 Target Selesai: ${Formatters.formatIndoDate(goal.targetDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                // Riwayat Alokasi Dana (5 terbaru)
                if (allocations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Riwayat Dana Target",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    allocations.take(5).forEach { a ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (if (a.amount >= 0) "+" else "−") + Formatters.formatRupiah(kotlin.math.abs(a.amount)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (a.amount >= 0) SaveBlue else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = Formatters.formatIndoShortDate(a.date) + " · " +
                                        (if (a.source == SOURCE_DAILY) "💰 di Sehari-hari" else "🏦 di Tabungan") +
                                        (if (a.transactionId != null) " · dari transaksi" else ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (a.transactionId == null && !isPurchased) {
                                TextButton(onClick = { pendingCancel = a }) {
                                    Text("Batalkan", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    if (allocations.size > 5) {
                        Text(
                            text = "dan ${allocations.size - 5} catatan lainnya",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                if (!isPurchased) {
                    Spacer(modifier = Modifier.height(20.dp))

                    // Action Buttons (Tambah Dana & Beli Barang)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onAddFunds()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+ Tambah Dana")
                        }

                        Button(
                            onClick = {
                                onDismiss()
                                onPurchaseItem()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCompleted) ForestGreen else MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("🛒 Beli Barang")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Secondary Action Row (Edit, Archive, Delete)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = {
                        onDismiss()
                        onEditGoal()
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit")
                    }

                    TextButton(onClick = {
                        onDismiss()
                        onToggleArchive()
                    }) {
                        Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (goal.isArchived) "Aktifkan" else "Arsipkan")
                    }

                    TextButton(
                        onClick = { confirmDeleteGoal = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hapus")
                    }
                }
            }
        }
    }

    if (confirmDeleteGoal) {
        AlertDialog(
            onDismissRequest = { confirmDeleteGoal = false },
            title = { Text("Hapus target ini?") },
            text = {
                Text("Target '${goal.name}' dan riwayat dananya akan dihapus. Saldo tidak berubah, dan transaksi Menabung yang pernah dicatat tetap ada di riwayat transaksi.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteGoal = false
                        onDismiss()
                        onDeleteGoal()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteGoal = false }) { Text("Batal") }
            }
        )
    }

    pendingCancel?.let { a ->
        AlertDialog(
            onDismissRequest = { pendingCancel = null },
            title = { Text("Batalkan alokasi?") },
            text = {
                Text("Progres target berkurang ${Formatters.formatRupiah(kotlin.math.abs(a.amount))}. Saldo kamu tidak berubah karena alokasi ini hanya penanda.")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingCancel = null
                    onCancelAllocation(a)
                }) { Text("Batalkan Alokasi") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancel = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
fun GoalFormDialog(
    editingGoal: SavingsGoalEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: String, targetAmount: Long, targetDate: String?, description: String) -> Unit
) {
    var nameInput by remember { mutableStateOf(editingGoal?.name ?: "") }
    var selectedIcon by remember { mutableStateOf(editingGoal?.icon ?: "🎯") }
    var targetAmountInput by remember { mutableStateOf(editingGoal?.targetAmount?.toString() ?: "") }
    var targetDateInput by remember { mutableStateOf(editingGoal?.targetDate ?: "") }
    var descriptionInput by remember { mutableStateOf(editingGoal?.description ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val iconOptions = listOf("🎯", "💻", "💾", "🎧", "📱", "🚗", "🏠", "✈️", "🏍️", "🎮", "📚", "🎁", "💍", "👕", "🚲")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("goal_form_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingGoal != null) "Edit Target Tabungan" else "Target Tabungan Baru",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                // Icon Selector Row
                Column {
                    Text("Pilih Ikon", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(iconOptions) { ic ->
                            val isSelected = ic == selectedIcon
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) SaveBlueLight else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { selectedIcon = ic },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = ic, fontSize = 18.sp)
                            }
                        }
                    }
                }

                // Name Input
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it
                        validationError = null
                    },
                    label = { Text("Nama Target") },
                    placeholder = { Text("Contoh: Beli SSD 2TB, Laptop") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("goal_name_input")
                )

                // Target Amount Input
                CurrencyInputField(
                    value = targetAmountInput,
                    onValueChange = {
                        targetAmountInput = it
                        validationError = null
                    },
                    label = "Target Nominal (Rp)",
                    testTag = "goal_target_amount_input"
                )

                // Optional Target Date Picker
                val goalContext = androidx.compose.ui.platform.LocalContext.current
                fun showGoalDatePicker() {
                    val dateParts = targetDateInput.split("-")
                    val cal = java.util.Calendar.getInstance()
                    val initialYear = dateParts.getOrNull(0)?.toIntOrNull() ?: cal.get(java.util.Calendar.YEAR)
                    val initialMonth = (dateParts.getOrNull(1)?.toIntOrNull() ?: (cal.get(java.util.Calendar.MONTH) + 1)) - 1
                    val initialDay = dateParts.getOrNull(2)?.toIntOrNull() ?: cal.get(java.util.Calendar.DAY_OF_MONTH)

                    android.app.DatePickerDialog(
                        goalContext,
                        { _, year, month, dayOfMonth ->
                            val formattedDate = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                            targetDateInput = formattedDate
                        },
                        initialYear,
                        initialMonth,
                        initialDay
                    ).show()
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showGoalDatePicker() }
                        .testTag("goal_target_date_input"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Target Tanggal Selesai (Opsional)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = "📅", fontSize = 15.sp)
                                Text(
                                    text = if (targetDateInput.isNotBlank()) Formatters.formatIndoDate(targetDateInput) else "Pilih Tanggal Target",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (targetDateInput.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (targetDateInput.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        if (targetDateInput.isNotBlank()) {
                            TextButton(
                                onClick = { targetDateInput = "" },
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("Hapus", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Optional Description
                OutlinedTextField(
                    value = descriptionInput,
                    onValueChange = { descriptionInput = it },
                    label = { Text("Catatan / Alasan (Opsional)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        val amount = Formatters.parseAmount(targetAmountInput)
                        if (nameInput.isBlank()) {
                            validationError = "Nama target tidak boleh kosong."
                            return@Button
                        }
                        if (amount <= 0) {
                            validationError = "Target harus lebih besar dari 0."
                            return@Button
                        }
                        onSave(
                            nameInput.trim(),
                            selectedIcon,
                            amount,
                            targetDateInput.ifBlank { null },
                            descriptionInput.trim()
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_save_goal"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SaveBlue)
                ) {
                    Text(
                        text = if (editingGoal != null) "Perbarui Target" else "Simpan Target",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

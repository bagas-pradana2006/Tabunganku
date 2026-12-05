package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CategoryEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.components.CurrencyInputField
import com.example.ui.theme.*
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormDialog(
    initialType: TransactionType = TransactionType.EXPENSE,
    editingTransaction: TransactionEntity? = null,
    categories: List<CategoryEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    dailyBalance: Long,
    savingsBalance: Long,
    allowNegativeBalance: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        type: TransactionType,
        amount: Long,
        categoryName: String,
        categoryIcon: String,
        description: String,
        date: String,
        time: String,
        savingsGoalId: Long?,
        savingsGoalName: String?
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(editingTransaction?.type ?: initialType) }
    var amountInput by remember { mutableStateOf(editingTransaction?.amount?.toString() ?: "") }
    var descriptionInput by remember { mutableStateOf(editingTransaction?.description ?: "") }
    var dateInput by remember { mutableStateOf(editingTransaction?.date ?: Formatters.getTodayDate()) }
    var timeInput by remember { mutableStateOf(editingTransaction?.time ?: Formatters.getCurrentTime()) }
    
    // Category state
    var selectedCategoryName by remember { mutableStateOf(editingTransaction?.categoryName ?: "") }
    var selectedCategoryIcon by remember { mutableStateOf(editingTransaction?.categoryIcon ?: "") }

    // Goal state for Save / Withdraw
    var selectedGoalId by remember { mutableStateOf(editingTransaction?.savingsGoalId) }
    var selectedGoalName by remember { mutableStateOf(editingTransaction?.savingsGoalName) }

    var validationError by remember { mutableStateOf<String?>(null) }

    val filteredCategories = categories.filter {
        if (selectedType == TransactionType.INCOME) !it.isExpense else it.isExpense
    }

    // Auto-select first category if empty
    LaunchedEffect(selectedType, filteredCategories) {
        if (selectedType == TransactionType.INCOME || selectedType == TransactionType.EXPENSE) {
            if (selectedCategoryName.isBlank() && filteredCategories.isNotEmpty()) {
                val first = filteredCategories.first()
                selectedCategoryName = first.name
                selectedCategoryIcon = first.icon
            } else if (filteredCategories.none { it.name == selectedCategoryName }) {
                val first = filteredCategories.firstOrNull()
                if (first != null) {
                    selectedCategoryName = first.name
                    selectedCategoryIcon = first.icon
                }
            }
        }
    }

    // Goal auto-select
    LaunchedEffect(selectedType, savingsGoals) {
        if (selectedType == TransactionType.SAVE || selectedType == TransactionType.WITHDRAW) {
            if (selectedGoalId == null && savingsGoals.isNotEmpty()) {
                val first = savingsGoals.first()
                selectedGoalId = first.id
                selectedGoalName = first.name
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f)
                .testTag("transaction_form_dialog"),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (editingTransaction != null) "Edit Transaksi" else "Tambah Transaksi",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_form_dialog")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Type Switcher Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TransactionTypeTab(
                        title = "Pemasukan",
                        isSelected = selectedType == TransactionType.INCOME,
                        selectedColor = IncomeGreen,
                        onClick = {
                            selectedType = TransactionType.INCOME
                            validationError = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TransactionTypeTab(
                        title = "Pengeluaran",
                        isSelected = selectedType == TransactionType.EXPENSE,
                        selectedColor = ExpenseRed,
                        onClick = {
                            selectedType = TransactionType.EXPENSE
                            validationError = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TransactionTypeTab(
                        title = "Menabung",
                        isSelected = selectedType == TransactionType.SAVE,
                        selectedColor = SaveBlue,
                        onClick = {
                            selectedType = TransactionType.SAVE
                            validationError = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TransactionTypeTab(
                        title = "Ambil Tabungan",
                        isSelected = selectedType == TransactionType.WITHDRAW,
                        selectedColor = WithdrawOrange,
                        onClick = {
                            selectedType = TransactionType.WITHDRAW
                            validationError = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable Form Content
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Current Available Balance Hint
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = when (selectedType) {
                            TransactionType.EXPENSE, TransactionType.SAVE -> EmeraldGreen.copy(alpha = 0.1f)
                            TransactionType.WITHDRAW -> SaveBlue.copy(alpha = 0.1f)
                            TransactionType.INCOME -> IncomeGreen.copy(alpha = 0.1f)
                            TransactionType.PURCHASE -> ForestGreenDark.copy(alpha = 0.1f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when (selectedType) {
                                    TransactionType.EXPENSE, TransactionType.SAVE -> "Saldo Sehari-hari saat ini:"
                                    TransactionType.WITHDRAW -> "Saldo Tabungan saat ini:"
                                    TransactionType.INCOME -> "Masuk ke Saldo Sehari-hari"
                                    TransactionType.PURCHASE -> "Pembelian Target Barang"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (selectedType != TransactionType.INCOME) {
                                Text(
                                    text = Formatters.formatRupiah(
                                        if (selectedType == TransactionType.WITHDRAW) savingsBalance else dailyBalance
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedType == TransactionType.WITHDRAW) SaveBlue else EmeraldGreen
                                )
                            }
                        }
                    }

                    // Amount Input
                    CurrencyInputField(
                        value = amountInput,
                        onValueChange = {
                            amountInput = it
                            validationError = null
                        },
                        label = "Nominal",
                        testTag = "form_amount_input"
                    )

                    // Live Warning if insufficient balance
                    val parsedAmount = Formatters.parseAmount(amountInput)
                    val showInsufficientWarning = when (selectedType) {
                        TransactionType.EXPENSE -> !allowNegativeBalance && dailyBalance < parsedAmount
                        TransactionType.SAVE -> dailyBalance < parsedAmount
                        TransactionType.WITHDRAW -> savingsBalance < parsedAmount
                        TransactionType.INCOME -> false
                        TransactionType.PURCHASE -> (dailyBalance + savingsBalance) < parsedAmount
                    }

                    AnimatedVisibility(visible = showInsufficientWarning) {
                        Surface(
                            color = ExpenseRedLight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(18.dp))
                                Text(
                                    text = when (selectedType) {
                                        TransactionType.EXPENSE -> "Saldo sehari-hari tidak mencukupi."
                                        TransactionType.SAVE -> "Saldo sehari-hari tidak cukup untuk ditabung."
                                        TransactionType.WITHDRAW -> "Saldo tabungan tidak mencukupi."
                                        else -> ""
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpenseRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Category Selection (For Income & Expense)
                    if (selectedType == TransactionType.INCOME || selectedType == TransactionType.EXPENSE) {
                        Column {
                            Text(
                                text = "Kategori",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(filteredCategories) { cat ->
                                    val isSelected = cat.name == selectedCategoryName
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedCategoryName = cat.name
                                                selectedCategoryIcon = cat.icon
                                            }
                                            .testTag("cat_chip_${cat.name}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(text = cat.icon, fontSize = 16.sp)
                                            Text(
                                                text = cat.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Savings Goal Selection (For Save & Withdraw)
                    if (selectedType == TransactionType.SAVE || selectedType == TransactionType.WITHDRAW) {
                        Column {
                            Text(
                                text = if (selectedType == TransactionType.SAVE) "Tujuan Target Tabungan" else "Ambil dari Target",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (savingsGoals.isEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Tabungan Umum (Belum ada target spesifik)",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    // Option: Tabungan Umum / Bebas (Tanpa Target)
                                    val isGeneralSelected = selectedGoalId == null
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isGeneralSelected) SaveBlueLight else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedGoalId = null
                                                selectedGoalName = null
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(text = "🏦", fontSize = 18.sp)
                                            Text(
                                                text = "Tabungan Umum (Unallocated)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isGeneralSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isGeneralSelected) SaveBlue else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    // Existing Goals
                                    savingsGoals.forEach { goal ->
                                        val isSelected = selectedGoalId == goal.id
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) SaveBlueLight else MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    selectedGoalId = goal.id
                                                    selectedGoalName = goal.name
                                                }
                                                .testTag("goal_option_${goal.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(text = goal.icon.ifBlank { "🎯" }, fontSize = 18.sp)
                                                    Text(
                                                        text = goal.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) SaveBlue else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Text(
                                                    text = Formatters.formatRupiah(goal.currentAmount),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SaveBlue
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Description / Catatan
                    OutlinedTextField(
                        value = descriptionInput,
                        onValueChange = { descriptionInput = it },
                        label = { Text("Catatan / Keterangan (Opsional)") },
                        placeholder = {
                            Text(
                                when (selectedType) {
                                    TransactionType.EXPENSE -> "Contoh: Nasi goreng, Bensin motor"
                                    TransactionType.INCOME -> "Contoh: Gaji bulan September"
                                    TransactionType.SAVE -> "Contoh: Nabung minggu pertama"
                                    TransactionType.WITHDRAW -> "Contoh: Dipakai kebutuhan mendesak"
                                    TransactionType.PURCHASE -> "Contoh: Beli SSD Samsung 980"
                                }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("form_description_input")
                    )

                    // Date & Time Picker Row
                    val context = androidx.compose.ui.platform.LocalContext.current

                    fun showDatePicker() {
                        val dateParts = dateInput.split("-")
                        val cal = java.util.Calendar.getInstance()
                        val initialYear = dateParts.getOrNull(0)?.toIntOrNull() ?: cal.get(java.util.Calendar.YEAR)
                        val initialMonth = (dateParts.getOrNull(1)?.toIntOrNull() ?: (cal.get(java.util.Calendar.MONTH) + 1)) - 1
                        val initialDay = dateParts.getOrNull(2)?.toIntOrNull() ?: cal.get(java.util.Calendar.DAY_OF_MONTH)

                        android.app.DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                val formattedDate = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                                dateInput = formattedDate
                                validationError = null
                            },
                            initialYear,
                            initialMonth,
                            initialDay
                        ).show()
                    }

                    fun showTimePicker() {
                        val timeParts = timeInput.split(":")
                        val cal = java.util.Calendar.getInstance()
                        val initialHour = timeParts.getOrNull(0)?.toIntOrNull() ?: cal.get(java.util.Calendar.HOUR_OF_DAY)
                        val initialMinute = timeParts.getOrNull(1)?.toIntOrNull() ?: cal.get(java.util.Calendar.MINUTE)

                        android.app.TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                val formattedTime = String.format(java.util.Locale.US, "%02d:%02d", hourOfDay, minute)
                                timeInput = formattedTime
                                validationError = null
                            },
                            initialHour,
                            initialMinute,
                            true
                        ).show()
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Date Picker Button Field
                        Surface(
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showDatePicker() }
                                .testTag("form_date_picker_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Tanggal",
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
                                        text = Formatters.formatIndoDate(dateInput),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Time Picker Button Field
                        Surface(
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showTimePicker() }
                                .testTag("form_time_picker_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Waktu",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = "🕐", fontSize = 15.sp)
                                    Text(
                                        text = timeInput.ifBlank { Formatters.getCurrentTime() },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Metadata Box when editing existing transaction
                    if (editingTransaction != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Dicatat pada:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = Formatters.formatTimestampToIndo(editingTransaction.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (editingTransaction.updatedAt > editingTransaction.createdAt) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Terakhir diubah:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = Formatters.formatTimestampToIndo(editingTransaction.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Validation Error Text
                    if (validationError != null) {
                        Text(
                            text = validationError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Save Action
                Button(
                    onClick = {
                        val amount = Formatters.parseAmount(amountInput)
                        if (amount <= 0) {
                            validationError = "Masukkan nominal lebih dari 0."
                            return@Button
                        }

                        val cleanDate = dateInput.trim().ifBlank { Formatters.getTodayDate() }
                        if (!Formatters.isValidDate(cleanDate)) {
                            validationError = "Format tanggal tidak valid. Gunakan format YYYY-MM-DD (Contoh: 2026-09-01)."
                            return@Button
                        }

                        val cleanTime = timeInput.trim().ifBlank { Formatters.getCurrentTime() }
                        if (!Formatters.isValidTime(cleanTime)) {
                            validationError = "Format waktu tidak valid. Gunakan format HH:mm (Contoh: 18:45)."
                            return@Button
                        }

                        val catName = if (selectedType == TransactionType.INCOME || selectedType == TransactionType.EXPENSE) {
                            selectedCategoryName.ifBlank { "Lainnya" }
                        } else {
                            if (selectedType == TransactionType.SAVE) "Menabung" else "Ambil Tabungan"
                        }

                        val catIcon = if (selectedType == TransactionType.INCOME || selectedType == TransactionType.EXPENSE) {
                            selectedCategoryIcon.ifBlank { "📦" }
                        } else {
                            if (selectedType == TransactionType.SAVE) "🏦" else "↩"
                        }

                        onSave(
                            selectedType,
                            amount,
                            catName,
                            catIcon,
                            descriptionInput,
                            cleanDate,
                            cleanTime,
                            if (selectedType == TransactionType.SAVE || selectedType == TransactionType.WITHDRAW) selectedGoalId else null,
                            if (selectedType == TransactionType.SAVE || selectedType == TransactionType.WITHDRAW) selectedGoalName else null
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_save_transaction"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (selectedType) {
                            TransactionType.INCOME -> IncomeGreen
                            TransactionType.EXPENSE -> ExpenseRed
                            TransactionType.SAVE -> SaveBlue
                            TransactionType.WITHDRAW -> WithdrawOrange
                            TransactionType.PURCHASE -> ForestGreenDark
                        }
                    )
                ) {
                    Text(
                        text = if (editingTransaction != null) "Perbarui Transaksi" else "Simpan Transaksi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionTypeTab(
    title: String,
    isSelected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) selectedColor else Color.Transparent
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            fontSize = 11.sp
        )
    }
}

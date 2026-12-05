package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CategoryEntity
import com.example.data.model.MonthlyBudgetEntity
import com.example.ui.components.CurrencyInputField
import com.example.ui.theme.*
import com.example.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    currentMonth: String,
    monthlyBudget: MonthlyBudgetEntity?,
    allowNegativeBalance: Boolean,
    themeMode: String,
    defaultWeeklyIncome: Long,
    initialDailyBalance: Long = 0L,
    initialSavingsBalance: Long = 0L,
    dailyReminderEnabled: Boolean,
    dailyReminderHour: Int,
    dailyReminderMinute: Int,
    lowBalanceAlertEnabled: Boolean,
    lowBalanceThreshold: Long,
    budgetAlertEnabled: Boolean,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    onSetMonthlyBudget: (amount: Long) -> Unit,
    onSetAllowNegativeBalance: (Boolean) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetDefaultWeeklyIncome: (Long) -> Unit,
    onUpdateInitialBalances: (daily: Long, savings: Long) -> Unit = { _, _ -> },
    onUpdateDailyReminder: (Boolean, Int, Int) -> Unit,
    onUpdateLowBalanceAlert: (Boolean, Long) -> Unit,
    onUpdateBudgetAlert: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onAddCategory: (name: String, icon: String, isExpense: Boolean) -> Unit,
    onUpdateCategory: (category: CategoryEntity, newName: String, newIcon: String) -> Unit,
    onDeleteCategory: (category: CategoryEntity, reassignTo: String, icon: String) -> Unit,
    onExportData: suspend () -> String,
    onImportData: (json: String, replace: Boolean) -> Unit,
    onResetAllData: () -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showWeeklyIncomeDialog by remember { mutableStateOf(false) }
    var showInitialBalanceDialog by remember { mutableStateOf(false) }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var showLowBalanceDialog by remember { mutableStateOf(false) }
    var showCategoryManagerDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportJsonString by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "Pengaturan",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Konfigurasi notifikasi, uang mingguan, kategori, dan data",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Section 1: Financial & Weekly Income Preferences
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Preferensi Keuangan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Saldo Awal (Opening Balance)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showInitialBalanceDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saldo Awal (Opening Balance)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Harian: ${Formatters.formatRupiah(initialDailyBalance)} | Tabungan: ${Formatters.formatRupiah(initialSavingsBalance)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Default Weekly Income
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showWeeklyIncomeDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Uang Mingguan Default",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${Formatters.formatRupiah(defaultWeeklyIncome)} (digunakan untuk tombol cepat)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Monthly Budget Setting
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showBudgetDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Batas Anggaran Bulanan (${Formatters.formatIndoMonthYear(currentMonth)})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (monthlyBudget != null && monthlyBudget.budgetAmount > 0)
                                    Formatters.formatRupiah(monthlyBudget.budgetAmount)
                                else "Belum diatur (Tanpa batas)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Allow Negative Balance Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Izinkan Saldo Minus (Hutang)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Pengeluaran tetap bisa dicatat meski saldo sehari-hari 0",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = allowNegativeBalance,
                            onCheckedChange = onSetAllowNegativeBalance,
                            modifier = Modifier.testTag("toggle_negative_balance")
                        )
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Category Management Entry
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showCategoryManagerDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kelola Kategori Transaksi",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${expenseCategories.size} Pengeluaran, ${incomeCategories.size} Pemasukan (Tambah / Ubah / Hapus)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }

        // Section 2: Notifications & Reminders
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Notifikasi & Pengingat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Daily Reminder Toggle & Time
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pengingat Catat Transaksi Harian",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (dailyReminderEnabled) "Aktif setiap pukul ${String.format("%02d:%02d", dailyReminderHour, dailyReminderMinute)}" else "Nonaktif",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = dailyReminderEnabled,
                            onCheckedChange = { onUpdateDailyReminder(it, dailyReminderHour, dailyReminderMinute) },
                            modifier = Modifier.testTag("toggle_daily_reminder")
                        )
                    }

                    if (dailyReminderEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showTimePickerDialog = true }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Waktu Pengingat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = String.format("%02d:%02d WIB", dailyReminderHour, dailyReminderMinute),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            OutlinedButton(onClick = { showTimePickerDialog = true }, shape = RoundedCornerShape(10.dp)) {
                                Text("Ubah Jam")
                            }
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Low Balance Alert Toggle & Threshold
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Peringatan Saldo Menipis",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (lowBalanceAlertEnabled) "Peringatkan jika saldo < ${Formatters.formatRupiah(lowBalanceThreshold)}" else "Nonaktif",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = lowBalanceAlertEnabled,
                            onCheckedChange = { onUpdateLowBalanceAlert(it, lowBalanceThreshold) },
                            modifier = Modifier.testTag("toggle_low_balance_alert")
                        )
                    }

                    if (lowBalanceAlertEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showLowBalanceDialog = true }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Batas Ambang Saldo Rendah", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = Formatters.formatRupiah(lowBalanceThreshold),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = ExpenseRed
                                )
                            }
                            OutlinedButton(onClick = { showLowBalanceDialog = true }, shape = RoundedCornerShape(10.dp)) {
                                Text("Ubah Batas")
                            }
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Budget Limit Alert Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Peringatan Batas Anggaran Bulanan",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Beri peringatan saat pengeluaran mencapai 80% atau 100% anggaran",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = budgetAlertEnabled,
                            onCheckedChange = onUpdateBudgetAlert,
                            modifier = Modifier.testTag("toggle_budget_alert")
                        )
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Test Notification Button
                    Button(
                        onClick = onSendTestNotification,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("btn_test_notification")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kirim Notifikasi Uji Coba")
                    }
                }
            }
        }

        // Section 3: Appearance (Theme)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Tema & Tampilan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeOptionChip(
                            label = "Sistem",
                            isSelected = themeMode == "SYSTEM",
                            onClick = { onSetThemeMode("SYSTEM") },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeOptionChip(
                            label = "Terang",
                            isSelected = themeMode == "LIGHT",
                            onClick = { onSetThemeMode("LIGHT") },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeOptionChip(
                            label = "Gelap",
                            isSelected = themeMode == "DARK",
                            onClick = { onSetThemeMode("DARK") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Section 4: Data Backup & Management
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Data & Cadangan (Backup)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Export JSON
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                coroutineScope.launch {
                                    exportJsonString = onExportData()
                                    showExportDialog = true
                                }
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Ekspor Data (JSON)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Simpan cadangan semua data secara lokal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Import JSON
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showImportDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, tint = SaveBlue)
                            Column {
                                Text("Impor Data (JSON)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Pulihkan data dari file backup", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Sample Data Generator
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLoadSampleData() }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Muat Data Contoh (Demo)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Isi aplikasi dengan contoh transaksi & target", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Reset All Data
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showResetConfirmDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = ExpenseRed)
                            Column {
                                Text("Reset Semua Data", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = ExpenseRed)
                                Text("Hapus semua transaksi, target, dan saldo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }

        // Section 5: Privacy & App Info
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "100% Offline & Privasi Terjaga",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Tabunganku dirancang untuk single user. Seluruh data keuangan disimpan secara offline dan lokal pada perangkat. Tidak ada akun, tidak ada perbankan eksternal, dan tanpa AI chatbot.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Versi 1.1.0 • Tabunganku Personal Finance",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }

    // Default Weekly Income Dialog
    if (showWeeklyIncomeDialog) {
        var weeklyInput by remember { mutableStateOf(if (defaultWeeklyIncome > 0) defaultWeeklyIncome.toString() else "500000") }
        Dialog(onDismissRequest = { showWeeklyIncomeDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Atur Uang Mingguan Default",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Nominal ini akan otomatis terisi saat menekan tombol '+ Uang Mingguan' di Beranda:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CurrencyInputField(
                        value = weeklyInput,
                        onValueChange = { weeklyInput = it },
                        label = "Nominal Default"
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showWeeklyIncomeDialog = false }) {
                            Text("Batal")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            val amount = Formatters.parseAmount(weeklyInput)
                            if (amount > 0) {
                                onSetDefaultWeeklyIncome(amount)
                                showWeeklyIncomeDialog = false
                            }
                        }) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }

    // Initial Balance (Opening Balance) Edit Dialog
    if (showInitialBalanceDialog) {
        var dailyInput by remember { mutableStateOf(if (initialDailyBalance > 0) initialDailyBalance.toString() else "0") }
        var savingsInput by remember { mutableStateOf(if (initialSavingsBalance > 0) initialSavingsBalance.toString() else "0") }
        var inputError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showInitialBalanceDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Ubah Saldo Awal (Opening Balance)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Koreksi saldo awal sebelum menggunakan aplikasi. Nilai ini akan dihitung sebagai saldo pembuka akun.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (inputError != null) {
                        Text(
                            text = inputError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    CurrencyInputField(
                        value = dailyInput,
                        onValueChange = {
                            dailyInput = it
                            inputError = null
                        },
                        label = "Saldo Sehari-hari Awal"
                    )

                    CurrencyInputField(
                        value = savingsInput,
                        onValueChange = {
                            savingsInput = it
                            inputError = null
                        },
                        label = "Saldo Tabungan Awal"
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showInitialBalanceDialog = false }) {
                            Text("Batal")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            val newDaily = Formatters.parseAmount(dailyInput)
                            val newSavings = Formatters.parseAmount(savingsInput)
                            if (newDaily < 0 || newSavings < 0) {
                                inputError = "Saldo awal tidak boleh kurang dari 0."
                                return@Button
                            }
                            onUpdateInitialBalances(newDaily, newSavings)
                            showInitialBalanceDialog = false
                        }) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }

    // Time Picker Dialog
    if (showTimePickerDialog) {
        var hourInput by remember { mutableStateOf(dailyReminderHour.toString()) }
        var minuteInput by remember { mutableStateOf(String.format("%02d", dailyReminderMinute)) }

        Dialog(onDismissRequest = { showTimePickerDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Atur Waktu Pengingat Harian",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = hourInput,
                            onValueChange = { if (it.length <= 2 && (it.toIntOrNull() ?: 0) in 0..23) hourInput = it },
                            label = { Text("Jam (0-23)") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Text(":", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = minuteInput,
                            onValueChange = { if (it.length <= 2 && (it.toIntOrNull() ?: 0) in 0..59) minuteInput = it },
                            label = { Text("Menit (0-59)") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showTimePickerDialog = false }) { Text("Batal") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            val h = hourInput.toIntOrNull() ?: 20
                            val m = minuteInput.toIntOrNull() ?: 0
                            onUpdateDailyReminder(true, h.coerceIn(0, 23), m.coerceIn(0, 59))
                            showTimePickerDialog = false
                        }) {
                            Text("Simpan Waktu")
                        }
                    }
                }
            }
        }
    }

    // Low Balance Threshold Dialog
    if (showLowBalanceDialog) {
        var thresholdInput by remember { mutableStateOf(lowBalanceThreshold.toString()) }
        Dialog(onDismissRequest = { showLowBalanceDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Atur Ambang Batas Saldo Rendah",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Aplikasi akan mengirimkan notifikasi peringatan jika Saldo Sehari-hari berada di bawah nominal ini:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CurrencyInputField(
                        value = thresholdInput,
                        onValueChange = { thresholdInput = it },
                        label = "Batas Nominal Saldo"
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showLowBalanceDialog = false }) { Text("Batal") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            val amount = Formatters.parseAmount(thresholdInput)
                            if (amount > 0) {
                                onUpdateLowBalanceAlert(true, amount)
                                showLowBalanceDialog = false
                            }
                        }) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }

    // Budget Dialog
    if (showBudgetDialog) {
        var budgetInput by remember { mutableStateOf(monthlyBudget?.budgetAmount?.toString() ?: "") }
        Dialog(onDismissRequest = { showBudgetDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Atur Anggaran ${Formatters.formatIndoMonthYear(currentMonth)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Masukkan batas maksimal pengeluaran bulananmu:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CurrencyInputField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it },
                        label = "Anggaran Bulanan"
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            onSetMonthlyBudget(0L)
                            showBudgetDialog = false
                        }) {
                            Text("Hapus Batas", color = ExpenseRed)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            val amount = Formatters.parseAmount(budgetInput)
                            onSetMonthlyBudget(amount)
                            showBudgetDialog = false
                        }) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }

    // Category Manager Dialog
    if (showCategoryManagerDialog) {
        CategoryManagerDialog(
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            onDismiss = { showCategoryManagerDialog = false },
            onAddCategory = onAddCategory,
            onUpdateCategory = onUpdateCategory,
            onDeleteCategory = onDeleteCategory
        )
    }

    // Export Dialog
    if (showExportDialog) {
        Dialog(onDismissRequest = { showExportDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ekspor Data Berhasil", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Cadangan JSON berisi semua transaksi, target, dan saldo kamu.", style = MaterialTheme.typography.bodySmall)

                    OutlinedTextField(
                        value = exportJsonString,
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Tabunganku Backup", exportJsonString)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Data JSON disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Salin JSON")
                        }

                        Button(
                            onClick = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, exportJsonString)
                                    type = "application/json"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Cadangan Data"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Bagikan")
                        }
                    }
                }
            }
        }
    }

    // Import Dialog
    if (showImportDialog) {
        var importInput by remember { mutableStateOf("") }
        var importModeReplace by remember { mutableStateOf(true) }

        Dialog(onDismissRequest = { showImportDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Impor Data Cadangan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Tempel teks JSON dari hasil ekspor sebelumnya:", style = MaterialTheme.typography.bodySmall)

                    OutlinedTextField(
                        value = importInput,
                        onValueChange = { importInput = it },
                        placeholder = { Text("Tempel JSON di sini...") },
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = importModeReplace,
                            onClick = { importModeReplace = true }
                        )
                        Text("Ganti Data yang Ada (Timpa)", style = MaterialTheme.typography.bodySmall)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = !importModeReplace,
                            onClick = { importModeReplace = false }
                        )
                        Text("Gabungkan dengan Data Saat Ini", style = MaterialTheme.typography.bodySmall)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showImportDialog = false }) { Text("Batal") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (importInput.isNotBlank()) {
                                    onImportData(importInput, importModeReplace)
                                    showImportDialog = false
                                }
                            }
                        ) {
                            Text("Impor Sekarang")
                        }
                    }
                }
            }
        }
    }

    // Reset Confirm Dialog
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset Semua Data?") },
            text = { Text("Tindakan ini akan menghapus seluruh catatan transaksi, target tabungan, dan saldo secara permanen. Apakah kamu yakin?") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllData()
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text("Ya, Reset Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ThemeOptionChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(vertical = 10.dp)
        )
    }
}

@Composable
fun CategoryManagerDialog(
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onAddCategory: (name: String, icon: String, isExpense: Boolean) -> Unit,
    onUpdateCategory: (category: CategoryEntity, newName: String, newIcon: String) -> Unit,
    onDeleteCategory: (category: CategoryEntity, reassignTo: String, icon: String) -> Unit
) {
    var isExpenseTab by remember { mutableStateOf(true) }
    var newCatName by remember { mutableStateOf("") }
    var newCatIcon by remember { mutableStateOf("🏷️") }

    // Edit Category Dialog State
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var editCatName by remember { mutableStateOf("") }
    var editCatIcon by remember { mutableStateOf("") }

    // Delete Category Confirm State
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val iconChoices = listOf("🍜", "🚌", "🏠", "💳", "🎮", "🛍️", "💊", "📚", "☕", "🎬", "✈️", "💰", "💼", "📈", "🎁", "🏷️")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kelola Kategori", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                TabRow(selectedTabIndex = if (isExpenseTab) 0 else 1) {
                    Tab(selected = isExpenseTab, onClick = { isExpenseTab = true }, text = { Text("Pengeluaran") })
                    Tab(selected = !isExpenseTab, onClick = { isExpenseTab = false }, text = { Text("Pemasukan") })
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Add Category Input Box
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tambah Kategori Baru", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(iconChoices) { ic ->
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (ic == newCatIcon) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                        .clickable { newCatIcon = ic },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = ic, fontSize = 16.sp)
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newCatName,
                                onValueChange = { newCatName = it },
                                placeholder = { Text("Nama kategori") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Button(
                                onClick = {
                                    if (newCatName.isNotBlank()) {
                                        onAddCategory(newCatName.trim(), newCatIcon, isExpenseTab)
                                        newCatName = ""
                                    }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Tambah")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // List of Categories
                val list = if (isExpenseTab) expenseCategories else incomeCategories
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(list) { cat ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = cat.icon, fontSize = 20.sp)
                                    Text(text = cat.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    if (cat.isDefault) {
                                        Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                                            Text(text = "Default", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), fontSize = 9.sp)
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    // Edit / Rename Category
                                    IconButton(
                                        onClick = {
                                            editingCategory = cat
                                            editCatName = cat.name
                                            editCatIcon = cat.icon
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Ubah", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    }

                                    // Delete Category (not allowed if it's default "Lainnya" or system default categories)
                                    if (!cat.isDefault && !cat.name.equals("Lainnya", ignoreCase = true)) {
                                        IconButton(
                                            onClick = { deletingCategory = cat },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = ExpenseRed, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Category Dialog
    if (editingCategory != null) {
        val cat = editingCategory!!
        Dialog(onDismissRequest = { editingCategory = null }) {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ubah Kategori", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(iconChoices) { ic ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (ic == editCatIcon) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable { editCatIcon = ic },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = ic, fontSize = 16.sp)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = editCatName,
                        onValueChange = { editCatName = it },
                        label = { Text("Nama Kategori") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Semua transaksi yang sudah dicatat dengan kategori ini akan otomatis diperbarui.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editingCategory = null }) { Text("Batal") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            if (editCatName.isNotBlank()) {
                                onUpdateCategory(cat, editCatName.trim(), editCatIcon)
                                editingCategory = null
                            }
                        }) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }

    // Delete Category Dialog with Reassignment
    if (deletingCategory != null) {
        val cat = deletingCategory!!
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text("Hapus Kategori '${cat.name}'?") },
            text = {
                Text(
                    text = "Jika kategori ini dihapus, seluruh transaksi yang pernah menggunakan kategori '${cat.name}' akan otomatis dialihkan ke kategori 'Lainnya' agar riwayat keuanganmu tetap aman dan utuh."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat, "Lainnya", "📦")
                        deletingCategory = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text("Hapus & Alihkan ke Lainnya")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) {
                    Text("Batal")
                }
            }
        )
    }
}


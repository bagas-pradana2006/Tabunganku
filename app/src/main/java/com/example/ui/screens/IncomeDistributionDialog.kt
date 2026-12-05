package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ledger.LedgerCalculator
import com.example.data.model.IncomeSourceType
import com.example.data.model.TransactionEntity
import com.example.ui.components.CurrencyInputField
import com.example.ui.theme.*
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomeDistributionDialog(
    currentDailyBalance: Long,
    currentSavingsBalance: Long,
    /** Diisi saat mengedit pemasukan yang sudah ada: form terisi otomatis dari transaksi ini. */
    editingTransaction: TransactionEntity? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        totalAmount: Long,
        dailyAmount: Long,
        savingsAmount: Long,
        source: IncomeSourceType,
        providerName: String?,
        description: String,
        date: String,
        time: String
    ) -> Unit
) {
    val editing = editingTransaction
    var selectedSource by remember {
        mutableStateOf(
            editing?.incomeSource?.let { src -> IncomeSourceType.entries.firstOrNull { it.name == src } }
                ?: IncomeSourceType.IBU
        )
    }
    var providerNameInput by remember { mutableStateOf(editing?.providerName ?: "") }
    var totalAmountInput by remember { mutableStateOf(editing?.amount?.toString() ?: "") }
    var dailyAmountInput by remember { mutableStateOf(editing?.let { LedgerCalculator.dailyPortion(it).toString() } ?: "") }
    var savingsAmountInput by remember { mutableStateOf(editing?.let { LedgerCalculator.savingsPortion(it).toString() } ?: "") }
    var descriptionInput by remember { mutableStateOf(editing?.description ?: "") }
    var dateInput by remember { mutableStateOf(editing?.date ?: Formatters.getTodayDate()) }
    var timeInput by remember { mutableStateOf(editing?.time?.ifBlank { null } ?: Formatters.getCurrentTime()) }

    // Saat mengedit, proyeksi dihitung dari saldo TANPA pemasukan lama, agar tidak terhitung dua kali.
    val baseDaily = currentDailyBalance - (editing?.let { LedgerCalculator.dailyDelta(it) } ?: 0L)
    val baseSavings = currentSavingsBalance - (editing?.let { LedgerCalculator.savingsDelta(it) } ?: 0L)
    var validationError by remember { mutableStateOf<String?>(null) }

    val totalAmount = Formatters.parseAmount(totalAmountInput)

    // Automatically recalculate distribution when source or total amount changes
    fun applyPreset(dailyPercent: Int) {
        if (selectedSource == IncomeSourceType.NENEK) {
            // Nenek is 100% to Tabungan
            dailyAmountInput = "0"
            savingsAmountInput = totalAmount.toString()
            return
        }
        val dailyVal = (totalAmount * dailyPercent) / 100
        val savingsVal = totalAmount - dailyVal
        dailyAmountInput = if (dailyVal > 0) dailyVal.toString() else "0"
        savingsAmountInput = if (savingsVal > 0) savingsVal.toString() else "0"
    }

    LaunchedEffect(selectedSource, totalAmount) {
        if (selectedSource == IncomeSourceType.NENEK) {
            dailyAmountInput = "0"
            savingsAmountInput = if (totalAmount > 0) totalAmount.toString() else ""
        } else if (dailyAmountInput.isBlank() && savingsAmountInput.isBlank() && totalAmount > 0) {
            // Default 80% daily, 20% savings for Ibu/Others
            applyPreset(80)
        } else if (totalAmount > 0) {
            val dailyVal = Formatters.parseAmount(dailyAmountInput)
            val savVal = Formatters.parseAmount(savingsAmountInput)
            if (dailyVal + savVal != totalAmount) {
                // Adjust savings automatically to match total
                val adjustedSav = (totalAmount - dailyVal).coerceAtLeast(0L)
                savingsAmountInput = adjustedSav.toString()
            }
        }
    }

    val dailyAmount = Formatters.parseAmount(dailyAmountInput)
    val savingsAmount = Formatters.parseAmount(savingsAmountInput)
    val sumDistribution = dailyAmount + savingsAmount
    val isBalanced = totalAmount > 0 && sumDistribution == totalAmount

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("income_distribution_dialog"),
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "💰", fontSize = 24.sp)
                        Column {
                            Text(
                                text = if (editing != null) "Edit Uang Masuk" else "Distribusi Uang Masuk",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Alokasikan uang ke Saldo Sehari-hari / Tabungan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_income_dialog")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable Content
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Source Selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Sumber Uang Masuk",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IncomeSourceType.values().forEach { source ->
                                val isSelected = selectedSource == source
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedSource = source
                                            validationError = null
                                        }
                                        .testTag("source_chip_${source.name}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(text = source.icon, fontSize = 20.sp)
                                        Text(
                                            text = source.labelIndo,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Optional Provider Name (for Family / Others)
                    if (selectedSource == IncomeSourceType.KELUARGA_LAIN) {
                        OutlinedTextField(
                            value = providerNameInput,
                            onValueChange = { providerNameInput = it },
                            label = { Text("Nama Pemberi (Contoh: Kakak, Om, Tante)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                    }

                    // Total Amount Input
                    CurrencyInputField(
                        value = totalAmountInput,
                        onValueChange = {
                            totalAmountInput = it
                            validationError = null
                        },
                        label = "Total Nominal Diterima",
                        testTag = "income_total_amount_input"
                    )

                    // Special rule banner for Nenek
                    if (selectedSource == IncomeSourceType.NENEK) {
                        Surface(
                            color = SaveBlueLight,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = SaveBlue, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Uang dari Nenek secara otomatis 100% masuk ke Saldo Tabungan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SaveBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else if (totalAmount > 0) {
                        // Quick percentage presets
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Pilihan Alokasi Cepat",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = { applyPreset(100) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (dailyAmount == totalAmount) EmeraldGreen else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (dailyAmount == totalAmount) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text("100% Sehari-hari", fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                                Button(
                                    onClick = { applyPreset(80) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (dailyAmount == (totalAmount * 80) / 100) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (dailyAmount == (totalAmount * 80) / 100) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text("80% : 20%", fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                                Button(
                                    onClick = { applyPreset(50) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (dailyAmount == totalAmount / 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (dailyAmount == totalAmount / 2) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text("50% : 50%", fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                                Button(
                                    onClick = { applyPreset(0) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (savingsAmount == totalAmount) SaveBlue else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (savingsAmount == totalAmount) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text("100% Tabungan", fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }

                    // Distribution Inputs
                    if (selectedSource != IncomeSourceType.NENEK) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Rincian Pembagian:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )

                                CurrencyInputField(
                                    value = dailyAmountInput,
                                    onValueChange = {
                                        dailyAmountInput = it
                                        val dVal = Formatters.parseAmount(it)
                                        if (totalAmount > 0 && dVal <= totalAmount) {
                                            savingsAmountInput = (totalAmount - dVal).toString()
                                        }
                                        validationError = null
                                    },
                                    label = "Masuk ke 💰 Saldo Sehari-hari",
                                    testTag = "income_daily_portion_input"
                                )

                                CurrencyInputField(
                                    value = savingsAmountInput,
                                    onValueChange = {
                                        savingsAmountInput = it
                                        val sVal = Formatters.parseAmount(it)
                                        if (totalAmount > 0 && sVal <= totalAmount) {
                                            dailyAmountInput = (totalAmount - sVal).toString()
                                        }
                                        validationError = null
                                    },
                                    label = "Masuk ke 🏦 Saldo Tabungan",
                                    testTag = "income_savings_portion_input"
                                )
                            }
                        }
                    }

                    // Live Balance Projection
                    if (totalAmount > 0) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Proyeksi Saldo Setelah Masuk:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("💰 Saldo Sehari-hari:", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "${Formatters.formatRupiah(currentDailyBalance)} → ${Formatters.formatRupiah(baseDaily + dailyAmount)} (+${Formatters.formatRupiah(dailyAmount)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldGreen
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("🏦 Saldo Tabungan:", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "${Formatters.formatRupiah(currentSavingsBalance)} → ${Formatters.formatRupiah(baseSavings + savingsAmount)} (+${Formatters.formatRupiah(savingsAmount)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SaveBlue
                                    )
                                }
                                Divider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("💵 Total Uang:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = Formatters.formatRupiah(baseDaily + baseSavings + totalAmount),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Description / Catatan
                    OutlinedTextField(
                        value = descriptionInput,
                        onValueChange = { descriptionInput = it },
                        label = { Text("Catatan / Keterangan (Opsional)") },
                        placeholder = { Text("Contoh: Uang saku minggu pertama") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    // Date & Time Picker Row
                    val context = androidx.compose.ui.platform.LocalContext.current

                    fun showIncomeDatePicker() {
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

                    fun showIncomeTimePicker() {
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
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showIncomeDatePicker() }
                                .testTag("income_date_picker_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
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
                                    Text(text = "📅", fontSize = 14.sp)
                                    Text(
                                        text = Formatters.formatIndoDate(dateInput),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Time Picker Button Field
                        Surface(
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showIncomeTimePicker() }
                                .testTag("income_time_picker_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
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
                                    Text(text = "🕐", fontSize = 14.sp)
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

                    // Error Banner
                    if (validationError != null || (!isBalanced && totalAmount > 0)) {
                        val errMsg = validationError ?: "Total pembagian (${Formatters.formatRupiah(sumDistribution)}) belum sama dengan total uang masuk (${Formatters.formatRupiah(totalAmount)})."
                        Surface(
                            color = ExpenseRedLight,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(18.dp))
                                Text(
                                    text = errMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpenseRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Batal")
                    }

                    Button(
                        onClick = {
                            if (totalAmount <= 0) {
                                validationError = "Masukkan total nominal yang valid."
                                return@Button
                            }
                            if (dailyAmount + savingsAmount != totalAmount) {
                                validationError = "Jumlah pembagian harus sama dengan total uang masuk."
                                return@Button
                            }
                            onConfirm(
                                totalAmount,
                                dailyAmount,
                                savingsAmount,
                                selectedSource,
                                providerNameInput.ifBlank { null },
                                descriptionInput,
                                dateInput,
                                timeInput
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_confirm_income_distribution"),
                        shape = RoundedCornerShape(14.dp),
                        enabled = totalAmount > 0 && isBalanced,
                        colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (editing != null) "Simpan Perubahan" else "Simpan Uang Masuk")
                    }
                }
            }
        }
    }
}

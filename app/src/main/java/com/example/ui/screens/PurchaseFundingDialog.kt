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
import androidx.compose.material.icons.filled.ShoppingCart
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
import com.example.data.model.FundingSource
import com.example.data.model.SavingsGoalEntity
import com.example.ui.components.CurrencyInputField
import com.example.ui.theme.*
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseFundingDialog(
    goal: SavingsGoalEntity,
    currentDailyBalance: Long,
    currentSavingsBalance: Long,
    allowNegativeBalance: Boolean,
    onDismiss: () -> Unit,
    onConfirmPurchase: (
        actualPrice: Long,
        dailyFunding: Long,
        savingsFunding: Long,
        notes: String
    ) -> Unit
) {
    var actualPriceInput by remember { mutableStateOf(goal.targetAmount.toString()) }
    var selectedSource by remember { mutableStateOf(FundingSource.SAVINGS) }
    var dailyPortionInput by remember { mutableStateOf("") }
    var savingsPortionInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val actualPrice = Formatters.parseAmount(actualPriceInput)
    val totalAvailable = currentDailyBalance + currentSavingsBalance

    // Recalculate funding amounts when mode or actual price changes
    fun recalculateFunding(mode: FundingSource) {
        when (mode) {
            FundingSource.SAVINGS -> {
                dailyPortionInput = "0"
                savingsPortionInput = actualPrice.toString()
            }
            FundingSource.DAILY -> {
                dailyPortionInput = actualPrice.toString()
                savingsPortionInput = "0"
            }
            FundingSource.BOTH -> {
                // Default: use up to available savings, remainder from daily
                val fromSavings = actualPrice.coerceAtMost(currentSavingsBalance)
                val fromDaily = (actualPrice - fromSavings).coerceAtLeast(0L)
                savingsPortionInput = fromSavings.toString()
                dailyPortionInput = fromDaily.toString()
            }
        }
    }

    LaunchedEffect(selectedSource, actualPrice) {
        if (selectedSource != FundingSource.BOTH) {
            recalculateFunding(selectedSource)
        } else if (dailyPortionInput.isBlank() && savingsPortionInput.isBlank()) {
            recalculateFunding(FundingSource.BOTH)
        }
    }

    val dailyFunding = Formatters.parseAmount(dailyPortionInput)
    val savingsFunding = Formatters.parseAmount(savingsPortionInput)
    val totalFunding = dailyFunding + savingsFunding
    val isExactFunding = actualPrice > 0 && totalFunding == actualPrice

    // Shortfall checks
    val isSavingsShortfall = selectedSource == FundingSource.SAVINGS && currentSavingsBalance < actualPrice
    val savingsShortfallAmount = if (isSavingsShortfall) actualPrice - currentSavingsBalance else 0L

    val isDailyShortfall = selectedSource == FundingSource.DAILY && currentDailyBalance < actualPrice && !allowNegativeBalance
    val dailyShortfallAmount = if (isDailyShortfall) actualPrice - currentDailyBalance else 0L

    val isBothShortfall = selectedSource == FundingSource.BOTH && (
        (dailyFunding > currentDailyBalance && !allowNegativeBalance) || (savingsFunding > currentSavingsBalance)
    )

    val isOverallInsufficient = totalAvailable < actualPrice && !allowNegativeBalance

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("purchase_funding_dialog"),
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
                        Text(text = goal.icon.ifBlank { "🛒" }, fontSize = 26.sp)
                        Column {
                            Text(
                                text = "Beli Barang Target",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = goal.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_purchase_dialog")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Content
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Target Item Overview Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Target Awal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Formatters.formatRupiah(goal.targetAmount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Progres Terkumpul", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Formatters.formatRupiah(goal.currentAmount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = ForestGreen)
                            }
                        }
                    }

                    // Actual Purchase Price Input
                    CurrencyInputField(
                        value = actualPriceInput,
                        onValueChange = {
                            actualPriceInput = it
                            validationError = null
                            if (selectedSource != FundingSource.BOTH) {
                                recalculateFunding(selectedSource)
                            }
                        },
                        label = "Harga Beli Sebenarnya (Bisa berbeda dari target)",
                        testTag = "actual_purchase_price_input"
                    )

                    // Current Real Balances Display
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Saldo Riil Saat Ini:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("💰 Saldo Sehari-hari:", style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatRupiah(currentDailyBalance), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = EmeraldGreen)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("🏦 Saldo Tabungan:", style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatRupiah(currentSavingsBalance), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SaveBlue)
                            }
                            Divider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("💵 Total Uang Tersedia:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text(Formatters.formatRupiah(totalAvailable), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Funding Source Options
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Pilih Sumber Dana:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                        // Option 1: Gunakan Saldo Tabungan
                        FundingOptionCard(
                            title = "🏦 Gunakan Saldo Tabungan",
                            subtitle = "Dipakai dari uang yang sudah disisihkan",
                            balanceAvailable = currentSavingsBalance,
                            isSelected = selectedSource == FundingSource.SAVINGS,
                            onClick = {
                                selectedSource = FundingSource.SAVINGS
                                recalculateFunding(FundingSource.SAVINGS)
                                validationError = null
                            }
                        )

                        // Shortfall alert for Tabungan
                        if (isSavingsShortfall) {
                            Surface(
                                color = ExpenseRedLight,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Saldo Tabungan kurang ${Formatters.formatRupiah(savingsShortfallAmount)}.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ExpenseRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (currentDailyBalance >= savingsShortfallAmount) {
                                        Button(
                                            onClick = {
                                                selectedSource = FundingSource.BOTH
                                                savingsPortionInput = currentSavingsBalance.toString()
                                                dailyPortionInput = (actualPrice - currentSavingsBalance).toString()
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("💡 Tutupi kekurangan dari Saldo Sehari-hari", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        // Option 2: Gunakan Saldo Sehari-hari
                        FundingOptionCard(
                            title = "💰 Gunakan Saldo Sehari-hari",
                            subtitle = "Dipakai dari uang harian / bulanan",
                            balanceAvailable = currentDailyBalance,
                            isSelected = selectedSource == FundingSource.DAILY,
                            onClick = {
                                selectedSource = FundingSource.DAILY
                                recalculateFunding(FundingSource.DAILY)
                                validationError = null
                            }
                        )

                        // Shortfall alert for Daily
                        if (isDailyShortfall) {
                            Surface(
                                color = ExpenseRedLight,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Saldo Sehari-hari kurang ${Formatters.formatRupiah(dailyShortfallAmount)}.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ExpenseRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (currentSavingsBalance >= dailyShortfallAmount) {
                                        Button(
                                            onClick = {
                                                selectedSource = FundingSource.BOTH
                                                dailyPortionInput = currentDailyBalance.toString()
                                                savingsPortionInput = (actualPrice - currentDailyBalance).toString()
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("💡 Tutupi kekurangan dari Saldo Tabungan", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        // Option 3: Gunakan Kedua Saldo (Kombinasi)
                        FundingOptionCard(
                            title = "🔀 Gunakan Kedua Saldo (Kombinasi)",
                            subtitle = "Gabungkan sebagian Tabungan & sebagian Sehari-hari",
                            balanceAvailable = totalAvailable,
                            isSelected = selectedSource == FundingSource.BOTH,
                            onClick = {
                                selectedSource = FundingSource.BOTH
                                recalculateFunding(FundingSource.BOTH)
                                validationError = null
                            }
                        )
                    }

                    // Combination input fields if BOTH selected
                    if (selectedSource == FundingSource.BOTH) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Rincian Kombinasi Dana:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                                // Quick split buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val fromSav = actualPrice.coerceAtMost(currentSavingsBalance)
                                            savingsPortionInput = fromSav.toString()
                                            dailyPortionInput = (actualPrice - fromSav).toString()
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                                    ) {
                                        Text("Maks Tabungan", fontSize = 11.sp, textAlign = TextAlign.Center)
                                    }

                                    Button(
                                        onClick = {
                                            val half = actualPrice / 2
                                            savingsPortionInput = half.toString()
                                            dailyPortionInput = (actualPrice - half).toString()
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                                    ) {
                                        Text("50% : 50%", fontSize = 11.sp, textAlign = TextAlign.Center)
                                    }

                                    Button(
                                        onClick = {
                                            val fromDaily = actualPrice.coerceAtMost(currentDailyBalance)
                                            dailyPortionInput = fromDaily.toString()
                                            savingsPortionInput = (actualPrice - fromDaily).toString()
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                                    ) {
                                        Text("Maks Sehari-hari", fontSize = 11.sp, textAlign = TextAlign.Center)
                                    }
                                }

                                CurrencyInputField(
                                    value = savingsPortionInput,
                                    onValueChange = {
                                        savingsPortionInput = it
                                        val sVal = Formatters.parseAmount(it)
                                        if (actualPrice > 0 && sVal <= actualPrice) {
                                            dailyPortionInput = (actualPrice - sVal).toString()
                                        }
                                        validationError = null
                                    },
                                    label = "Dari 🏦 Saldo Tabungan",
                                    testTag = "purchase_savings_portion_input"
                                )

                                CurrencyInputField(
                                    value = dailyPortionInput,
                                    onValueChange = {
                                        dailyPortionInput = it
                                        val dVal = Formatters.parseAmount(it)
                                        if (actualPrice > 0 && dVal <= actualPrice) {
                                            savingsPortionInput = (actualPrice - dVal).toString()
                                        }
                                        validationError = null
                                    },
                                    label = "Dari 💰 Saldo Sehari-hari",
                                    testTag = "purchase_daily_portion_input"
                                )
                            }
                        }
                    }

                    // Purchase Confirmation Summary Card
                    if (actualPrice > 0) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Ringkasan Pembelian:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Barang:", style = MaterialTheme.typography.bodySmall)
                                    Text(goal.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Harga Beli:", style = MaterialTheme.typography.bodySmall)
                                    Text(Formatters.formatRupiah(actualPrice), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                                if (savingsFunding > 0) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("🏦 Dari Saldo Tabungan:", style = MaterialTheme.typography.bodySmall)
                                        Text("- ${Formatters.formatRupiah(savingsFunding)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SaveBlue)
                                    }
                                }
                                if (dailyFunding > 0) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("💰 Dari Saldo Sehari-hari:", style = MaterialTheme.typography.bodySmall)
                                        Text("- ${Formatters.formatRupiah(dailyFunding)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = EmeraldGreen)
                                    }
                                }
                                Divider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sisa Saldo Tabungan:", style = MaterialTheme.typography.bodySmall)
                                    Text(Formatters.formatRupiah(currentSavingsBalance - savingsFunding), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sisa Saldo Sehari-hari:", style = MaterialTheme.typography.bodySmall)
                                    Text(Formatters.formatRupiah(currentDailyBalance - dailyFunding), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // Optional Notes
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text("Catatan Pembelian (Opsional)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    // Error warning
                    if (validationError != null || !isExactFunding || isOverallInsufficient) {
                        val errMsg = when {
                            validationError != null -> validationError!!
                            isOverallInsufficient -> "Total uang (${Formatters.formatRupiah(totalAvailable)}) belum cukup untuk membeli barang ini."
                            !isExactFunding -> "Total sumber dana (${Formatters.formatRupiah(totalFunding)}) harus sama dengan harga beli (${Formatters.formatRupiah(actualPrice)})."
                            else -> "Periksa kembali dana yang dipilih."
                        }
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

                // Action Buttons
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
                            if (actualPrice <= 0) {
                                validationError = "Masukkan harga beli yang valid."
                                return@Button
                            }
                            if (dailyFunding + savingsFunding != actualPrice) {
                                validationError = "Total pembagian sumber dana harus sama dengan harga beli."
                                return@Button
                            }
                            if (dailyFunding > currentDailyBalance && !allowNegativeBalance) {
                                validationError = "Saldo Sehari-hari tidak mencukupi."
                                return@Button
                            }
                            if (savingsFunding > currentSavingsBalance) {
                                validationError = "Saldo Tabungan tidak mencukupi."
                                return@Button
                            }
                            onConfirmPurchase(
                                actualPrice,
                                dailyFunding,
                                savingsFunding,
                                notesInput
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_confirm_purchase_goal"),
                        shape = RoundedCornerShape(14.dp),
                        enabled = actualPrice > 0 && isExactFunding && (allowNegativeBalance || (!isSavingsShortfall && !isDailyShortfall && !isBothShortfall)),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Konfirmasi Beli")
                    }
                }
            }
        }
    }
}

@Composable
private fun FundingOptionCard(
    title: String,
    subtitle: String,
    balanceAvailable: Long,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Tersedia:\n${Formatters.formatRupiah(balanceAvailable)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End
            )
        }
    }
}

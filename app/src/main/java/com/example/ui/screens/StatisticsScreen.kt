package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.CategoryExpenseBreakdown
import com.example.ui.viewmodel.DailySpending
import com.example.ui.viewmodel.MonthlySummary
import com.example.util.Formatters

@Composable
fun StatisticsScreen(
    selectedMonth: String,
    monthlySummary: MonthlySummary,
    categoryBreakdown: List<CategoryExpenseBreakdown>,
    dailySpendingList: List<DailySpending>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("statistics_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header & Month Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Statistik & Analisis",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ringkasan data keuangan riil tanpa AI",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(4.dp)
                    ) {
                        IconButton(onClick = onPreviousMonth, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Bulan Lalu", modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = Formatters.formatIndoMonthYear(selectedMonth),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(onClick = onNextMonth, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Bulan Depan", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Monthly Financial Comparison Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("monthly_comparison_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Arus Kas Bulan ${Formatters.formatIndoMonthYear(selectedMonth)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    val totalFlow = (monthlySummary.totalIncome + monthlySummary.totalExpense + monthlySummary.totalSaved).coerceAtLeast(1L)
                    val incRatio = monthlySummary.totalIncome.toFloat() / totalFlow.toFloat()
                    val expRatio = monthlySummary.totalExpense.toFloat() / totalFlow.toFloat()
                    val savRatio = monthlySummary.totalSaved.toFloat() / totalFlow.toFloat()

                    // Visual Proportional Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (incRatio > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(incRatio.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(IncomeGreen)
                            )
                        }
                        if (expRatio > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(expRatio.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(ExpenseRed)
                            )
                        }
                        if (savRatio > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(savRatio.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(SaveBlue)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FlowLegendItem(label = "Pemasukan", amount = monthlySummary.totalIncome, color = IncomeGreen)
                        FlowLegendItem(label = "Pengeluaran", amount = monthlySummary.totalExpense, color = ExpenseRed)
                        FlowLegendItem(label = "Ditabung", amount = monthlySummary.totalSaved, color = SaveBlue)
                    }
                }
            }
        }

        // Expense by Category Breakdown
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("expense_by_category_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Pengeluaran Berdasarkan Kategori",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    if (categoryBreakdown.isEmpty()) {
                        Text(
                            text = "Belum ada data pengeluaran pada bulan ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            categoryBreakdown.forEach { item ->
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(text = item.categoryIcon, fontSize = 18.sp)
                                            Text(
                                                text = item.categoryName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = Formatters.formatRupiah(item.totalAmount),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "%.1f%%".format(item.percentage),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Expense Spending Breakdown
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("daily_expense_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Pengeluaran Harian",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    if (dailySpendingList.isEmpty()) {
                        Text(
                            text = "Belum ada catatan pengeluaran harian.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        val maxDaily = dailySpendingList.maxOfOrNull { it.amount }?.coerceAtLeast(1L) ?: 1L
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            dailySpendingList.forEach { daily ->
                                val barRatio = (daily.amount.toFloat() / maxDaily.toFloat()).coerceIn(0.05f, 1f)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = daily.formattedDate,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(84.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(barRatio)
                                                .height(12.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(ExpenseRed.copy(alpha = 0.8f))
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatRupiah(daily.amount),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ExpenseRed,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(96.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Comprehensive Financial Summary Grid
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("summary_metrics_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Ringkasan Finansial Periode Ini",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricBox(
                            title = "Total Pemasukan",
                            value = Formatters.formatRupiah(monthlySummary.totalIncome),
                            valueColor = IncomeGreen,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBox(
                            title = "Total Pengeluaran",
                            value = Formatters.formatRupiah(monthlySummary.totalExpense),
                            valueColor = ExpenseRed,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricBox(
                            title = "Total Ditabung",
                            value = Formatters.formatRupiah(monthlySummary.totalSaved),
                            valueColor = SaveBlue,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBox(
                            title = "Ambil Tabungan",
                            value = Formatters.formatRupiah(monthlySummary.totalWithdrawn),
                            valueColor = WithdrawOrange,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricBox(
                            title = "Pengeluaran Terbesar",
                            value = Formatters.formatRupiah(monthlySummary.highestExpense),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBox(
                            title = "Kategori Terboros",
                            value = monthlySummary.mostExpensiveCategory,
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricBox(
                            title = "Rata-rata Pengeluaran",
                            value = Formatters.formatRupiah(monthlySummary.averageDailyExpense),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBox(
                            title = "Jumlah Transaksi",
                            value = "${monthlySummary.transactionCount} Transaksi",
                            valueColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowLegendItem(label: String, amount: Long, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        }
        Text(text = Formatters.formatRupiah(amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun MetricBox(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}

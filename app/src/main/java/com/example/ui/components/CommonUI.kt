package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.theme.*
import com.example.util.Formatters

@Composable
fun BalanceCardsHeader(
    dailyBalance: Long,
    savingsBalance: Long,
    totalMoney: Long,
    allocatedSavings: Long = 0L,
    unallocatedSavings: Long = 0L,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Card: Saldo Sehari-hari (Professional Polish Highlight)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_balance_hero_card"),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = SageGreenLight,
                contentColor = ForestGreenDark
            ),
            border = BorderStroke(1.dp, SageGreenBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = ForestGreenDark,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = "SALDO SEHARI-HARI",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            color = SageGreenLight,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column {
                    Text(
                        text = Formatters.formatRupiah(dailyBalance),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp
                        ),
                        color = if (dailyBalance < 0) ExpenseRed else ForestGreenDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (dailyBalance < 0) "Saldo harian negatif! Perlu pengisian." else "Uang tersedia untuk digunakan",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (dailyBalance < 0) ExpenseRed else ForestGreen,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Two Split Metric Cards: Tabungan & Total Uang
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tabungan Card
            val savingsProgress = if (totalMoney > 0) (savingsBalance.toFloat() / totalMoney.toFloat()).coerceIn(0f, 1f) else 0f
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("savings_balance_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "TABUNGAN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = Formatters.formatRupiah(savingsBalance),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    // Mini Progress Indicator
                    LinearProgressIndicator(
                        progress = { savingsProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = ForestGreen,
                        trackColor = SageProgressBg
                    )
                }
            }

            // Total Uang Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("total_balance_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "TOTAL UANG",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = Formatters.formatRupiah(totalMoney),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ForestGreenDark
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Harian + Tabungan",
                        style = MaterialTheme.typography.labelSmall,
                        color = ForestGreen,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardQuickActionsGrid(
    onWeeklyIncomeClick: () -> Unit,
    onExpenseClick: () -> Unit,
    onSaveClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onOtherIncomeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Primary prominent button: + Uang Mingguan
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_quick_weekly_income")
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onWeeklyIncomeClick),
            shape = RoundedCornerShape(18.dp),
            color = ForestGreenDark,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(SageGreenLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "💰", fontSize = 18.sp)
                    }
                    Column {
                        Text(
                            text = "+ Uang Mingguan",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Catat pemasukan mingguan untuk kebutuhan harian",
                            style = MaterialTheme.typography.bodySmall,
                            color = SageGreenLight.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = SageGreenLight,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Secondary quick actions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionButton(
                label = "Pengeluaran",
                iconVector = Icons.Default.Remove,
                badgeColor = ExpenseRed,
                onClick = onExpenseClick,
                testTag = "quick_expense_btn",
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = "Menabung",
                iconVector = Icons.Default.AccountBalance,
                badgeColor = SaveBlue,
                onClick = onSaveClick,
                testTag = "quick_save_btn",
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = "Ambil Tabungan",
                iconVector = Icons.Default.South,
                badgeColor = WithdrawOrange,
                onClick = onWithdrawClick,
                testTag = "quick_withdraw_btn",
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = "Pemasukan Lain",
                iconVector = Icons.Default.Add,
                badgeColor = IncomeGreen,
                onClick = onOtherIncomeClick,
                testTag = "quick_income_btn",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun QuickActionsRow(
    onIncomeClick: () -> Unit,
    onExpenseClick: () -> Unit,
    onSaveClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickActionButton(
            label = "Pemasukan",
            iconVector = Icons.Default.Add,
            badgeColor = IncomeGreen,
            onClick = onIncomeClick,
            testTag = "quick_income_btn",
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            label = "Pengeluaran",
            iconVector = Icons.Default.Remove,
            badgeColor = ExpenseRed,
            onClick = onExpenseClick,
            testTag = "quick_expense_btn",
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            label = "Menabung",
            iconVector = Icons.Default.SyncAlt,
            badgeColor = SaveBlue,
            onClick = onSaveClick,
            testTag = "quick_save_btn",
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            label = "Ambil Tabungan",
            iconVector = Icons.Default.South,
            badgeColor = WithdrawOrange,
            onClick = onWithdrawClick,
            testTag = "quick_withdraw_btn",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    iconVector: androidx.compose.ui.graphics.vector.ImageVector,
    badgeColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun TransactionItemRow(
    transaction: TransactionEntity,
    onClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (typeColor, typePrefix, typeBadge) = when (transaction.type) {
        TransactionType.INCOME -> Triple(IncomeGreen, "+", "Pemasukan")
        TransactionType.EXPENSE -> Triple(ExpenseRed, "-", "Pengeluaran")
        TransactionType.SAVE -> Triple(SaveBlue, "→", "Menabung")
        TransactionType.WITHDRAW -> Triple(WithdrawOrange, "←", "Ambil")
        TransactionType.PURCHASE -> Triple(ForestGreenDark, "🛍️", "Beli Target")
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("tx_item_${transaction.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category / Type Emoji Icon Box
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val icon = if (transaction.categoryIcon.isNotBlank()) {
                    transaction.categoryIcon
                } else {
                    when (transaction.type) {
                        TransactionType.INCOME -> "💰"
                        TransactionType.EXPENSE -> "💸"
                        TransactionType.SAVE -> "🏦"
                        TransactionType.WITHDRAW -> "↩️"
                        TransactionType.PURCHASE -> "🛍️"
                    }
                }
                Text(text = icon, fontSize = 20.sp)
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Transaction Details
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (transaction.categoryName.isNotBlank()) transaction.categoryName else transaction.type.labelIndo,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (transaction.savingsGoalName != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = SaveBlueLight,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = transaction.savingsGoalName,
                                style = MaterialTheme.typography.labelSmall,
                                color = SaveBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                val subtitleText = buildString {
                    if (transaction.description.isNotBlank()) {
                        append(transaction.description)
                        append(" • ")
                    }
                    append(Formatters.formatIndoShortDate(transaction.date))
                    if (transaction.time.isNotBlank()) {
                        append(", ")
                        append(transaction.time)
                    }
                }

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Amount
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$typePrefix${Formatters.formatRupiah(transaction.amount)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = typeColor
                )
            }
        }
    }
}

@Composable
fun SavingsGoalCard(
    goal: SavingsGoalEntity,
    onClick: () -> Unit,
    onAddFundsClick: (() -> Unit)? = null,
    onPurchaseClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val progress = if (goal.targetAmount > 0) {
        (goal.currentAmount.toFloat() / goal.targetAmount.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val percentage = (progress * 100).toInt()
    val isCompleted = goal.currentAmount >= goal.targetAmount
    val remaining = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0L)
    val isPurchased = goal.isPurchased

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("goal_card_${goal.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isPurchased -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                isCompleted -> SageGreenLight.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            1.dp,
            when {
                isPurchased -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                isCompleted -> SageGreenBorder
                else -> MaterialTheme.colorScheme.outline
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isPurchased -> MaterialTheme.colorScheme.primaryContainer
                                isCompleted -> SageGreenLight
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = goal.icon.ifBlank { "🎯" }, fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (goal.description.isNotBlank()) {
                        Text(
                            text = goal.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isPurchased) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "🛍️ Sudah Dibeli",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (isCompleted) {
                    Surface(
                        color = ForestGreen,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "✓ Target Tercapai",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$percentage%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!isPurchased) {
                // Progress Bar
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = ForestGreen,
                    trackColor = SageProgressBg
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Amounts Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Terkumpul",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatRupiah(goal.currentAmount),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Target",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatRupiah(goal.targetAmount),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isCompleted) "Status" else "Kurang",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isCompleted) "Siap Beli" else Formatters.formatRupiah(remaining),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isCompleted) ForestGreen else ExpenseRed
                        )
                    }
                }

                if (goal.targetDate != null && goal.targetDate.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Target Selesai: ${Formatters.formatIndoDate(goal.targetDate)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }

                // Action Buttons Row (Tambah Dana & Beli Barang)
                if (onAddFundsClick != null || onPurchaseClick != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onAddFundsClick != null) {
                            OutlinedButton(
                                onClick = onAddFundsClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_add_funds_${goal.id}"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("+ Tambah Dana", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (onPurchaseClick != null) {
                            Button(
                                onClick = onPurchaseClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_purchase_goal_${goal.id}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCompleted) ForestGreen else MaterialTheme.colorScheme.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("🛒 Beli Barang", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                // Already purchased details
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Harga Beli:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatRupiah(goal.purchasePrice ?: goal.targetAmount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        if (goal.purchaseDate != null) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Tanggal Beli:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Formatters.formatIndoDate(goal.purchaseDate), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if ((goal.fundedFromSavings ?: 0L) > 0 || (goal.fundedFromDaily ?: 0L) > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Sumber Dana:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = buildString {
                                        if ((goal.fundedFromSavings ?: 0L) > 0) append("Tabungan ${Formatters.formatRupiah(goal.fundedFromSavings ?: 0L)}")
                                        if ((goal.fundedFromDaily ?: 0L) > 0) {
                                            if (isNotEmpty()) append(" + ")
                                            append("Sehari-hari ${Formatters.formatRupiah(goal.fundedFromDaily ?: 0L)}")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyBudgetCard(
    budgetAmount: Long,
    currentExpense: Long,
    onSetBudgetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (budgetAmount > 0) {
        (currentExpense.toFloat() / budgetAmount.toFloat())
    } else 0f
    val percentage = (progress * 100).toInt()
    val remaining = budgetAmount - currentExpense

    val (statusLabel, statusColor) = when {
        percentage < 70 -> Pair("Normal", ForestGreen)
        percentage in 70..90 -> Pair("Peringatan (70-90%)", WithdrawOrange)
        percentage in 91..100 -> Pair("Mendekati Batas", ExpenseRed)
        else -> Pair("Melebihi Anggaran!", ExpenseRed)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onSetBudgetClick)
            .testTag("monthly_budget_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Anggaran Pengeluaran",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = statusColor,
                trackColor = SageProgressBg
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Pengeluaran",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatRupiah(currentExpense),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRed
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Batas Anggaran",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatRupiah(budgetAmount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (remaining >= 0) "Sisa Kuota" else "Lebih",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatRupiah(if (remaining >= 0) remaining else -remaining),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (remaining >= 0) ForestGreen else ExpenseRed
                    )
                }
            }
        }
    }
}

@Composable
fun CurrencyInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String = "Nominal",
    placeholder: String = "0",
    isError: Boolean = false,
    errorMessage: String? = null,
    modifier: Modifier = Modifier,
    testTag: String = "currency_input"
) {
    val numericVal = Formatters.parseAmount(value)
    val formattedPreview = if (numericVal > 0) Formatters.formatRupiah(numericVal) else ""

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() }
                onValueChange(filtered)
            },
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            prefix = {
                Text(
                    text = "Rp ",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            singleLine = true,
            isError = isError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        if (formattedPreview.isNotBlank()) {
            Text(
                text = "= $formattedPreview",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
        if (isError && errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun WeeklyCycleCard(
    weekDateRange: String,
    sisaMingguLalu: Long,
    pemasukanMingguIni: Long,
    danaMingguIni: Long,
    pengeluaranMingguIni: Long,
    sisaSaldoSehariHari: Long,
    onAddIncomeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_cycle_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Row: Title & Week Date Range Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "📅", fontSize = 18.sp)
                    Text(
                        text = "Minggu Ini",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = ForestGreenDark.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = weekDateRange.ifBlank { "Minggu Ini" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ForestGreenDark,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Two Split Stat Cards: Sisa dari Minggu Lalu & Pemasukan Minggu Ini
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Sisa dari Minggu Lalu Card
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "↩️ Sisa Minggu Lalu",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatRupiah(sisaMingguLalu),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Pemasukan Minggu Ini Card
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = SageGreenLight.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "📥 Pemasukan",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForestGreenDark,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "+${Formatters.formatRupiah(pemasukanMingguIni)}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = IncomeGreen
                        )
                    }
                }
            }

            // Dana Minggu Ini Highlight Box (Sisa Minggu Lalu + Pemasukan Minggu Ini)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SageGreenLight,
                border = BorderStroke(1.dp, SageGreenBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "DANA MINGGU INI",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = ForestGreenDark,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = Formatters.formatRupiah(danaMingguIni),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = ForestGreenDark
                        )
                        Text(
                            text = "${Formatters.formatRupiah(sisaMingguLalu)} (Sisa) + ${Formatters.formatRupiah(pemasukanMingguIni)} (Masuk)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForestGreen,
                            fontSize = 10.sp
                        )
                    }

                    FilledTonalButton(
                        onClick = onAddIncomeClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ForestGreenDark,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("btn_weekly_card_add_income")
                    ) {
                        Text(text = "+ Uang Masuk", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Pengeluaran & Sisa Saldo Sehari-hari Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Pengeluaran Minggu Ini",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "-${Formatters.formatRupiah(pengeluaranMingguIni)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRed
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Sisa Saldo Sehari-hari",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatRupiah(sisaSaldoSehariHari),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (sisaSaldoSehariHari < 0) ExpenseRed else ForestGreenDark
                    )
                }
            }

            // Usage progress bar if danaMingguIni > 0
            if (danaMingguIni > 0) {
                val expenseProgress = (pengeluaranMingguIni.toFloat() / danaMingguIni.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { expenseProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (expenseProgress > 0.85f) ExpenseRed else ForestGreen,
                        trackColor = SageProgressBg
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Terpakai: ${(expenseProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "Tersisa: ${( (1f - expenseProgress) * 100).toInt().coerceAtLeast(0)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForestGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickWeeklyIncomeDialog(
    defaultAmount: Long,
    onDismiss: () -> Unit,
    onConfirm: (amount: Long, date: String, notes: String) -> Unit
) {
    var amountInput by remember { mutableStateOf(if (defaultAmount > 0) defaultAmount.toString() else "500000") }
    var dateInput by remember { mutableStateOf(Formatters.getTodayDate()) }
    var notesInput by remember { mutableStateOf("Uang mingguan") }
    var validationError by remember { mutableStateOf<String?>(null) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("dialog_quick_weekly_income"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SageGreenLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("💰", fontSize = 18.sp)
                        }
                        Text(
                            text = "+ Uang Mingguan",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreenDark
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Surface(
                    color = SageGreenLight.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Pemasukan ini akan langsung masuk ke Saldo Sehari-hari dan tercatat dalam riwayat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ForestGreenDark,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                // Amount
                CurrencyInputField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it
                        validationError = null
                    },
                    label = "Nominal Uang Mingguan",
                    isError = validationError != null,
                    errorMessage = validationError,
                    testTag = "weekly_income_input"
                )

                // Date
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    label = { Text("Tanggal (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("weekly_date_input")
                )

                // Notes
                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    label = { Text("Catatan") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("weekly_notes_input")
                )

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            val parsed = Formatters.parseAmount(amountInput)
                            if (parsed <= 0) {
                                validationError = "Nominal harus lebih dari 0"
                                return@Button
                            }
                            onConfirm(parsed, dateInput, notesInput)
                        },
                        modifier = Modifier.weight(1.5f).testTag("save_weekly_income_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreenDark),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

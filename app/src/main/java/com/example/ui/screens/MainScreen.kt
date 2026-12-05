package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.components.QuickWeeklyIncomeDialog
import com.example.ui.theme.ExpenseRed
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.viewmodel.ScreenTab
import com.example.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val isSetupCompleted by viewModel.isSetupCompleted.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val balanceState by viewModel.balanceState.collectAsStateWithLifecycle()
    val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val currentWeekSummary by viewModel.currentWeekSummary.collectAsStateWithLifecycle()
    val monthlySummary by viewModel.monthlySummary.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val currentMonthBudget by viewModel.currentMonthBudget.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val activeGoals by viewModel.activeGoals.collectAsStateWithLifecycle()
    val allGoals by viewModel.allGoals.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val categoryBreakdown by viewModel.categoryBreakdown.collectAsStateWithLifecycle()
    val dailySpendingList by viewModel.dailySpendingList.collectAsStateWithLifecycle()
    val allowNegativeBalance by viewModel.allowNegativeBalance.collectAsStateWithLifecycle()
    val defaultWeeklyIncome by viewModel.defaultWeeklyIncome.collectAsStateWithLifecycle()
    val dailyReminderEnabled by viewModel.dailyReminderEnabled.collectAsStateWithLifecycle()
    val dailyReminderHour by viewModel.dailyReminderHour.collectAsStateWithLifecycle()
    val dailyReminderMinute by viewModel.dailyReminderMinute.collectAsStateWithLifecycle()
    val lowBalanceAlertEnabled by viewModel.lowBalanceAlertEnabled.collectAsStateWithLifecycle()
    val lowBalanceThreshold by viewModel.lowBalanceThreshold.collectAsStateWithLifecycle()
    val budgetAlertEnabled by viewModel.budgetAlertEnabled.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val initialDailyBalance by viewModel.initialDailyBalance.collectAsStateWithLifecycle()
    val initialSavingsBalance by viewModel.initialSavingsBalance.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Dialog States
    var showTransactionDialog by remember { mutableStateOf(false) }
    var transactionDialogType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showQuickWeeklyIncomeDialog by remember { mutableStateOf(false) }
    var showIncomeDistributionDialog by remember { mutableStateOf(false) }
    // Pemasukan (Ibu/Nenek/Keluarga) yang sedang diedit lewat dialog pembagian
    var editingIncomeTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    var showGoalFormDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    var inspectingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var inspectingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var fundingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var purchasingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    var deletingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    // Show Snackbar when userMessage triggers
    LaunchedEffect(userMessage) {
        userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    if (!isSetupCompleted) {
        InitialSetupScreen(
            onCompleteSetup = { daily, savings, goalName, goalAmount, onSuccess, onError ->
                viewModel.completeSetup(
                    initialDaily = daily,
                    initialSavings = savings,
                    firstGoalName = goalName,
                    firstGoalAmount = goalAmount,
                    onSuccess = onSuccess,
                    onError = onError
                )
            },
            onLoadSampleData = {
                viewModel.generateSampleData()
            }
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("main_screen_scaffold"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.testTag("bottom_nav_bar")
            ) {
                NavigationBarItem(
                    selected = currentTab == ScreenTab.DASHBOARD,
                    onClick = { viewModel.setScreenTab(ScreenTab.DASHBOARD) },
                    icon = {
                        Icon(
                            if (currentTab == ScreenTab.DASHBOARD) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = "Beranda"
                        )
                    },
                    label = { Text("Beranda") },
                    modifier = Modifier.testTag("nav_item_dashboard")
                )

                NavigationBarItem(
                    selected = currentTab == ScreenTab.TRANSACTIONS,
                    onClick = { viewModel.setScreenTab(ScreenTab.TRANSACTIONS) },
                    icon = {
                        Icon(
                            if (currentTab == ScreenTab.TRANSACTIONS) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong,
                            contentDescription = "Transaksi"
                        )
                    },
                    label = { Text("Transaksi") },
                    modifier = Modifier.testTag("nav_item_transactions")
                )

                NavigationBarItem(
                    selected = currentTab == ScreenTab.GOALS,
                    onClick = { viewModel.setScreenTab(ScreenTab.GOALS) },
                    icon = {
                        Icon(
                            if (currentTab == ScreenTab.GOALS) Icons.Filled.Savings else Icons.Outlined.Savings,
                            contentDescription = "Target"
                        )
                    },
                    label = { Text("Target") },
                    modifier = Modifier.testTag("nav_item_goals")
                )

                NavigationBarItem(
                    selected = currentTab == ScreenTab.STATISTICS,
                    onClick = { viewModel.setScreenTab(ScreenTab.STATISTICS) },
                    icon = {
                        Icon(
                            if (currentTab == ScreenTab.STATISTICS) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                            contentDescription = "Statistik"
                        )
                    },
                    label = { Text("Statistik") },
                    modifier = Modifier.testTag("nav_item_statistics")
                )

                NavigationBarItem(
                    selected = currentTab == ScreenTab.SETTINGS,
                    onClick = { viewModel.setScreenTab(ScreenTab.SETTINGS) },
                    icon = {
                        Icon(
                            if (currentTab == ScreenTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                            contentDescription = "Pengaturan"
                        )
                    },
                    label = { Text("Pengaturan") },
                    modifier = Modifier.testTag("nav_item_settings")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                ScreenTab.DASHBOARD -> DashboardScreen(
                    balanceState = balanceState,
                    todaySummary = todaySummary,
                    currentWeekSummary = currentWeekSummary,
                    monthlySummary = monthlySummary,
                    selectedMonth = selectedMonth,
                    monthlyBudget = currentMonthBudget,
                    activeGoals = activeGoals,
                    recentTransactions = allTransactions,
                    onWeeklyIncomeClick = { showIncomeDistributionDialog = true },
                    onOpenTransactionForm = { type ->
                        editingTransaction = null
                        transactionDialogType = type
                        showTransactionDialog = true
                    },
                    onTransactionClick = { tx ->
                        inspectingTransaction = tx
                    },
                    onGoalClick = { goal ->
                        inspectingGoal = goal
                    },
                    onAddFundsToGoal = { goal ->
                        fundingGoal = goal
                    },
                    onPurchaseGoal = { goal ->
                        purchasingGoal = goal
                    },
                    onNavigateToTransactions = { viewModel.setScreenTab(ScreenTab.TRANSACTIONS) },
                    onNavigateToGoals = { viewModel.setScreenTab(ScreenTab.GOALS) },
                    onPreviousMonth = { viewModel.previousMonth() },
                    onNextMonth = { viewModel.nextMonth() },
                    onSetBudgetClick = { viewModel.setScreenTab(ScreenTab.SETTINGS) }
                )

                ScreenTab.TRANSACTIONS -> TransactionsScreen(
                    transactions = allTransactions,
                    categories = allCategories,
                    savingsGoals = allGoals,
                    onAddTransactionClick = {
                        editingTransaction = null
                        transactionDialogType = TransactionType.EXPENSE
                        showTransactionDialog = true
                    },
                    onTransactionClick = { tx ->
                        inspectingTransaction = tx
                    },
                    onDeleteTransactionClick = { tx ->
                        deletingTransaction = tx
                    }
                )

                ScreenTab.GOALS -> SavingsGoalsScreen(
                    activeGoals = activeGoals,
                    allGoals = allGoals,
                    savingsBalance = balanceState.savingsBalance,
                    totalAllocated = balanceState.totalAllocatedToGoals,
                    unallocatedSavings = balanceState.unallocatedSavings,
                    onAddGoalClick = {
                        editingGoal = null
                        showGoalFormDialog = true
                    },
                    onGoalClick = { goal ->
                        inspectingGoal = goal
                    },
                    onAddFundsToGoal = { goal ->
                        fundingGoal = goal
                    },
                    onPurchaseGoal = { goal ->
                        purchasingGoal = goal
                    }
                )

                ScreenTab.STATISTICS -> StatisticsScreen(
                    selectedMonth = selectedMonth,
                    monthlySummary = monthlySummary,
                    categoryBreakdown = categoryBreakdown,
                    dailySpendingList = dailySpendingList,
                    onPreviousMonth = { viewModel.previousMonth() },
                    onNextMonth = { viewModel.nextMonth() }
                )

                ScreenTab.SETTINGS -> SettingsScreen(
                    currentMonth = selectedMonth,
                    monthlyBudget = currentMonthBudget,
                    allowNegativeBalance = allowNegativeBalance,
                    themeMode = themeMode,
                    defaultWeeklyIncome = defaultWeeklyIncome,
                    initialDailyBalance = initialDailyBalance,
                    initialSavingsBalance = initialSavingsBalance,
                    dailyReminderEnabled = dailyReminderEnabled,
                    dailyReminderHour = dailyReminderHour,
                    dailyReminderMinute = dailyReminderMinute,
                    lowBalanceAlertEnabled = lowBalanceAlertEnabled,
                    lowBalanceThreshold = lowBalanceThreshold,
                    budgetAlertEnabled = budgetAlertEnabled,
                    expenseCategories = expenseCategories,
                    incomeCategories = incomeCategories,
                    onSetMonthlyBudget = { amount ->
                        viewModel.setMonthlyBudget(selectedMonth, amount)
                    },
                    onSetAllowNegativeBalance = { allow ->
                        viewModel.setAllowNegativeBalance(allow)
                    },
                    onSetThemeMode = { mode ->
                        viewModel.setThemeMode(mode)
                    },
                    onSetDefaultWeeklyIncome = { defaultAmount ->
                        viewModel.setDefaultWeeklyIncome(defaultAmount)
                    },
                    onUpdateInitialBalances = { newDaily, newSavings ->
                        viewModel.updateInitialBalances(newDaily, newSavings)
                    },
                    onUpdateDailyReminder = { enabled, h, m ->
                        viewModel.updateDailyReminder(enabled, h, m)
                    },
                    onUpdateLowBalanceAlert = { enabled, threshold ->
                        viewModel.updateLowBalanceAlert(enabled, threshold)
                    },
                    onUpdateBudgetAlert = { enabled ->
                        viewModel.updateBudgetAlert(enabled)
                    },
                    onSendTestNotification = {
                        viewModel.sendTestNotification()
                    },
                    onAddCategory = { name, icon, isExpense ->
                        viewModel.addCustomCategory(
                            name = name,
                            icon = icon,
                            isExpense = isExpense,
                            onSuccess = {},
                            onError = { err -> viewModel.showMessage(err) }
                        )
                    },
                    onUpdateCategory = { cat, newName, newIcon ->
                        viewModel.updateCategory(
                            category = cat,
                            newName = newName,
                            newIcon = newIcon,
                            onSuccess = {},
                            onError = { err -> viewModel.showMessage(err) }
                        )
                    },
                    onDeleteCategory = { cat, reassignTo, reassignIcon ->
                        viewModel.deleteCategory(
                            category = cat,
                            reassignToName = reassignTo,
                            reassignToIcon = reassignIcon,
                            onSuccess = {}
                        )
                    },
                    onExportData = { viewModel.generateExportJson() },
                    onImportData = { json, replace ->
                        viewModel.restoreBackup(
                            jsonString = json,
                            replace = replace,
                            onSuccess = {},
                            onError = { err -> viewModel.showMessage(err) }
                        )
                    },
                    onResetAllData = { viewModel.resetAllData() },
                    onLoadSampleData = { viewModel.generateSampleData() }
                )
            }
        }
    }

    // Quick Weekly Income Dialog
    if (showQuickWeeklyIncomeDialog) {
        QuickWeeklyIncomeDialog(
            defaultAmount = defaultWeeklyIncome,
            onDismiss = { showQuickWeeklyIncomeDialog = false },
            onConfirm = { amount, date, description ->
                viewModel.addWeeklyIncome(
                    amount = amount,
                    date = date,
                    description = description,
                    onSuccess = {
                        showQuickWeeklyIncomeDialog = false
                    }
                )
            }
        )
    }

    // Floating Transaction Form Dialog
    if (showTransactionDialog) {
        TransactionFormDialog(
            initialType = transactionDialogType,
            editingTransaction = editingTransaction,
            categories = allCategories,
            savingsGoals = activeGoals,
            dailyBalance = balanceState.dailyBalance,
            savingsBalance = balanceState.savingsBalance,
            allowNegativeBalance = allowNegativeBalance,
            onDismiss = {
                showTransactionDialog = false
                editingTransaction = null
            },
            onSave = { type, amount, catName, catIcon, desc, date, time, goalId, goalName ->
                viewModel.saveTransaction(
                    type = type,
                    amount = amount,
                    categoryName = catName,
                    categoryIcon = catIcon,
                    description = desc,
                    date = date,
                    time = time,
                    savingsGoalId = goalId,
                    savingsGoalName = goalName,
                    editingTx = editingTransaction,
                    onSuccess = {
                        showTransactionDialog = false
                        editingTransaction = null
                    },
                    onError = { err ->
                        viewModel.showMessage(err)
                    }
                )
            }
        )
    }

    // Floating Goal Form Dialog
    if (showGoalFormDialog) {
        GoalFormDialog(
            editingGoal = editingGoal,
            onDismiss = {
                showGoalFormDialog = false
                editingGoal = null
            },
            onSave = { name, icon, targetAmount, targetDate, description ->
                viewModel.saveGoal(
                    name = name,
                    icon = icon,
                    targetAmount = targetAmount,
                    targetDate = targetDate,
                    description = description,
                    editingGoal = editingGoal,
                    onSuccess = {
                        showGoalFormDialog = false
                        editingGoal = null
                    },
                    onError = { err ->
                        viewModel.showMessage(err)
                    }
                )
            }
        )
    }

    // Floating Goal Inspection Detail Dialog
    inspectingGoal?.let { inspected ->
        // Selalu tampilkan versi terbaru target (progres berubah setelah alokasi dibatalkan)
        val currentInspectedGoal = allGoals.find { it.id == inspected.id } ?: inspected
        val goalAllocations by remember(inspected.id) {
            viewModel.allocationsForGoal(inspected.id)
        }.collectAsStateWithLifecycle(initialValue = emptyList())
        GoalDetailDialog(
            goal = currentInspectedGoal,
            allocations = goalAllocations,
            onCancelAllocation = { allocation -> viewModel.deleteGoalAllocation(allocation) },
            onDismiss = { inspectingGoal = null },
            onEditGoal = {
                editingGoal = currentInspectedGoal
                showGoalFormDialog = true
            },
            onToggleArchive = {
                viewModel.toggleArchiveGoal(currentInspectedGoal)
            },
            onDeleteGoal = {
                viewModel.deleteGoal(currentInspectedGoal)
            },
            onAddFunds = {
                fundingGoal = currentInspectedGoal
            },
            onPurchaseItem = {
                purchasingGoal = currentInspectedGoal
            }
        )
    }

    // Income Distribution Dialog (Bagi Pemasukan)
    if (showIncomeDistributionDialog) {
        IncomeDistributionDialog(
            currentDailyBalance = balanceState.dailyBalance,
            currentSavingsBalance = balanceState.savingsBalance,
            editingTransaction = editingIncomeTransaction,
            onDismiss = {
                showIncomeDistributionDialog = false
                editingIncomeTransaction = null
            },
            onConfirm = { totalAmount, dailyAmount, savingsAmount, source, providerName, desc, date, time ->
                viewModel.recordIncomeWithDistribution(
                    totalAmount = totalAmount,
                    dailyAmount = dailyAmount,
                    savingsAmount = savingsAmount,
                    source = source,
                    providerName = providerName,
                    description = desc,
                    date = date,
                    time = time,
                    editingTx = editingIncomeTransaction,
                    onSuccess = {
                        showIncomeDistributionDialog = false
                        editingIncomeTransaction = null
                    },
                    onError = { err ->
                        viewModel.showMessage(err)
                    }
                )
            }
        )
    }

    // Goal Funding Dialog (Tambah Dana ke Target)
    fundingGoal?.let { currentGoal ->
        GoalFundingDialog(
            goal = currentGoal,
            currentDailyBalance = balanceState.dailyBalance,
            currentSavingsBalance = balanceState.savingsBalance,
            onDismiss = { fundingGoal = null },
            onConfirmAddProgress = { amount, sourceTag, performRealTransfer ->
                viewModel.addGoalProgress(
                    goal = currentGoal,
                    amount = amount,
                    sourceTag = sourceTag,
                    performRealTransfer = performRealTransfer,
                    onSuccess = {
                        fundingGoal = null
                    },
                    onError = { err ->
                        viewModel.showMessage(err)
                    }
                )
            }
        )
    }

    // Purchase Funding Dialog (Beli Barang Target)
    purchasingGoal?.let { currentGoal ->
        PurchaseFundingDialog(
            goal = currentGoal,
            currentDailyBalance = balanceState.dailyBalance,
            currentSavingsBalance = balanceState.savingsBalance,
            allowNegativeBalance = allowNegativeBalance,
            onDismiss = { purchasingGoal = null },
            onConfirmPurchase = { actualPrice, dailyFunding, savingsFunding, notes ->
                viewModel.purchaseGoalItem(
                    goal = currentGoal,
                    actualPrice = actualPrice,
                    dailyFunding = dailyFunding,
                    savingsFunding = savingsFunding,
                    notes = notes,
                    onSuccess = {
                        purchasingGoal = null
                    },
                    onError = { err ->
                        viewModel.showMessage(err)
                    }
                )
            }
        )
    }

    // Transaction Detail Inspection Dialog
    inspectingTransaction?.let { currentTx ->
        TransactionDetailDialog(
            transaction = currentTx,
            onDismiss = { inspectingTransaction = null },
            onEdit = {
                inspectingTransaction = null
                when {
                    // Pembelian target tidak bisa diedit (hapus lalu catat ulang)
                    currentTx.type == TransactionType.PURCHASE ->
                        viewModel.showMessage("Pembelian target tidak bisa diedit. Hapus lalu catat ulang pembelian.")
                    // Pemasukan dari Ibu/Nenek/Keluarga dibuka di dialog pembagian yang sudah terisi
                    currentTx.type == TransactionType.INCOME && currentTx.incomeSource != null -> {
                        editingIncomeTransaction = currentTx
                        showIncomeDistributionDialog = true
                    }
                    else -> {
                        editingTransaction = currentTx
                        transactionDialogType = currentTx.type
                        showTransactionDialog = true
                    }
                }
            },
            onDelete = {
                inspectingTransaction = null
                viewModel.deleteTransaction(currentTx)
            }
        )
    }

    // Delete Transaction Confirm Dialog
    deletingTransaction?.let { tx ->
        AlertDialog(
            onDismissRequest = { deletingTransaction = null },
            title = { Text("Hapus Transaksi?") },
            text = {
                Text("Apakah kamu yakin ingin menghapus transaksi '${tx.description.ifBlank { tx.type.labelIndo }}' sebesar ${Formatters.formatRupiah(tx.amount)}? Saldo akan disesuaikan kembali.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTransaction(tx)
                        deletingTransaction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTransaction = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

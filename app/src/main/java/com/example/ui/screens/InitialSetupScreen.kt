package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CurrencyInputField
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MintContainer
import com.example.ui.theme.SaveBlue
import com.example.util.Formatters

@Composable
fun InitialSetupScreen(
    onCompleteSetup: (
        dailyBalance: Long,
        savingsBalance: Long,
        goalName: String?,
        goalAmount: Long,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dailyBalanceInput by remember { mutableStateOf("") }
    var savingsBalanceInput by remember { mutableStateOf("") }
    var createGoalChecked by remember { mutableStateOf(false) }
    var goalNameInput by remember { mutableStateOf("") }
    var goalAmountInput by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scrollState = rememberScrollState()

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("initial_setup_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // App Brand Logo & Title
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(MintContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "💰", fontSize = 38.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Selamat Datang di Tabunganku",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Catat pengeluaran harian dan tabung uang untuk impianmu. Tanpa akun, 100% tersimpan permanen di perangkatmu.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            // Error Banner
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = "Error",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Initial Balance Questions Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "1. Saldo Awal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldGreen
                    )

                    // Question 1: Daily Balance
                    Column {
                        Text(
                            text = "Berapa saldo sehari-hari kamu saat ini?",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Uang yang siap kamu gunakan untuk kebutuhan harian",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CurrencyInputField(
                            value = dailyBalanceInput,
                            onValueChange = {
                                dailyBalanceInput = it
                                errorMessage = null
                            },
                            label = "Saldo Sehari-hari",
                            placeholder = "Contoh: 1.000.000",
                            testTag = "initial_daily_balance_input"
                        )
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Question 2: Savings Balance
                    Column {
                        Text(
                            text = "Berapa saldo tabungan kamu saat ini?",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Uang yang sedang kamu simpan / tabung",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CurrencyInputField(
                            value = savingsBalanceInput,
                            onValueChange = {
                                savingsBalanceInput = it
                                errorMessage = null
                            },
                            label = "Saldo Tabungan",
                            placeholder = "Contoh: 500.000",
                            testTag = "initial_savings_balance_input"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Optional First Savings Goal Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "2. Target Tabungan (Opsional)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SaveBlue
                            )
                            Text(
                                text = "Buat target barang/tujuan yang ingin dibeli",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = createGoalChecked,
                            onCheckedChange = { createGoalChecked = it },
                            modifier = Modifier.testTag("toggle_create_goal")
                        )
                    }

                    if (createGoalChecked) {
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = goalNameInput,
                            onValueChange = {
                                goalNameInput = it
                                errorMessage = null
                            },
                            label = { Text("Nama Target") },
                            placeholder = { Text("Contoh: Beli SSD 2TB, Laptop Baru") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("initial_goal_name_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        CurrencyInputField(
                            value = goalAmountInput,
                            onValueChange = {
                                goalAmountInput = it
                                errorMessage = null
                            },
                            label = "Nominal Target",
                            placeholder = "Contoh: 1.500.000",
                            testTag = "initial_goal_amount_input"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Primary Start Button
            Button(
                onClick = {
                    val daily = Formatters.parseAmount(dailyBalanceInput)
                    val savings = Formatters.parseAmount(savingsBalanceInput)
                    if (daily < 0 || savings < 0) {
                        errorMessage = "Saldo awal tidak boleh bernilai negatif."
                        return@Button
                    }
                    if (createGoalChecked && goalNameInput.isNotBlank() && Formatters.parseAmount(goalAmountInput) <= 0) {
                        errorMessage = "Nominal target tabungan harus lebih dari 0."
                        return@Button
                    }

                    val gName = if (createGoalChecked) goalNameInput.ifBlank { null } else null
                    val gAmount = if (createGoalChecked) Formatters.parseAmount(goalAmountInput) else 0L

                    isLoading = true
                    errorMessage = null
                    onCompleteSetup(
                        daily,
                        savings,
                        gName,
                        gAmount,
                        { isLoading = false },
                        { err ->
                            isLoading = false
                            errorMessage = err
                        }
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("btn_complete_setup"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Mulai Menggunakan Aplikasi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Load Sample Data Demo Button
            OutlinedButton(
                onClick = onLoadSampleData,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_load_sample_data"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "✨ Isi Data Contoh (Demo)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

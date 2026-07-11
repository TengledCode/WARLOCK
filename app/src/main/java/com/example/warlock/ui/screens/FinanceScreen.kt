package com.example.warlock.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.warlock.theme.BubbleHeader
import com.example.warlock.theme.GlassCard
import com.example.warlock.theme.WarlockBackground
import com.example.warlock.ui.viewmodels.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    var showAddTxDialog by remember { mutableStateOf(false) }
    var showAddBudgetDialog by remember { mutableStateOf(false) }

    var txAmount by remember { mutableStateOf("") }
    var txType by remember { mutableStateOf("EXPENSE") }
    var txCategory by remember { mutableStateOf("Food") }
    var txDescription by remember { mutableStateOf("") }

    var budgetCategory by remember { mutableStateOf("Food") }
    var budgetLimit by remember { mutableStateOf("") }

    WarlockBackground {
        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BubbleHeader(text = "Finances")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showAddBudgetDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Budget", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Budget", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = { showAddTxDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Transaction", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Net balance summary card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = "Net Balance",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "$${String.format("%.2f", state.balance)}",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (state.balance >= 0.0) Color(0xFF4CAF50) else Color(0xFFF44336)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Monthly Income", style = MaterialTheme.typography.labelSmall)
                            Text("$${String.format("%.2f", state.totalIncome)}", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Monthly Expense", style = MaterialTheme.typography.labelSmall)
                            Text("$${String.format("%.2f", state.totalExpense)}", color = Color(0xFFF44336), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Error display
            state.errorMessage?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = err, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("Dismiss", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            // Spending Distribution Bar Chart (Custom Canvas Drawing)
            if (state.categoryBudgets.isNotEmpty()) {
                Text(
                    text = "Budgets Overview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val budgets = state.categoryBudgets
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barCount = budgets.size
                        val spacing = 20.dp.toPx()
                        val canvasWidth = size.width
                        val canvasHeight = size.height
                        val barWidth = ((canvasWidth - (spacing * (barCount + 1))) / barCount).coerceAtLeast(10f)

                        budgets.forEachIndexed { index, b ->
                            val xOffset = spacing + index * (barWidth + spacing)
                            val budgetLimit = b.limitAmount.coerceAtLeast(1.0)
                            val fraction = (b.spentAmount / budgetLimit).coerceIn(0.0, 1.0).toFloat()
                            val barHeight = canvasHeight * fraction

                            // Draw full limit background bar (gray)
                            drawRect(
                                color = Color.Gray.copy(alpha = 0.2f),
                                topLeft = Offset(xOffset, 0f),
                                size = Size(barWidth, canvasHeight)
                            )
                            // Draw active spent bar (primary or tertiary red if exceeded limit)
                            val barColor = if (b.spentAmount > b.limitAmount) Color(0xFFF44336) else Color(0xFF00E5FF)
                            drawRect(
                                color = barColor,
                                topLeft = Offset(xOffset, canvasHeight - barHeight),
                                size = Size(barWidth, barHeight)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Transaction log list
            Text(
                text = "Recent Transactions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(state.transactions) { tx ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        cornerRadius = 12.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.category,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (tx.description.isNotBlank()) {
                                    Text(
                                        text = tx.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                                val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(tx.date))
                                Text(
                                    text = dateStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val amountColor = if (tx.type == "INCOME") Color(0xFF4CAF50) else Color(0xFFF44336)
                                val sign = if (tx.type == "INCOME") "+" else "-"
                                Text(
                                    text = "$sign$${String.format("%.2f", tx.amount)}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = amountColor
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(onClick = { viewModel.deleteTransaction(tx) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }
    }

    // Add Transaction Dialog
    if (showAddTxDialog) {
        AlertDialog(
            onDismissRequest = { showAddTxDialog = false },
            title = { Text("Log Transaction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = txAmount,
                        onValueChange = { txAmount = it },
                        label = { Text("Amount ($)") }
                    )
                    Text(text = "Transaction Type", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = txType == "EXPENSE",
                            onClick = { txType = "EXPENSE" },
                            label = { Text("Expense") }
                        )
                        FilterChip(
                            selected = txType == "INCOME",
                            onClick = { txType = "INCOME" },
                            label = { Text("Income") }
                        )
                    }
                    TextField(
                        value = txCategory,
                        onValueChange = { txCategory = it },
                        label = { Text("Category") }
                    )
                    TextField(
                        value = txDescription,
                        onValueChange = { txDescription = it },
                        label = { Text("Description") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amt = txAmount.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0 && txCategory.isNotBlank()) {
                            viewModel.addTransaction(amt, txType, txCategory, txDescription, System.currentTimeMillis())
                            txAmount = ""
                            txDescription = ""
                            showAddTxDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTxDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Budget Dialog
    if (showAddBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showAddBudgetDialog = false },
            title = { Text("Set Monthly Budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = budgetCategory,
                        onValueChange = { budgetCategory = it },
                        label = { Text("Category") }
                    )
                    TextField(
                        value = budgetLimit,
                        onValueChange = { budgetLimit = it },
                        label = { Text("Budget Limit ($)") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val limit = budgetLimit.toDoubleOrNull() ?: 0.0
                        if (limit > 0.0 && budgetCategory.isNotBlank()) {
                            viewModel.addBudget(budgetCategory, limit)
                            budgetLimit = ""
                            showAddBudgetDialog = false
                        }
                    }
                ) {
                    Text("Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBudgetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

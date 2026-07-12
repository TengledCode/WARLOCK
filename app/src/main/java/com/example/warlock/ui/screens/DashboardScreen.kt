package com.example.warlock.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.warlock.Dashboard
import com.example.warlock.Finance
import com.example.warlock.Fitness
import com.example.warlock.Shopping
import com.example.warlock.Todo
import com.example.warlock.theme.GlassCard
import com.example.warlock.theme.WarlockBackground
import com.example.warlock.ui.viewmodels.DashboardViewModel
import androidx.navigation3.runtime.NavKey

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToTab: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    WarlockBackground {
        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            
            // Header
            Text(
                text = "WARLOCK",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Your life flow, organized.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 1. FITNESS SUMMARY CARD
            DashboardSectionCard(
                title = "Fitness Tracker",
                icon = Icons.Default.DirectionsRun,
                onClick = { onNavigateToTab(Fitness) }
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Steps: ${state.steps} / 10,000",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            LinearProgressIndicator(
                                progress = { (state.steps.toFloat() / 10000f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .width(200.dp)
                                    .padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                            )
                        }
                        Button(
                            onClick = { viewModel.addSteps(1000) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("+1k", color = MaterialTheme.colorScheme.background)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Water: ${String.format("%.1f", state.waterMl / 1000.0)}L / 3.0L",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            LinearProgressIndicator(
                                progress = { (state.waterMl.toFloat() / 3000f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .width(200.dp)
                                    .padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                            )
                        }
                        Button(
                            onClick = { viewModel.addWater(250.0) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Text("+250ml", color = MaterialTheme.colorScheme.background)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. FINANCES CARD
            DashboardSectionCard(
                title = "Monthly Finances",
                icon = Icons.Default.AccountBalanceWallet,
                onClick = { onNavigateToTab(Finance) }
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Income: $${String.format("%.2f", state.totalIncomeMonth)}", color = Color(0xFF4CAF50), fontWeight = FontWeight.SemiBold)
                        Text("Expenses: $${String.format("%.2f", state.totalExpenseMonth)}", color = Color(0xFFF44336), fontWeight = FontWeight.SemiBold)
                    }

                    if (state.monthlyBudgetLimit > 0) {
                        val budgetRatio = (state.totalExpenseMonth / state.monthlyBudgetLimit).toFloat()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Budget Used: ${String.format("%.0f%%", budgetRatio * 100)} ($${String.format("%.2f", state.totalExpenseMonth)} / $${String.format("%.2f", state.monthlyBudgetLimit)})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (budgetRatio > 1.0f) Color(0xFFF44336) else MaterialTheme.colorScheme.onSurface
                        )
                        LinearProgressIndicator(
                            progress = { budgetRatio.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            color = if (budgetRatio > 1.0f) Color(0xFFF44336) else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. TO-DO & SHOPPING QUICK OVERVIEW CARD
            DashboardSectionCard(
                title = "Lists & Tasks Overview",
                icon = Icons.Default.List,
                onClick = {}
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        IconButton(onClick = { onNavigateToTab(Todo) }) {
                            Icon(Icons.Default.TaskAlt, contentDescription = "Tasks", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        }
                        Text(text = "${state.incompleteTasksCount} Todo Lists", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        IconButton(onClick = { onNavigateToTab(Shopping) }) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = "Shopping", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
                        }
                        Text(text = "${state.shoppingItemsCount} Shop Lists", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp)) // Avoid content overlap with bottom nav bar
        }
    }
}

@Composable
fun DashboardSectionCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
    )
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                IconButton(onClick = onClick) {
                    Icon(Icons.Default.ArrowForwardIos, contentDescription = "Go", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                }
            }
            content()
        }
    }
}

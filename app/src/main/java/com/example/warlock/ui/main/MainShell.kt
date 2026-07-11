package com.example.warlock.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.example.warlock.*
import com.example.warlock.theme.GlassCard
import com.example.warlock.ui.screens.*
import com.example.warlock.ui.viewmodels.*
import kotlinx.coroutines.launch

@Composable
fun MainShell(
    app: WarlockApplication,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(Dashboard, Shopping, Todo, Finance, Fitness)
    val pagerState = rememberPagerState(initialPage = 0) { tabs.size }
    val coroutineScope = rememberCoroutineScope()
    val currentTab = tabs[pagerState.currentPage]

    // Instantiate ViewModels
    val dashboardViewModel: DashboardViewModel = viewModel {
        DashboardViewModel(app.shoppingRepository, app.todoRepository, app.financeRepository, app.fitnessRepository)
    }
    val shoppingViewModel: ShoppingViewModel = viewModel {
        ShoppingViewModel(app.shoppingRepository)
    }
    val todoViewModel: TodoViewModel = viewModel {
        TodoViewModel(app.todoRepository)
    }
    val financeViewModel: FinanceViewModel = viewModel {
        FinanceViewModel(app.financeRepository)
    }
    val fitnessViewModel: FitnessViewModel = viewModel {
        FitnessViewModel(app.fitnessRepository)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            CustomBottomBar(
                currentTab = currentTab,
                onTabSelected = { selectedTab ->
                    val index = tabs.indexOf(selectedTab)
                    if (index >= 0) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (tabs[page]) {
                    Dashboard -> DashboardScreen(
                        viewModel = dashboardViewModel,
                        onNavigateToTab = { selectedTab ->
                            val index = tabs.indexOf(selectedTab)
                            if (index >= 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                        }
                    )
                    Shopping -> ShoppingScreen(shoppingViewModel)
                    Todo -> TodoScreen(todoViewModel)
                    Finance -> FinanceScreen(financeViewModel)
                    Fitness -> FitnessScreen(fitnessViewModel)
                }
            }
        }
    }
}

@Composable
fun CustomBottomBar(
    currentTab: NavKey,
    onTabSelected: (NavKey) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            cornerRadius = 24.dp,
            borderWidth = 1.dp
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    icon = Icons.Default.Dashboard,
                    label = "Home",
                    isSelected = currentTab == Dashboard,
                    onClick = { onTabSelected(Dashboard) }
                )
                BottomNavItem(
                    icon = Icons.Default.ShoppingBag,
                    label = "Shopping",
                    isSelected = currentTab == Shopping,
                    onClick = { onTabSelected(Shopping) }
                )
                BottomNavItem(
                    icon = Icons.Default.TaskAlt,
                    label = "To-do",
                    isSelected = currentTab == Todo,
                    onClick = { onTabSelected(Todo) }
                )
                BottomNavItem(
                    icon = Icons.Default.AccountBalanceWallet,
                    label = "Finances",
                    isSelected = currentTab == Finance,
                    onClick = { onTabSelected(Finance) }
                )
                BottomNavItem(
                    icon = Icons.Default.DirectionsRun,
                    label = "Fitness",
                    isSelected = currentTab == Fitness,
                    onClick = { onTabSelected(Fitness) }
                )
            }
        }
    }
}

@Composable
fun RowScope.BottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)

    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) activeColor else inactiveColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) activeColor else inactiveColor,
            fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal
        )
    }
}

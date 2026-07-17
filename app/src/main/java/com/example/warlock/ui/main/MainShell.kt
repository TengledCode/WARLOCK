package com.example.warlock.ui.main

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.example.warlock.*
import com.example.warlock.theme.GlassCard
import com.example.warlock.ui.screens.*
import com.example.warlock.ui.viewmodels.*
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private suspend fun animatePagerScrollToPageSequence(
    pagerState: androidx.compose.foundation.pager.PagerState,
    targetPage: Int
) {
    val startPage = pagerState.currentPage
    if (startPage == targetPage) return
    val diff = targetPage - startPage
    val stepsCount = diff.absoluteValue

    // Calculate total duration: 500ms baseline, incremented by 50ms per extra page
    val totalDuration = 500 + (stepsCount - 1) * 50

    val pageSize = pagerState.layoutInfo.pageSize
    if (pageSize > 0) {
        val distance = diff * pageSize
        pagerState.animateScrollBy(
            value = distance.toFloat(),
            animationSpec = tween(durationMillis = totalDuration, easing = FastOutSlowInEasing)
        )
        // Ensure precise slot alignment snapping at the end
        pagerState.scrollToPage(targetPage)
    } else {
        pagerState.animateScrollToPage(
            page = targetPage,
            animationSpec = tween(durationMillis = totalDuration, easing = FastOutSlowInEasing)
        )
    }
}

@Composable
fun MainShell(
    app: WarlockApplication,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(Dashboard, Shopping, Todo, Finance, Fitness)
    val pagerState = rememberPagerState(initialPage = 0) { tabs.size }
    val coroutineScope = rememberCoroutineScope()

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
            val scrollPos = pagerState.currentPage + pagerState.currentPageOffsetFraction
            CustomBottomBar(
                scrollPos = scrollPos,
                onTabSelected = { selectedTab ->
                    val index = tabs.indexOf(selectedTab)
                    if (index >= 0) {
                        coroutineScope.launch {
                            animatePagerScrollToPageSequence(
                                pagerState = pagerState,
                                targetPage = index
                            )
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
            var previousPage by remember { mutableStateOf(pagerState.currentPage) }
            LaunchedEffect(pagerState.currentPage) {
                val pageLeft = previousPage
                previousPage = pagerState.currentPage
                if (pageLeft != pagerState.currentPage && pageLeft in tabs.indices) {
                    when (tabs[pageLeft]) {
                        Shopping -> shoppingViewModel.collapseAll()
                        Todo -> todoViewModel.collapseAll()
                        else -> {}
                    }
                }
            }

            val flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                snapPositionalThreshold = 0.25f,
                snapAnimationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 700f
                )
            )

            HorizontalPager(
                state = pagerState,
                flingBehavior = flingBehavior,
                beyondViewportPageCount = 4,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (tabs[page]) {
                        Dashboard -> DashboardScreen(
                            viewModel = dashboardViewModel,
                            shoppingViewModel = shoppingViewModel,
                            todoViewModel = todoViewModel,
                            onNavigateToTab = { selectedTab ->
                                val index = tabs.indexOf(selectedTab)
                                if (index >= 0) {
                                    coroutineScope.launch {
                                        animatePagerScrollToPageSequence(
                                            pagerState = pagerState,
                                            targetPage = index
                                        )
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
}

@Composable
fun CustomBottomBar(
    scrollPos: Float,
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
                    index = 0,
                    scrollPos = scrollPos,
                    onClick = { onTabSelected(Dashboard) }
                )
                BottomNavItem(
                    icon = Icons.Default.ShoppingBag,
                    label = "Shopping",
                    index = 1,
                    scrollPos = scrollPos,
                    onClick = { onTabSelected(Shopping) }
                )
                BottomNavItem(
                    icon = Icons.Default.TaskAlt,
                    label = "To-do",
                    index = 2,
                    scrollPos = scrollPos,
                    onClick = { onTabSelected(Todo) }
                )
                BottomNavItem(
                    icon = Icons.Default.AccountBalanceWallet,
                    label = "Finances",
                    index = 3,
                    scrollPos = scrollPos,
                    onClick = { onTabSelected(Finance) }
                )
                BottomNavItem(
                    icon = Icons.Default.DirectionsRun,
                    label = "Fitness",
                    index = 4,
                    scrollPos = scrollPos,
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
    index: Int,
    scrollPos: Float,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)

    val dist = index - scrollPos
    val fraction = (1f - dist.absoluteValue).coerceIn(0f, 1f)

    // Blend text color based on active/inactive states
    val textColor = Color(
        red = inactiveColor.red + fraction * (activeColor.red - inactiveColor.red),
        green = inactiveColor.green + fraction * (activeColor.green - inactiveColor.green),
        blue = inactiveColor.blue + fraction * (activeColor.blue - inactiveColor.blue),
        alpha = inactiveColor.alpha + fraction * (activeColor.alpha - inactiveColor.alpha)
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(24.dp)) {
            // Background inactive icon
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = inactiveColor,
                modifier = Modifier.fillMaxSize()
            )
            // Foreground active icon filled from left-to-right / right-to-left
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = activeColor,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val clipLeft = if (dist in -1f..0f) size.width * -dist else 0f
                        val clipRight = if (dist in 0f..1f) size.width * (1f - dist) else if (dist in -1f..0f) size.width else 0f

                        if (clipRight > clipLeft) {
                            clipRect(
                                left = clipLeft,
                                top = 0f,
                                right = clipRight,
                                bottom = size.height
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    }
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = if (fraction >= 0.5f) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal
        )
    }
}

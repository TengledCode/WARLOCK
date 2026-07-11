package com.example.warlock.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import com.example.warlock.*
import com.example.warlock.theme.BubbleHeader
import com.example.warlock.theme.FitnessQuickAddButton
import com.example.warlock.theme.GlassCard
import com.example.warlock.theme.WarlockBackground
import com.example.warlock.theme.RollingText
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.warlock.ui.viewmodels.DashboardViewModel
import java.util.Random

data class Spark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var alpha: Float,
    val color: Color,
    val size: Float
)

@Composable
fun FireworksCelebration(onFinished: () -> Unit) {
    val sparks = remember { mutableStateListOf<Spark>() }

    LaunchedEffect(Unit) {
        val random = Random()
        val colors = listOf(
            Color(0xFF00E5FF), // Cyan
            Color(0xFF7C4DFF), // Purple
            Color(0xFFFF5252), // Red/Coral
            Color(0xFFFFEB3B), // Yellow
            Color(0xFF4CAF50)  // Green
        )

        // Generate rocket bursts at 3 locations
        // 1. Center
        val cx1 = 500f
        val cy1 = 600f
        for (i in 0..45) {
            val angle = random.nextDouble() * 2 * Math.PI
            val speed = 2f + random.nextFloat() * 12f
            sparks.add(
                Spark(
                    x = cx1, y = cy1,
                    vx = (Math.cos(angle) * speed).toFloat(),
                    vy = (Math.sin(angle) * speed).toFloat(),
                    alpha = 1.0f,
                    color = colors[random.nextInt(colors.size)],
                    size = 5f + random.nextFloat() * 6f
                )
            )
        }

        // 2. Left-top
        val cx2 = 250f
        val cy2 = 400f
        for (i in 0..30) {
            val angle = random.nextDouble() * 2 * Math.PI
            val speed = 2f + random.nextFloat() * 10f
            sparks.add(
                Spark(
                    x = cx2, y = cy2,
                    vx = (Math.cos(angle) * speed).toFloat(),
                    vy = (Math.sin(angle) * speed).toFloat(),
                    alpha = 1.0f,
                    color = colors[random.nextInt(colors.size)],
                    size = 4f + random.nextFloat() * 5f
                )
            )
        }

        // 3. Right-top
        val cx3 = 750f
        val cy3 = 450f
        for (i in 0..30) {
            val angle = random.nextDouble() * 2 * Math.PI
            val speed = 2f + random.nextFloat() * 10f
            sparks.add(
                Spark(
                    x = cx3, y = cy3,
                    vx = (Math.cos(angle) * speed).toFloat(),
                    vy = (Math.sin(angle) * speed).toFloat(),
                    alpha = 1.0f,
                    color = colors[random.nextInt(colors.size)],
                    size = 4f + random.nextFloat() * 5f
                )
            )
        }

        var active = true
        while (active) {
            withFrameMillis {
                active = false
                for (spark in sparks) {
                    spark.x += spark.vx
                    spark.y += spark.vy
                    spark.vy += 0.25f // gravity
                    spark.alpha -= 0.018f // decay
                    if (spark.alpha > 0f) {
                        active = true
                    }
                }
            }
        }
        onFinished()
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        sparks.forEach { spark ->
            if (spark.alpha > 0f) {
                drawCircle(
                    color = spark.color.copy(alpha = spark.alpha),
                    radius = spark.size,
                    center = Offset(spark.x, spark.y)
                )
            }
        }
    }
}

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToTab: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    // Celebrate once when goals are achieved
    var hasCelebratedSteps by remember { mutableStateOf(false) }
    var hasCelebratedWater by remember { mutableStateOf(false) }
    var showFireworks by remember { mutableStateOf(false) }

    val stepsGoalReached = state.steps >= 10000
    val waterGoalReached = state.waterMl >= 3000

    LaunchedEffect(stepsGoalReached) {
        if (stepsGoalReached && !hasCelebratedSteps) {
            hasCelebratedSteps = true
            showFireworks = true
        }
    }

    LaunchedEffect(waterGoalReached) {
        if (waterGoalReached && !hasCelebratedWater) {
            hasCelebratedWater = true
            showFireworks = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WarlockBackground {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WARLOCK",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-1.5).sp
                        ),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    // Abstract logo representation inline
                    Canvas(modifier = Modifier.size(44.dp)) {
                        val path = Path().apply {
                            moveTo(size.width * 0.2f, size.height * 0.3f)
                            lineTo(size.width * 0.38f, size.height * 0.76f)
                            lineTo(size.width * 0.54f, size.height * 0.5f)
                            lineTo(size.width * 0.7f, size.height * 0.76f)
                            lineTo(size.width * 0.86f, size.height * 0.3f)
                            lineTo(size.width * 0.74f, size.height * 0.3f)
                            lineTo(size.width * 0.62f, size.height * 0.6f)
                            lineTo(size.width * 0.54f, size.height * 0.42f)
                            lineTo(size.width * 0.46f, size.height * 0.6f)
                            lineTo(size.width * 0.34f, size.height * 0.3f)
                            close()
                        }
                        drawPath(
                            path = path,
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF))
                            )
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your life flow, organized.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    modifier = Modifier.padding(start = 6.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 1. FITNESS SUMMARY CARD
                DashboardSectionCard(
                    title = "Fitness Tracker",
                    icon = Icons.Default.DirectionsRun,
                    onClick = { onNavigateToTab(Fitness) }
                ) {
                    Column {
                        val animatedStepsProgress by animateFloatAsState(
                            targetValue = (state.steps.toFloat() / 10000f).coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                            label = "StepsProgress"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                RollingText(
                                    text = "Steps: ${state.steps} / 10,000",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .width(200.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedStepsProgress)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                            FitnessQuickAddButton(
                                text = "+1k",
                                onClick = { viewModel.addSteps(1000) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.background
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val animatedWaterProgress by animateFloatAsState(
                            targetValue = (state.waterMl.toFloat() / 3000f).coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                            label = "WaterProgress"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                RollingText(
                                    text = "Water: ${String.format("%.1f", state.waterMl / 1000.0)}L / 3.0L",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .width(200.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedWaterProgress)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(MaterialTheme.colorScheme.secondary)
                                    )
                                }
                            }
                            FitnessQuickAddButton(
                                text = "+250ml",
                                onClick = { viewModel.addWater(250.0) },
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.background
                            )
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

                        if (state.categoryBudgets.isNotEmpty()) {
                            state.categoryBudgets.forEach { budget ->
                                val ratio = if (budget.limitAmount > 0.0) (budget.spentAmount / budget.limitAmount).toFloat() else 0f
                                val animatedRatio by animateFloatAsState(
                                    targetValue = ratio.coerceIn(0f, 1f),
                                    animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                                    label = "CategoryBudgetProgress"
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                RollingText(
                                    text = "${budget.category} Budget Used: ${String.format("%.0f%%", ratio * 100)} ($${String.format("%.2f", budget.spentAmount)} / $${String.format("%.2f", budget.limitAmount)})",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = if (ratio > 1.0f) Color(0xFFF44336) else MaterialTheme.colorScheme.onSurface)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedRatio)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (ratio > 1.0f) Color(0xFFF44336) else MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No budgets configured for this month.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. TO-DO & SHOPPING QUICK OVERVIEW CARD
                DashboardSectionCard(
                    title = "Lists & Tasks Overview"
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
                            Text(text = "${state.incompleteTasksCount} To-do Lists", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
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

                Spacer(modifier = Modifier.height(100.dp))
            }
        }

        // Overlay fireworks when goal reached
        if (showFireworks) {
            FireworksCelebration(onFinished = { showFireworks = false })
        }
    }
}

@Composable
fun DashboardSectionCard(
    title: String,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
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
            if (icon != null || onClick != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon != null) {
                        Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    if (onClick != null) {
                        IconButton(onClick = onClick) {
                            Icon(Icons.Default.ArrowForwardIos, contentDescription = "Go", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            content()
        }
    }
}

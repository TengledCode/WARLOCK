package com.example.warlock.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import com.example.warlock.ui.viewmodels.DashboardViewModel
import com.example.warlock.ui.viewmodels.ShoppingViewModel
import com.example.warlock.ui.viewmodels.TodoViewModel
import java.util.Random

data class Rocket(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    val targetY: Float,
    var exploded: Boolean = false,
    val trail: MutableList<Offset> = mutableListOf()
)

data class Spark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var alpha: Float,
    val color: Color,
    val size: Float,
    val history: MutableList<Offset> = mutableListOf()
)

@Composable
fun FireworksCelebration(onFinished: () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val rockets = remember { mutableStateListOf<Rocket>() }
        val sparks = remember { mutableStateListOf<Spark>() }
        var flashAlpha by remember { mutableStateOf(0f) }
        var frameTick by remember { mutableStateOf(0L) }
        val haptic = LocalHapticFeedback.current

        LaunchedEffect(Unit) {
            val random = Random()
            val colors = listOf(
                Color(0xFF00E5FF), // Neon Cyan
                Color(0xFFBD00FF), // Neon Purple
                Color(0xFFFF2E93), // Hot Pink
                Color(0xFFFFEB3B), // Yellow
                Color(0xFF00FF66)  // Neon Green
            )

            // Define rocket launches: (delayMs, rx, ry)
            val launchSchedule = listOf(
                Triple(0L, widthPx * 0.5f, heightPx),
                Triple(350L, widthPx * 0.28f, heightPx),
                Triple(700L, widthPx * 0.72f, heightPx)
            )
            val launched = BooleanArray(launchSchedule.size) { false }

            var active = true
            var elapsed = 0L
            var lastTime = 0L

            while (active) {
                withFrameMillis { time ->
                    if (lastTime == 0L) lastTime = time
                    val dt = time - lastTime
                    lastTime = time
                    elapsed += dt

                    active = false

                    // Handle staggered rocket launches
                    launchSchedule.forEachIndexed { index, schedule ->
                        val launchDelay = schedule.first
                        if (!launched[index] && elapsed >= launchDelay) {
                            launched[index] = true
                            val rx = schedule.second
                            val ry = schedule.third
                            val isLeft = rx < widthPx * 0.4f
                            val isRight = rx > widthPx * 0.6f
                            val vx = if (isLeft) 1.5f else if (isRight) -1.5f else 0f
                            val vy = -22f - random.nextFloat() * 4f
                            val color = colors[random.nextInt(colors.size)]
                            val targetY = heightPx * (0.22f + random.nextFloat() * 0.18f)

                            val rocket = Rocket(rx, ry, vx, vy, color, targetY)
                            rockets.add(rocket)
                        }
                    }

                    // 1. Update Rockets
                    val rocketsToExplode = mutableListOf<Rocket>()
                    rockets.forEach { rocket ->
                        if (!rocket.exploded) {
                            active = true
                            rocket.trail.add(Offset(rocket.x, rocket.y))
                            if (rocket.trail.size > 10) {
                                rocket.trail.removeAt(0)
                            }
                            rocket.x += rocket.vx
                            rocket.y += rocket.vy
                            rocket.vy += 0.12f // gravity on rocket

                            if (rocket.y <= rocket.targetY || rocket.vy >= 0f) {
                                rocket.exploded = true
                                rocketsToExplode.add(rocket)
                            }
                        }
                    }

                    // Explode rockets
                    rocketsToExplode.forEach { rocket ->
                        flashAlpha = 0.5f // trigger illumination flash!
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                        // Spawn 65 explosion sparks
                        for (i in 0..65) {
                            val angle = random.nextDouble() * 2 * Math.PI
                            val speed = 2f + random.nextFloat() * 12f
                            sparks.add(
                                Spark(
                                    x = rocket.x,
                                    y = rocket.y,
                                    vx = (Math.cos(angle) * speed).toFloat(),
                                    vy = (Math.sin(angle) * speed).toFloat(),
                                    alpha = 1.0f,
                                    color = rocket.color,
                                    size = 4f + random.nextFloat() * 5f
                                )
                            )
                        }

                        // Spawn 15 secondary glowing crackle sparks
                        for (i in 0..15) {
                            val angle = random.nextDouble() * 2 * Math.PI
                            val speed = 1f + random.nextFloat() * 6f
                            sparks.add(
                                Spark(
                                    x = rocket.x,
                                    y = rocket.y,
                                    vx = (Math.cos(angle) * speed).toFloat(),
                                    vy = (Math.sin(angle) * speed).toFloat(),
                                    alpha = 1.0f,
                                    color = Color.White,
                                    size = 2f + random.nextFloat() * 2f
                                )
                            )
                        }
                    }

                    // 2. Update Sparks
                    sparks.forEach { spark ->
                        if (spark.alpha > 0f) {
                            active = true
                            spark.history.add(Offset(spark.x, spark.y))
                            if (spark.history.size > 8) {
                                spark.history.removeAt(0)
                            }
                            spark.x += spark.vx
                            spark.y += spark.vy

                            // Apply air resistance (drag)
                            spark.vx *= 0.955f
                            spark.vy *= 0.955f

                            // Apply gravity
                            spark.vy += 0.16f

                            // Decay transparency
                            spark.alpha -= 0.015f
                        }
                    }

                    // 3. Update Flash Illumination
                    if (flashAlpha > 0f) {
                        active = true
                        flashAlpha *= 0.84f
                        if (flashAlpha < 0.01f) {
                            flashAlpha = 0f
                        }
                    }

                    val hasUnlaunched = launchSchedule.any { it.first > elapsed }
                    if (hasUnlaunched || rockets.any { !it.exploded }) {
                        active = true
                    }

                    frameTick = time
                }
            }
            onFinished()
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val tick = frameTick // read to trigger recomposition

            // Draw full screen radial flash glow
            if (flashAlpha > 0f) {
                drawRect(
                    color = Color.White.copy(alpha = flashAlpha * 0.22f),
                    size = size
                )
            }

            // Draw Rocket Trails & Rocket Heads
            rockets.forEach { rocket ->
                if (!rocket.exploded) {
                    rocket.trail.forEachIndexed { idx, offset ->
                        val ratio = (idx + 1).toFloat() / (rocket.trail.size + 1).toFloat()
                        drawCircle(
                            color = rocket.color.copy(alpha = ratio * 0.4f),
                            radius = 3f * ratio,
                            center = offset
                        )
                    }
                    drawCircle(
                        color = Color.White,
                        radius = 4.5f,
                        center = Offset(rocket.x, rocket.y)
                    )
                }
            }

            // Draw Sparks & Spark Trails
            sparks.forEach { spark ->
                if (spark.alpha > 0f) {
                    spark.history.forEachIndexed { idx, offset ->
                        val ratio = (idx + 1).toFloat() / (spark.history.size + 1).toFloat()
                        drawCircle(
                            color = spark.color.copy(alpha = spark.alpha * ratio * 0.32f),
                            radius = spark.size * ratio * 0.7f,
                            center = offset
                        )
                    }
                    drawCircle(
                        color = spark.color.copy(alpha = spark.alpha),
                        radius = spark.size,
                        center = Offset(spark.x, spark.y)
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    shoppingViewModel: ShoppingViewModel,
    todoViewModel: TodoViewModel,
    onNavigateToTab: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    // Celebrate once when goals are achieved
    var hasCelebratedSteps by remember { mutableStateOf(false) }
    var hasCelebratedWater by remember { mutableStateOf(false) }
    var showFireworks by remember { mutableStateOf(false) }

    var prevSteps by remember { mutableStateOf<Int?>(null) }
    var prevWater by remember { mutableStateOf<Double?>(null) }

    // Reset celebration states if the date shifts
    LaunchedEffect(state.dateString) {
        if (state.dateString.isNotEmpty()) {
            hasCelebratedSteps = false
            hasCelebratedWater = false
            prevSteps = null
            prevWater = null
        }
    }

    LaunchedEffect(state.dateString, state.steps) {
        if (state.dateString.isNotEmpty()) {
            val prev = prevSteps
            prevSteps = state.steps
            if (prev != null && prev < 10000 && state.steps >= 10000 && !hasCelebratedSteps) {
                hasCelebratedSteps = true
                showFireworks = true
            }
        }
    }

    LaunchedEffect(state.dateString, state.waterMl) {
        if (state.dateString.isNotEmpty()) {
            val prev = prevWater
            prevWater = state.waterMl
            if (prev != null && prev < 3000.0 && state.waterMl >= 3000.0 && !hasCelebratedWater) {
                hasCelebratedWater = true
                showFireworks = true
            }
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Steps: ",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    RollingText(
                                        text = state.steps.toString(),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = " / 10,000",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Water: ",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    RollingText(
                                        text = String.format("%.1f", state.waterMl / 1000.0),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "L / 3.0L",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val textColor = if (ratio > 1.0f) Color(0xFFF44336) else MaterialTheme.colorScheme.onSurface
                                    val textStyle = MaterialTheme.typography.bodyMedium.copy(color = textColor)
                                    Text(
                                        text = "${budget.category} Budget Used: ",
                                        style = textStyle
                                    )
                                    RollingText(
                                        text = String.format("%.0f%%", ratio * 100),
                                        style = textStyle
                                    )
                                    Text(
                                        text = " ($",
                                        style = textStyle
                                    )
                                    RollingText(
                                        text = String.format("%.2f", budget.spentAmount),
                                        style = textStyle
                                    )
                                    Text(
                                        text = " / $${String.format("%.2f", budget.limitAmount)})",
                                        style = textStyle
                                    )
                                }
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
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Left: To-do lists
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "To-do Lists",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            if (state.todoLists.isEmpty()) {
                                Text(
                                    text = "No lists created",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    state.todoLists.take(4).forEach { list ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
                                                .clickable {
                                                    todoViewModel.expandList(list.id)
                                                    onNavigateToTab(Todo)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                val priority = state.todoListPriorities[list.id]
                                                if (priority != null) {
                                                    val markerColor = when (priority) {
                                                        "HIGH" -> Color(0xFFF44336)
                                                        "MEDIUM" -> Color(0xFFFFEB3B)
                                                        else -> Color(0xFF4CAF50)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(markerColor)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.TaskAlt,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "${list.name} (${state.todoTaskCounts[list.id] ?: 0})",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Right: Shopping lists
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Shopping Lists",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            if (state.shoppingLists.isEmpty()) {
                                Text(
                                    text = "No lists created",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    state.shoppingLists.take(4).forEach { list ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
                                                .clickable {
                                                    shoppingViewModel.expandList(list.id)
                                                    onNavigateToTab(Shopping)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ShoppingCart,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "${list.name} (${state.shoppingItemCounts[list.id] ?: 0})",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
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

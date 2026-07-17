package com.example.warlock.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import kotlin.math.roundToInt
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.OutlinedTextField
import androidx.navigation3.runtime.NavKey
import com.example.warlock.*
import com.example.warlock.theme.BubbleHeader
import com.example.warlock.theme.FitnessQuickAddButton
import com.example.warlock.theme.GlassCard
import com.example.warlock.theme.WarlockBackground
import com.example.warlock.ui.viewmodels.ShoppingViewModel
import com.example.warlock.data.ShoppingItemEntity
import java.util.Random

private fun formatDouble(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(
    viewModel: ShoppingViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    
    var showAddListDialog by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    
    var newListName by remember { mutableStateOf("") }
    
    var newItemName by remember { mutableStateOf("") }
    var newItemQty by remember { mutableStateOf("1") }
    var newItemUnit by remember { mutableStateOf("pcs") }
    var newItemPrice by remember { mutableStateOf("$0.00") }

    val expandedListIds by viewModel.expandedListIds.collectAsState()
    var activeListIdForAdding by remember { mutableStateOf<Int?>(null) }

    var itemToEdit by remember { mutableStateOf<ShoppingItemEntity?>(null) }
    var editName by remember { mutableStateOf("") }
    var editQty by remember { mutableStateOf("") }
    var editUnit by remember { mutableStateOf("") }
    var editPrice by remember { mutableStateOf("") }

    LaunchedEffect(itemToEdit) {
        itemToEdit?.let {
            editName = it.name
            editQty = formatDouble(it.quantity)
            editUnit = it.unit
            editPrice = "$${String.format("%.2f", it.estimatedPrice)}"
        }
    }

    LaunchedEffect(showAddItemDialog) {
        if (!showAddItemDialog) {
            newItemName = ""
            newItemQty = "1"
            newItemUnit = "pcs"
            newItemPrice = "$0.00"
        }
    }

    WarlockBackground {
        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Title Block
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BubbleHeader(text = "Shopping Lists")
                IconButton(onClick = { showAddListDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add List", tint = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Error display
            state.errorMessage?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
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

            if (state.lists.isEmpty()) {
                Text(
                    text = "No shopping lists created. Tap '+' above to get started.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    state.lists.forEach { list ->
                        val isExpanded = expandedListIds.contains(list.id)

                        item(key = "list_${list.id}") {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { viewModel.toggleListExpanded(list.id) },
                                cornerRadius = 16.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .padding(end = 4.dp)
                                        )
                                        val itemsCount = (state.itemsMap[list.id] ?: emptyList()).count { !it.isCompleted }
                                        Text(
                                            text = "${list.name} ($itemsCount)",
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Add Item",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clickable {
                                                    activeListIdForAdding = list.id
                                                    showAddItemDialog = true
                                                }
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete List",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clickable { viewModel.deleteList(list) }
                                        )
                                    }
                                }
                            }
                        }

                        if (isExpanded) {
                            val itemsList = (state.itemsMap[list.id] ?: emptyList())
                                .sortedWith(compareBy({ it.isCompleted }, { it.id }))

                            item(key = "list_total_${list.id}") {
                                val totalPrice = itemsList.filter { !it.isCompleted }.sumOf { it.quantity * it.estimatedPrice }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Items in ${list.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                    )
                                    if (totalPrice > 0.0) {
                                        Text(
                                            text = "Est. Cost: $${String.format("%.2f", totalPrice)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }

                            if (itemsList.isEmpty()) {
                                item(key = "list_empty_${list.id}") {
                                    Text(
                                        text = "No items in this list. Tap '+' to add items.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp)
                                    )
                                }
                            } else {
                                items(itemsList, key = { "item_${it.id}" }) { item ->
                                    val isCompleted = item.isCompleted
                                    val scale = if (isCompleted) 0.97f else 1.0f
                                    val borderAlpha = if (isCompleted) 0.02f else 0.08f
                                    val cardBgColor = if (isCompleted) {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                                    }
                                    val contentAlpha = if (isCompleted) 0.45f else 1.0f

                                    var isSwipedLeft by remember(item.id) { mutableStateOf(false) }
                                    val swipeOffset by animateFloatAsState(
                                        targetValue = if (isSwipedLeft) -80f else 0f,
                                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        // Swipe actions container (underneath)
                                        Row(
                                            modifier = Modifier
                                                .padding(end = 16.dp)
                                                .graphicsLayer {
                                                    alpha = if (swipeOffset <= -75f) 1f else 0f
                                                },
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit Item",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clickable {
                                                        itemToEdit = item
                                                        isSwipedLeft = false
                                                    }
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Item",
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clickable {
                                                        viewModel.deleteItem(item)
                                                        isSwipedLeft = false
                                                    }
                                            )
                                        }

                                        // Item card (foreground)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .offset(x = swipeOffset.dp)
                                                .scale(scale)
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(cardBgColor)
                                                .border(
                                                    width = 1.dp,
                                                    brush = Brush.linearGradient(
                                                        colors = listOf(
                                                            Color.White.copy(alpha = borderAlpha),
                                                            Color.White.copy(alpha = borderAlpha * 0.5f)
                                                        )
                                                    ),
                                                    shape = RoundedCornerShape(24.dp)
                                                )
                                                .pointerInput(Unit) {
                                                    detectHorizontalDragGestures { change, dragAmount ->
                                                        change.consume()
                                                        if (dragAmount < -15f) {
                                                            isSwipedLeft = true
                                                        } else if (dragAmount > 15f) {
                                                            isSwipedLeft = false
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                        ) {
                                            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Checkbox(
                                                            checked = item.isCompleted,
                                                            onCheckedChange = { viewModel.toggleItem(item) }
                                                        )
                                                        Column(modifier = Modifier.padding(start = 8.dp)) {
                                                            Text(
                                                                text = item.name,
                                                                style = MaterialTheme.typography.bodyLarge,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = LocalContentColor.current
                                                            )
                                                            
                                                            val totalPrice = item.quantity * item.estimatedPrice
                                                            val displayDesc = if (item.quantity == 1.0 && (item.unit.trim().lowercase() == "pcs" || item.unit.isBlank())) {
                                                                "$${String.format("%.2f", totalPrice)}"
                                                            } else {
                                                                "Qty: ${formatDouble(item.quantity)} ${item.unit} | $${String.format("%.2f", totalPrice)}"
                                                            }
                                                            
                                                            Text(
                                                                text = displayDesc,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = LocalContentColor.current.copy(alpha = 0.6f)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "list_divider_${list.id}") {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(100.dp))
                    }
                }
            }
        }
    }

    // Add List Dialog
    if (showAddListDialog) {
        AlertDialog(
            onDismissRequest = { showAddListDialog = false },
            title = { Text("Create Shopping List") },
            text = {
                TextField(
                    value = newListName,
                    onValueChange = { newListName = it },
                    placeholder = { Text("e.g. Online Shopping, Weekly Groceries") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newListName.isNotBlank()) {
                            viewModel.addList(newListName)
                            newListName = ""
                            showAddListDialog = false
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddListDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Item Dialog
    if (showAddItemDialog) {
        var validationError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            title = { Text("Add Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = newItemName,
                        onValueChange = { newItemName = it },
                        label = { Text("Item Name") }
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            TextButton(
                                onClick = {
                                    val current = newItemQty.toDoubleOrNull() ?: 1.0
                                    if (current > 1.0) {
                                        newItemQty = formatDouble(current - 1.0)
                                    }
                                },
                                modifier = Modifier.size(36.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("-", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedTextField(
                                value = newItemQty,
                                onValueChange = { newItemQty = it },
                                modifier = Modifier.width(60.dp),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                                singleLine = true
                            )
                            TextButton(
                                onClick = {
                                    val current = newItemQty.toDoubleOrNull() ?: 1.0
                                    newItemQty = formatDouble(current + 1.0)
                                },
                                modifier = Modifier.size(36.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        TextField(
                            value = newItemUnit,
                            onValueChange = { newItemUnit = it },
                            label = { Text("Unit") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    TextField(
                        value = newItemPrice,
                        onValueChange = { newItemPrice = it },
                        label = { Text("Est. Price") }
                    )
                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newItemName.isBlank()) {
                            validationError = "Item name cannot be blank"
                        } else {
                            val qtyInt = newItemQty.toIntOrNull()
                            if (qtyInt == null || qtyInt <= 0) {
                                validationError = "Quantity must be a positive integer"
                            } else if (activeListIdForAdding != null) {
                                val priceVal = newItemPrice.replace("$", "").toDoubleOrNull() ?: 0.0
                                viewModel.addItem(
                                    activeListIdForAdding!!,
                                    newItemName,
                                    qtyInt.toDouble(),
                                    newItemUnit,
                                    priceVal
                                )
                                // Reset
                                newItemName = ""
                                newItemQty = "1"
                                newItemUnit = "pcs"
                                newItemPrice = "$0.00"
                                validationError = null
                                showAddItemDialog = false
                            }
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddItemDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (itemToEdit != null) {
        var validationError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { itemToEdit = null },
            title = { Text("Edit Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Item Name") }
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            TextButton(
                                onClick = {
                                    val current = editQty.toDoubleOrNull() ?: 1.0
                                    if (current > 1.0) {
                                        editQty = formatDouble(current - 1.0)
                                    }
                                },
                                modifier = Modifier.size(36.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("-", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedTextField(
                                value = editQty,
                                onValueChange = { editQty = it },
                                modifier = Modifier.width(60.dp),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                                singleLine = true
                            )
                            TextButton(
                                onClick = {
                                    val current = editQty.toDoubleOrNull() ?: 1.0
                                    editQty = formatDouble(current + 1.0)
                                },
                                modifier = Modifier.size(36.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        TextField(
                            value = editUnit,
                            onValueChange = { editUnit = it },
                            label = { Text("Unit") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    TextField(
                        value = editPrice,
                        onValueChange = { editPrice = it },
                        label = { Text("Est. Price") }
                    )
                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val original = itemToEdit
                        if (original != null) {
                            if (editName.isBlank()) {
                                validationError = "Item name cannot be blank"
                            } else {
                                val qtyInt = editQty.toIntOrNull()
                                if (qtyInt == null || qtyInt <= 0) {
                                    validationError = "Quantity must be a positive integer"
                                } else {
                                    val priceVal = editPrice.replace("$", "").toDoubleOrNull() ?: 0.0
                                    viewModel.updateItem(
                                        original.copy(
                                            name = editName,
                                            quantity = qtyInt.toDouble(),
                                            unit = editUnit,
                                            estimatedPrice = priceVal
                                        )
                                    )
                                    validationError = null
                                    itemToEdit = null
                                }
                            }
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToEdit = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

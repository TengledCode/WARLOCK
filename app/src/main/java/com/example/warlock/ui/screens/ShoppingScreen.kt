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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import com.example.warlock.*
import com.example.warlock.theme.BubbleHeader
import com.example.warlock.theme.FitnessQuickAddButton
import com.example.warlock.theme.GlassCard
import com.example.warlock.theme.WarlockBackground
import com.example.warlock.ui.viewmodels.ShoppingViewModel
import java.util.Random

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
    var newItemQty by remember { mutableStateOf("1.0") }
    var newItemUnit by remember { mutableStateOf("pcs") }
    var newItemPrice by remember { mutableStateOf("0.0") }
    var newItemCategory by remember { mutableStateOf("Groceries") }

    val expandedListIds by viewModel.expandedListIds.collectAsState()
    var activeListIdForAdding by remember { mutableStateOf<Int?>(null) }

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
                                                .size(20.dp)
                                                .padding(end = 4.dp)
                                        )
                                        val itemsCount = (state.itemsMap[list.id] ?: emptyList()).count { !it.isCompleted }
                                        Text(
                                            text = "${list.name} ($itemsCount)",
                                            style = MaterialTheme.typography.titleMedium,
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
                                                .size(20.dp)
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
                                                .size(20.dp)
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

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 4.dp)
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
                                                        Text(
                                                            text = "Qty: ${item.quantity} ${item.unit} | $${String.format("%.2f", item.estimatedPrice)}",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = LocalContentColor.current.copy(alpha = 0.6f)
                                                        )
                                                    }
                                                }
                                                IconButton(onClick = { viewModel.deleteItem(item) }) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Delete Item",
                                                        tint = MaterialTheme.colorScheme.tertiary.copy(alpha = if (isCompleted) 0.3f else 0.7f)
                                                    )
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = newItemQty,
                            onValueChange = { newItemQty = it },
                            label = { Text("Qty") },
                            modifier = Modifier.weight(1f)
                        )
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
                    TextField(
                        value = newItemCategory,
                        onValueChange = { newItemCategory = it },
                        label = { Text("Category") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newItemName.isNotBlank() && activeListIdForAdding != null) {
                            val qtyVal = newItemQty.toDoubleOrNull() ?: 1.0
                            val priceVal = newItemPrice.toDoubleOrNull() ?: 0.0
                            viewModel.addItem(
                                activeListIdForAdding!!,
                                newItemName,
                                qtyVal,
                                newItemUnit,
                                priceVal,
                                newItemCategory
                            )
                            // Reset
                            newItemName = ""
                            newItemQty = "1.0"
                            newItemPrice = "0.0"
                            showAddItemDialog = false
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
}

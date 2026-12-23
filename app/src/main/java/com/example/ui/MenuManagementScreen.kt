package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.MenuItem
import com.example.data.formatRupees
import com.example.data.formatRupeesPlain
import com.example.data.parseRupeesToPaise
import com.example.ui.components.Button3D
import com.example.ui.components.FoodThumbnail
import com.example.ui.components.IconButton3D
import com.example.ui.components.TactilePalettes
import com.example.ui.components.categoryTintColor
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.AvailableGreenBg
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.UnavailableGray
import com.example.ui.theme.UnavailableGrayBg

@Composable
fun MenuManagementScreen(
    menuItems: List<MenuItem>,
    isSaving: Boolean,
    onAddItem: (name: String, pricePaise: Long, category: String, available: Boolean, onDone: () -> Unit) -> Unit,
    onUpdateItem: (id: String, name: String, pricePaise: Long, category: String, available: Boolean, onDone: () -> Unit) -> Unit,
    onToggleAvailability: (MenuItem) -> Unit,
    onDeleteItem: (MenuItem) -> Unit
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var editingItem by remember { mutableStateOf<MenuItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var itemPendingDelete by remember { mutableStateOf<MenuItem?>(null) }

    val categories = remember(menuItems) {
        listOf("All") + (DEFAULT_CATEGORIES + menuItems.map { it.category }).distinct().sorted()
    }
    val filteredItems = remember(menuItems, selectedCategory, searchQuery, strings) {
        val q = searchQuery.trim()
        menuItems.filter { item ->
            val matchCat = selectedCategory == "All" || item.category == selectedCategory
            val matchQ = q.isBlank() ||
                item.name.contains(q, ignoreCase = true) ||
                strings.foodName(item.name).contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                strings.categoryLabel(item.category).contains(q, ignoreCase = true)
            matchCat && matchQ
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Separated Header Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFD5E0DA), RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFD96414))
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = strings.menuItemsTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.menuItemsSubtitle(menuItems.size, menuItems.count { it.available }),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Button3D(
                            text = strings.addItemButton,
                            icon = Icons.Rounded.Add,
                            palette = TactilePalettes.Saffron,
                            onClick = { showAddDialog = true },
                            height = 42.dp,
                            depth = 4.dp,
                            cornerRadius = 12.dp,
                            modifier = Modifier.width(if (strings.isTamil) 156.dp else 136.dp),
                            testTag = "add_menu_item_fab"
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchMenuHint) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = strings.clearSearch)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF6F9F7),
                            unfocusedContainerColor = Color(0xFFF6F9F7),
                            unfocusedBorderColor = Color(0xFFD0DDD6)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("menu_search_input")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val selected = cat == selectedCategory
                    val catColor = if (cat == "All") Color(0xFFD96414) else categoryTintColor(cat)
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                strings.categoryLabel(cat),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White,
                            selectedContainerColor = catColor,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.RestaurantMenu,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.noItemsInView,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = strings.tapAddItemHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 4.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        MenuManageRow(
                            item = item,
                            onToggle = { onToggleAvailability(item) },
                            onEdit = { editingItem = item },
                            onDelete = { itemPendingDelete = item }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MenuItemFormDialog(
            title = strings.addFoodItemTitle,
            initialName = "",
            initialPrice = "",
            initialCategory = "Tiffin",
            initialAvailable = true,
            isSaving = isSaving,
            onDismiss = { showAddDialog = false },
            onSave = { name, pricePaise, category, available ->
                onAddItem(name, pricePaise, category, available) { showAddDialog = false }
            }
        )
    }

    editingItem?.let { item ->
        MenuItemFormDialog(
            title = strings.editFoodItemTitle,
            initialName = item.name,
            initialPrice = formatRupeesPlain(item.pricePaise),
            initialCategory = item.category,
            initialAvailable = item.available,
            isSaving = isSaving,
            onDismiss = { editingItem = null },
            onSave = { name, pricePaise, category, available ->
                onUpdateItem(item.id, name, pricePaise, category, available) { editingItem = null }
            }
        )
    }

    itemPendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            title = { Text(strings.deleteItemTitle(strings.foodName(item.name))) },
            text = { Text(strings.deleteItemBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteItem(item)
                        itemPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun MenuManageRow(
    item: MenuItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val displayName = strings.foodName(item.name)
    val shape = RoundedCornerShape(18.dp)
    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(Color(0xFFC9D4CE))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .clip(shape)
                .background(Color.White)
                .border(1.dp, Color(0xFFD5E0DA), shape)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FoodThumbnail(
                    itemName = item.name,
                    category = item.category,
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = categoryTintColor(item.category).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = strings.categoryLabel(item.category),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = categoryTintColor(item.category),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = if (item.available) AvailableGreenBg else UnavailableGrayBg,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (item.available) strings.available else strings.hidden,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (item.available) AvailableGreen else UnavailableGray,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = formatRupees(item.pricePaise),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0E7D54)
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF5F8F6))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = item.available,
                        onCheckedChange = { onToggle() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF0E7D54)
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (item.available) strings.available else strings.unavailable,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF34443E)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton3D(
                        icon = Icons.Outlined.Edit,
                        contentDescription = strings.editItemCd(displayName),
                        palette = TactilePalettes.RoyalBlue,
                        size = 44.dp,
                        depth = 3.dp,
                        onClick = onEdit,
                        testTag = "edit_item_${item.name.lowercase().replace(" ", "_")}"
                    )
                    IconButton3D(
                        icon = Icons.Outlined.DeleteOutline,
                        contentDescription = strings.deleteItemCd(displayName),
                        palette = TactilePalettes.CoralRed,
                        size = 44.dp,
                        depth = 3.dp,
                        onClick = onDelete,
                        testTag = "delete_item_${item.name.lowercase().replace(" ", "_")}"
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuItemFormDialog(
    title: String,
    initialName: String,
    initialPrice: String,
    initialCategory: String,
    initialAvailable: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialName) }
    var priceText by remember { mutableStateOf(initialPrice) }
    var category by remember { mutableStateOf(initialCategory) }
    var available by remember { mutableStateOf(initialAvailable) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = Color.White,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FoodThumbnail(
                        itemName = name.ifBlank { "Food" },
                        category = category,
                        cornerRadius = 14.dp,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = strings.autoImageNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 60) name = it
                        errorText = null
                    },
                    label = { Text(strings.itemNameLabel) },
                    placeholder = { Text(strings.itemNamePlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_item_name_input")
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { next ->
                        if (next.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            priceText = next
                            errorText = null
                        }
                    },
                    label = { Text(strings.priceLabel) },
                    placeholder = { Text(strings.pricePlaceholder) },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_item_price_input")
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { if (it.length <= 40) category = it },
                    label = { Text(strings.categoryLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DEFAULT_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category.equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            label = { Text(strings.categoryLabel(cat)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.availableForBilling, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = available, onCheckedChange = { available = it })
                }

                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button3D(
                text = if (isSaving) strings.saving else strings.saveItemButton,
                palette = TactilePalettes.Emerald,
                enabled = !isSaving,
                height = 44.dp,
                depth = 3.dp,
                onClick = {
                    val cleanName = name.trim()
                    val pricePaise = parseRupeesToPaise(priceText)
                    if (cleanName.isEmpty()) {
                        errorText = strings.errorEmptyItemName
                    } else if (pricePaise == null || pricePaise <= 0L) {
                        errorText = strings.errorInvalidPrice
                    } else {
                        onSave(cleanName, pricePaise, category.trim().ifEmpty { "Tiffin" }, available)
                    }
                },
                modifier = Modifier.width(126.dp),
                testTag = "save_menu_item_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(strings.cancel)
            }
        }
    )
}

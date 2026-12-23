package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.CartItem
import com.example.data.GstBreakdown
import com.example.data.MenuItem
import com.example.data.formatGstPercent
import com.example.data.formatRupees
import com.example.ui.components.Button3D
import com.example.ui.components.FoodThumbnail
import com.example.ui.components.IconButton3D
import com.example.ui.components.TactilePalettes
import com.example.ui.components.categoryTintColor
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingScreen(
    menuItems: List<MenuItem>,
    cartQuantities: Map<String, Int>,
    cartItems: List<CartItem>,
    gstBreakdown: GstBreakdown,
    totalItemCount: Int,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearCart: () -> Unit,
    onProceedToPayment: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val totalPaise = gstBreakdown.grandTotalPaise
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showCartSheet by remember { mutableStateOf(false) }

    val availableItems = remember(menuItems) { menuItems.filter { it.available } }
    val categories = remember(availableItems) {
        listOf("All") + availableItems.map { it.category }.distinct().sorted()
    }
    val filteredItems = remember(availableItems, selectedCategory, searchQuery, strings) {
        val q = searchQuery.trim()
        availableItems.filter { item ->
            val matchesCat = selectedCategory == "All" || item.category == selectedCategory
            val matchesQuery = q.isBlank() ||
                item.name.contains(q, ignoreCase = true) ||
                strings.foodName(item.name).contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                strings.categoryLabel(item.category).contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideScreen = maxWidth >= 820.dp

        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                MenuSelectionPane(
                    modifier = Modifier
                        .weight(1.45f)
                        .fillMaxHeight(),
                    items = filteredItems,
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onCategorySelect = { selectedCategory = it },
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    cartQuantities = cartQuantities,
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    onOpenMenu = onOpenMenu,
                    bottomSpacer = 16.dp
                )

                Surface(
                    color = Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(10.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, Color(0xFFD0DDD6), RoundedCornerShape(22.dp))
                ) {
                    CurrentBillPanel(
                        cartItems = cartItems,
                        gstBreakdown = gstBreakdown,
                        totalItemCount = totalItemCount,
                        onIncrement = onIncrement,
                        onDecrement = onDecrement,
                        onRemove = onRemove,
                        onClearCart = onClearCart,
                        onProceedToPayment = onProceedToPayment
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                MenuSelectionPane(
                    modifier = Modifier.fillMaxSize(),
                    items = filteredItems,
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onCategorySelect = { selectedCategory = it },
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    cartQuantities = cartQuantities,
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    onOpenMenu = onOpenMenu,
                    bottomSpacer = if (cartItems.isNotEmpty()) 112.dp else 20.dp
                )

                AnimatedVisibility(
                    visible = cartItems.isNotEmpty(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // 3D bottom lip
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(top = 5.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF07422D))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 5.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF0E7D54))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                                .clickable { showCartSheet = true }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("view_current_bill_bar"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = totalItemCount.toString(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = formatRupees(totalPaise),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = strings.tapToViewBill(cartItems.size),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }
                            Button3D(
                                text = strings.pay,
                                icon = Icons.Rounded.Payments,
                                palette = TactilePalettes.Amber,
                                onClick = onProceedToPayment,
                                height = 44.dp,
                                depth = 4.dp,
                                modifier = Modifier.width(if (strings.isTamil) 128.dp else 108.dp),
                                testTag = "sticky_pay_now_button"
                            )
                        }
                    }
                }
            }

            if (showCartSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showCartSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = Color.White
                ) {
                    Box(modifier = Modifier.height(520.dp)) {
                        CurrentBillPanel(
                            cartItems = cartItems,
                            gstBreakdown = gstBreakdown,
                            totalItemCount = totalItemCount,
                            onIncrement = onIncrement,
                            onDecrement = onDecrement,
                            onRemove = onRemove,
                            onClearCart = {
                                onClearCart()
                                showCartSheet = false
                            },
                            onProceedToPayment = {
                                showCartSheet = false
                                onProceedToPayment()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuSelectionPane(
    modifier: Modifier,
    items: List<MenuItem>,
    categories: List<String>,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    cartQuantities: Map<String, Int>,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onOpenMenu: () -> Unit,
    bottomSpacer: Dp
) {
    val strings = LocalAppStrings.current
    Column(modifier = modifier.padding(top = 10.dp)) {
        // Separated Header Band
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFD5E0DA), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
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
                                .height(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF0E7D54))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.newOrderBill,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button3D(
                        text = strings.menuButton,
                        icon = Icons.Rounded.Edit,
                        palette = TactilePalettes.Saffron,
                        onClick = onOpenMenu,
                        height = 38.dp,
                        depth = 3.dp,
                        cornerRadius = 11.dp,
                        modifier = Modifier.width(106.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchBillingHint) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = strings.clearSearch)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFF6F9F7),
                        unfocusedContainerColor = Color(0xFFF6F9F7),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFFD0DDD6)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("billing_search_input")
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
            categories.forEach { category ->
                val selected = category == selectedCategory
                val catColor = if (category == "All") Color(0xFF0E7D54) else categoryTintColor(category)
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelect(category) },
                    label = {
                        Text(
                            strings.categoryLabel(category),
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

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Fastfood,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.noMatchingFoodItems,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Button3D(
                        text = strings.openMenuManagement,
                        palette = TactilePalettes.Saffron,
                        onClick = onOpenMenu,
                        height = 46.dp,
                        depth = 4.dp
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 4.dp,
                    bottom = bottomSpacer
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { it.id }) { item ->
                    val qty = cartQuantities[item.id] ?: 0
                    BillingItemCard(
                        item = item,
                        quantity = qty,
                        onIncrement = { onIncrement(item.id) },
                        onDecrement = { onDecrement(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BillingItemCard(
    item: MenuItem,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val strings = LocalAppStrings.current
    val displayName = strings.foodName(item.name)
    val isSelected = quantity > 0
    val catColor = categoryTintColor(item.category)
    val cardShape = RoundedCornerShape(18.dp)

    Box(modifier = Modifier.fillMaxWidth()) {
        // Raised 3D card lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .clip(cardShape)
                .background(if (isSelected) Color(0xFF0A6644) else Color(0xFFC8D3CD))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .clip(cardShape)
                .background(if (isSelected) Color(0xFFF0FBF5) else Color.White)
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) Color(0xFF0E7D54) else Color(0xFFD5E0DA),
                    shape = cardShape
                )
                .clickable(onClick = onIncrement)
                .testTag("billing_item_${item.name.lowercase().replace(" ", "_")}")
        ) {
            // Appetizing Food Photo Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
            ) {
                FoodThumbnail(
                    itemName = item.name,
                    category = item.category,
                    cornerRadius = 0.dp,
                    modifier = Modifier.fillMaxSize()
                )
                // Category Pill on top-left
                Surface(
                    color = catColor.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = strings.categoryLabel(item.category),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                // Live Quantity Badge when selected
                if (isSelected) {
                    Surface(
                        color = Color(0xFF0E7D54),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .border(1.5.dp, Color.White, RoundedCornerShape(999.dp))
                    ) {
                        Text(
                            text = "×$quantity",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Item Info + 3D + / - Stepper
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF13211B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRupees(item.pricePaise),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0E7D54)
                    )
                    if (isSelected) {
                        Text(
                            text = "= ${formatRupees(item.pricePaise * quantity)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD96414)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton3D(
                        icon = Icons.Rounded.Remove,
                        contentDescription = strings.decreaseCd(displayName),
                        palette = if (quantity > 0) TactilePalettes.CoralRed else TactilePalettes.Neutral,
                        enabled = quantity > 0,
                        size = 44.dp,
                        depth = 3.dp,
                        onClick = onDecrement,
                        testTag = "minus_${item.name.lowercase().replace(" ", "_")}"
                    )

                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) Color(0xFF0E7D54) else Color(0xFF6B7872)
                    )

                    IconButton3D(
                        icon = Icons.Rounded.Add,
                        contentDescription = strings.increaseCd(displayName),
                        palette = TactilePalettes.Emerald,
                        size = 44.dp,
                        depth = 3.dp,
                        onClick = onIncrement,
                        testTag = "plus_${item.name.lowercase().replace(" ", "_")}"
                    )
                }
            }
        }
    }
}

@Composable
private fun CurrentBillPanel(
    cartItems: List<CartItem>,
    gstBreakdown: GstBreakdown,
    totalItemCount: Int,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearCart: () -> Unit,
    onProceedToPayment: () -> Unit
) {
    val totalPaise = gstBreakdown.grandTotalPaise
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFECF9F2))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.ShoppingCart,
                    contentDescription = null,
                    tint = Color(0xFF0E7D54),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.currentBillTitle(totalItemCount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF094F35)
                )
            }
            if (cartItems.isNotEmpty()) {
                TextButton(onClick = onClearCart) {
                    Text(strings.clear, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingCart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.billIsEmpty,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = strings.tapPlusHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cartItems, key = { it.menuItem.id }) { cart ->
                    val displayName = strings.foodName(cart.menuItem.name)
                    Surface(
                        color = Color(0xFFF7FAF8),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFD5E0DA), RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FoodThumbnail(
                                itemName = cart.menuItem.name,
                                category = cart.menuItem.category,
                                cornerRadius = 10.dp,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatRupees(cart.menuItem.pricePaise)} × ${cart.quantity} = ${formatRupees(cart.lineTotalPaise)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    color = Color(0xFF0E7D54),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            IconButton(onClick = { onDecrement(cart.menuItem.id) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = strings.decreaseCd(displayName), modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = cart.quantity.toString(),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onIncrement(cart.menuItem.id) }) {
                                Icon(Icons.Rounded.Add, contentDescription = strings.increaseCd(displayName), modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onRemove(cart.menuItem.id) }) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = strings.removeCd(displayName),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = Color(0xFFD5E0DA)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.subtotal,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatRupees(gstBreakdown.subtotalPaise),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (gstBreakdown.gstEnabled && gstBreakdown.totalTaxPaise > 0L) {
            val halfPct = formatGstPercent(gstBreakdown.gstPercent / 2.0)
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.cgstLabel(halfPct),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatRupees(gstBreakdown.cgstPaise),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.sgstLabel(halfPct),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatRupees(gstBreakdown.sgstPaise),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.grandTotal,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = formatRupees(totalPaise),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0E7D54)
            )
        }

        Spacer(Modifier.height(14.dp))

        Button3D(
            text = if (cartItems.isEmpty()) strings.addItemsToBill
            else strings.proceedToPayment(formatRupees(totalPaise)),
            icon = Icons.Rounded.Payments,
            palette = TactilePalettes.Emerald,
            enabled = cartItems.isNotEmpty(),
            onClick = onProceedToPayment,
            height = 54.dp,
            depth = 5.dp,
            modifier = Modifier.fillMaxWidth(),
            testTag = "proceed_payment_button"
        )
    }
}

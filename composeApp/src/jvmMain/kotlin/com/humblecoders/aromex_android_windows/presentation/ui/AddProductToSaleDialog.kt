package com.humblecoders.aromex_android_windows.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.humblecoders.aromex_android_windows.domain.model.Product
import com.humblecoders.aromex_android_windows.domain.model.ProductFilterSelections
import com.humblecoders.aromex_android_windows.domain.model.ProductPricing
import com.humblecoders.aromex_android_windows.domain.model.ProductTableData
import com.humblecoders.aromex_android_windows.domain.model.StorageLocation
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SalesViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SpecificationViewModel
import com.humblecoders.aromex_android_windows.ui.theme.AromexColors
import androidx.compose.runtime.collectAsState

// Simple data class for dropdown items
data class StorageLocationDropdownItem(
    val id: String,
    val name: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductToSaleCard(
    showCard: Boolean,
    onDismiss: () -> Unit,
    onAddProducts: (List<ProductPricing>) -> Unit,
    specificationViewModel: SpecificationViewModel,
    salesViewModel: SalesViewModel,
    isDarkTheme: Boolean = false
) {
    // Step navigation: 0 = Product selection, 1 = Set selling prices
    var currentStep by remember { mutableStateOf(0) }

    // Reset step when dialog closes
    LaunchedEffect(showCard) {
        if (!showCard) {
            currentStep = 0
        }
    }
    // Fetch storage locations when dialog opens
    LaunchedEffect(Unit) {
        specificationViewModel.fetchStorageLocations()
    }
    
    val storageLocationsState by specificationViewModel.storageLocations.collectAsState()
    val storageLocationsLoading by specificationViewModel.storageLocationsLoading.collectAsState()
    
    var selectedStorageLocation by remember { mutableStateOf<StorageLocationDropdownItem?>(null) }
    var storageLocationSearchQuery by remember { mutableStateOf("") }
    var storageLocationExpanded by remember { mutableStateOf(false) }
    
    // Selection state for cascading filters inside the table
    var selectedBrand by remember { mutableStateOf<String?>(null) }
    var selectedModel by remember { mutableStateOf<String?>(null) }
    var selectedCapacity by remember { mutableStateOf<String?>(null) }
    var selectedColor by remember { mutableStateOf<String?>(null) }
    var selectedDevices by remember { mutableStateOf<Set<String>>(emptySet()) }
    
    // Track all selected products across all storage locations
    var allSelectedProducts by remember { mutableStateOf<List<Product>>(emptyList()) }
    
    // Reset all fields when dialog is closed
    LaunchedEffect(showCard) {
        if (!showCard) {
            // Dialog is closing, reset all fields and pricing state
            salesViewModel.resetPricingState()
            selectedStorageLocation = null
            storageLocationSearchQuery = ""
            storageLocationExpanded = false
            selectedBrand = null
            selectedModel = null
            selectedCapacity = null
            selectedColor = null
            selectedDevices = emptySet()
            allSelectedProducts = emptyList()
            // Clear products in ViewModel
            specificationViewModel.clearProducts()
        }
    }
    
    // Reset dependent filter selections when parent selection changes
    // Note: selectedDevices is NOT cleared here to allow multi-brand device selection
    LaunchedEffect(selectedBrand) {
        if (selectedBrand == null) {
            selectedModel = null
            selectedCapacity = null
            selectedColor = null
        }
    }
    
    LaunchedEffect(selectedModel) {
        if (selectedModel == null) {
            selectedCapacity = null
            selectedColor = null
        }
    }
    
    LaunchedEffect(selectedCapacity) {
        if (selectedCapacity == null) {
            selectedColor = null
        }
    }
    
    // Collect products state (already filtered by repository)
    val productsState by specificationViewModel.products.collectAsState()
    
    // Fetch products when storage location is selected - uses repository Firebase query
    // Clear filters when storage location changes (but keep selected devices)
    LaunchedEffect(selectedStorageLocation?.id) {
        val storageLocationId = selectedStorageLocation?.id
        // Clear filters when storage location changes (filters are location-specific)
        selectedBrand = null
        selectedModel = null
        selectedCapacity = null
        selectedColor = null
        // Keep selectedDevices - don't clear them when location changes
        if (storageLocationId != null) {
            // Clear products first to show loading state
            specificationViewModel.clearProducts()
            // Then fetch filtered products
            specificationViewModel.fetchProductsByStorageLocation(
                storageLocationId = storageLocationId,
                showActiveOnly = false
            )
        } else {
            // Clear products when no storage location is selected
            specificationViewModel.clearProducts()
        }
    }
    
    // Products are already filtered by repository - use directly (already reactive via collectAsState)
    // Note: We use productsState directly for table computation so that clicking IMEI doesn't filter the table columns
    // selectedDevices is only used for final product selection when clicking "Next"
    
    // Create filter selections object
    val filterSelections = remember(selectedBrand, selectedModel, selectedCapacity, selectedColor) {
        ProductFilterSelections(
            brand = selectedBrand,
            model = selectedModel,
            capacity = selectedCapacity,
            color = selectedColor
        )
    }
    
    // Compute table data using ViewModel - recompute when products or filter selections change
    // Use productsState directly (not filtered by selectedDevices) so clicking IMEI doesn't filter table columns
    val tableData = remember(productsState, filterSelections) {
        specificationViewModel.computeProductTableData(
            filteredProducts = productsState,
            filterSelections = filterSelections
        )
    }
    
    // Extract column data from tableData
    val brandColumn = tableData.brandColumn
    val modelColumn = tableData.modelColumn
    val capacityColumn = tableData.capacityColumn
    val colorColumn = tableData.colorColumn
    val deviceColumn = tableData.deviceColumn
    val priceColumn = tableData.priceColumn
    val statusColumn = tableData.statusColumn
    val maxRows = tableData.maxRows
    
    // Convert to dropdown items
    val storageLocations = storageLocationsState.map { 
        StorageLocationDropdownItem(it.id, it.storageLocation) 
    }
    
    // Field position tracking
    var storageLocationFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var storageLocationFieldHeight by remember { mutableStateOf(0.dp) }
    var storageLocationFieldWidth by remember { mutableStateOf(0.dp) }
    var rootPosition by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    
    val shouldShowCard = showCard
    
    AnimatedVisibility(
        visible = shouldShowCard,
        enter = fadeIn(tween(300)) +
                scaleIn(
                    animationSpec = tween(300),
                    initialScale = 0.9f
                ),
        exit = fadeOut(tween(300)) +
                scaleOut(
                    animationSpec = tween(300),
                    targetScale = 0.9f
                )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10000f)
                .background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Box {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .fillMaxHeight(0.9f)
                        .onGloballyPositioned { coordinates ->
                            rootPosition = coordinates.positionInRoot()
                        }
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else Color.White
                    ),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    ) {
                        // Content area with slide transitions
                        AnimatedContent(
                            targetState = currentStep,
                            modifier = Modifier.weight(1f),
                            transitionSpec = {
                                val direction = if (targetState > initialState) 1 else -1
                                (slideInHorizontally(
                                    animationSpec = tween(300),
                                    initialOffsetX = { it * direction }
                                ) + fadeIn(animationSpec = tween(300))) togetherWith
                                        (slideOutHorizontally(
                                            animationSpec = tween(300),
                                            targetOffsetX = { -it * direction }
                                        ) + fadeOut(animationSpec = tween(300)))
                            },
                            label = "addProductSteps"
                        ) { step ->
                            when (step) {
                                0 -> {
                                    // Step 1: Product selection - scrollable content + fixed buttons at bottom
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.spacedBy(20.dp)
                                        ) {
                            // Header placeholder - we use the card header above
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                    Text(
                                        text = "Add Product to Sale",
                                    fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDarkTheme) Color.White else Color.Black
                                    )

                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                            )
                    
                            // Storage Location Section
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Storage Location",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkTheme) Color.White else Color.Black
                                )
                                
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { coordinates ->
                                            storageLocationFieldPosition = coordinates.positionInRoot()
                                            storageLocationFieldHeight = with(density) { coordinates.size.height.toDp() }
                                            storageLocationFieldWidth = with(density) { coordinates.size.width.toDp() }
                                        }
                                ) {
                                    OutlinedTextField(
                                        value = storageLocationSearchQuery,
                                        onValueChange = { newValue ->
                                            storageLocationSearchQuery = newValue
                                            if (selectedStorageLocation != null && newValue != selectedStorageLocation?.name) {
                                                selectedStorageLocation = null
                                            }
                                            storageLocationExpanded = true
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { focusState: FocusState ->
                                                // Open dropdown when field gains focus (clicked)
                                                if (focusState.isFocused && !storageLocationExpanded && !storageLocationsLoading) {
                                                    storageLocationExpanded = true
                                                }
                                            },
                                        placeholder = {
                                            Text(
                                                text = "Choose storage location",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                fontSize = 14.sp
                                            )
                                        },
                                        singleLine = true,
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { storageLocationExpanded = !storageLocationExpanded },
                                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                                            ) {
                                                Icon(
                                                    imageVector = if (storageLocationExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                                    contentDescription = if (storageLocationExpanded) "Hide" else "Show"
                                                )
                                            }
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color(0xFFF5F5F5),
                                            unfocusedContainerColor = Color(0xFFF5F5F5),
                                            focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                            focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                            unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                            cursorColor = if (isDarkTheme) Color.White else Color.Black
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        enabled = !storageLocationsLoading
                                    )
                                }
                                
                                // Helper text - removed or made lighter
                            }
                            
                            // Available Devices Card
                            if (selectedStorageLocation != null) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Title and Selection Count
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Available Devices",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDarkTheme) Color.White else Color.Black
                                        )
                                        if (allSelectedProducts.isNotEmpty()) {
                                            Surface(
                                                color = Color(0xFF2196F3),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                Text(
                                                    text = "${allSelectedProducts.size} selected",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Table with light background
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = Color(0xFFF5F5F5),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp)
                                        ) {
                                        // Table Header
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp),
                                            horizontalArrangement = Arrangement.Start,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Brand",
                                                modifier = Modifier.weight(1f).widthIn(min = 32.dp),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF666666)
                                            )
                                            Text(
                                                text = "Model",
                                                modifier = Modifier.weight(1f).widthIn(min = 40.dp),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF666666)
                                            )
                                            Text(
                                                text = "Capacity",
                                                modifier = Modifier.weight(1f).widthIn(min = 40.dp),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF666666)
                                            )
                                            Text(
                                                text = "Color",
                                                modifier = Modifier.weight(1f).widthIn(min = 32.dp),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF666666)
                                            )
                                            Text(
                                                text = "Device (IMEI/Carrier)",
                                                modifier = Modifier.weight(1.8f).widthIn(min = 64.dp),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF666666)
                                            )
                                        }

                                            Spacer(modifier = Modifier.height(12.dp))
                                        
                                        // Table Rows
                                        if (maxRows == 0 || productsState.isEmpty()) {
                                            Text(
                                                text = "No devices available",
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(vertical = 16.dp)
                                            )
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier.height(400.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                items(maxRows) { index ->
                                                    val brand = brandColumn.getOrNull(index)
                                                    val model = modelColumn.getOrNull(index)
                                                    val capacity = capacityColumn.getOrNull(index)
                                                    val color = colorColumn.getOrNull(index)
                                                    val device = deviceColumn.getOrNull(index)
                                                    val price = priceColumn.getOrNull(index)
                                                    val status = statusColumn.getOrNull(index)

                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                                .padding(vertical = 4.dp),
                                                        horizontalArrangement = Arrangement.Start,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                            // Brand column
                                                        val isBrandSelected = brand != null && selectedBrand == brand
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clickable(
                                                                    enabled = brand != null,
                                                                    indication = null,
                                                                    interactionSource = remember { MutableInteractionSource() }
                                                                ) {
                                                                    if (selectedBrand == brand) {
                                                                        selectedBrand = null
                                                                    } else {
                                                                        selectedBrand = brand
                                                                    }
                                                                    selectedModel = null
                                                                    selectedCapacity = null
                                                                    selectedColor = null
                                                                }
                                                                .pointerHoverIcon(PointerIcon.Hand)
                                                                .then(
                                                                    if (isBrandSelected) {
                                                                        Modifier
                                                                            .background(Color(0xFF9C27B0), RoundedCornerShape(6.dp))
                                                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                                    } else {
                                                                            Modifier.padding(horizontal = 4.dp)
                                                                    }
                                                                ),
                                                            contentAlignment = Alignment.CenterStart
                                                        ) {
                                                            Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Text(
                                                                    text = brand.orEmpty(),
                                                                        fontSize = 14.sp,
                                                                        fontWeight = if (isBrandSelected) FontWeight.Medium else FontWeight.Normal,
                                                                        color = if (isBrandSelected) Color.White else Color.Black,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                if (isBrandSelected) {
                                                                    Icon(
                                                                        Icons.Default.Check,
                                                                        contentDescription = null,
                                                                        tint = Color.White,
                                                                            modifier = Modifier.size(18.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        
                                                            // Model column
                                                        val isModelSelected = model != null && selectedModel == model
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clickable(
                                                                    enabled = model != null,
                                                                    indication = null,
                                                                    interactionSource = remember { MutableInteractionSource() }
                                                                ) {
                                                                    if (selectedModel == model) {
                                                                        selectedModel = null
                                                                    } else {
                                                                        selectedModel = model
                                                                    }
                                                                    selectedCapacity = null
                                                                    selectedColor = null
                                                                }
                                                                .pointerHoverIcon(PointerIcon.Hand)
                                                                .then(
                                                                    if (isModelSelected) {
                                                                        Modifier
                                                                            .background(Color(0xFFFF9800), RoundedCornerShape(6.dp))
                                                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                                    } else {
                                                                            Modifier.padding(horizontal = 4.dp)
                                                                    }
                                                                ),
                                                            contentAlignment = Alignment.CenterStart
                                                        ) {
                                                            Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Text(
                                                                    text = model.orEmpty(),
                                                                        fontSize = 14.sp,
                                                                        fontWeight = if (isModelSelected) FontWeight.Medium else FontWeight.Normal,
                                                                        color = if (isModelSelected) Color.White else Color.Black,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                if (isModelSelected) {
                                                                    Icon(
                                                                        Icons.Default.Check,
                                                                        contentDescription = null,
                                                                        tint = Color.White,
                                                                            modifier = Modifier.size(18.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        
                                                            // Capacity column
                                                        val isCapacitySelected = capacity != null && selectedCapacity == capacity
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clickable(
                                                                    enabled = capacity != null,
                                                                    indication = null,
                                                                    interactionSource = remember { MutableInteractionSource() }
                                                                ) {
                                                                    selectedCapacity = if (selectedCapacity == capacity) {
                                                                        null
                                                                    } else {
                                                                        capacity
                                                                    }
                                                                    selectedColor = null
                                                                }
                                                                .pointerHoverIcon(PointerIcon.Hand)
                                                                .then(
                                                                    if (isCapacitySelected) {
                                                                        Modifier
                                                                            .background(Color(0xFF2196F3), RoundedCornerShape(6.dp))
                                                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                                    } else {
                                                                            Modifier.padding(horizontal = 4.dp)
                                                                    }
                                                                ),
                                                            contentAlignment = Alignment.CenterStart
                                                        ) {
                                                            Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Text(
                                                                    text = capacity.orEmpty(),
                                                                        fontSize = 14.sp,
                                                                        fontWeight = if (isCapacitySelected) FontWeight.Medium else FontWeight.Normal,
                                                                        color = if (isCapacitySelected) Color.White else Color.Black,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                if (isCapacitySelected) {
                                                                    Icon(
                                                                        Icons.Default.Check,
                                                                        contentDescription = null,
                                                                        tint = Color.White,
                                                                            modifier = Modifier.size(18.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        
                                                            // Color column
                                                        val isColorSelected = color != null && selectedColor == color
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clickable(
                                                                    enabled = color != null,
                                                                    indication = null,
                                                                    interactionSource = remember { MutableInteractionSource() }
                                                                ) {
                                                                    selectedColor = if (selectedColor == color) {
                                                                        null
                                                                    } else {
                                                                        color
                                                                    }
                                                                }
                                                                .pointerHoverIcon(PointerIcon.Hand)
                                                                .then(
                                                                    if (isColorSelected) {
                                                                        Modifier
                                                                            .background(Color(0xFF4CAF50), RoundedCornerShape(6.dp))
                                                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                                    } else {
                                                                            Modifier.padding(horizontal = 4.dp)
                                                                    }
                                                                ),
                                                            contentAlignment = Alignment.CenterStart
                                                        ) {
                                                            Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Text(
                                                                    text = color.orEmpty(),
                                                                        fontSize = 14.sp,
                                                                        fontWeight = if (isColorSelected) FontWeight.Medium else FontWeight.Normal,
                                                                        color = if (isColorSelected) Color.White else Color.Black,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                if (isColorSelected) {
                                                                    Icon(
                                                                        Icons.Default.Check,
                                                                        contentDescription = null,
                                                                        tint = Color.White,
                                                                            modifier = Modifier.size(18.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }

                                                            // Device column - full width pill when selected
                                                            val isDeviceSelected = device != null && device in selectedDevices
                                                        val deviceText = device.orEmpty()
                                                        val priceText = price.orEmpty()
                                                        val statusText = status.orEmpty()
                                                        
                                                            Box(
                                                                modifier = Modifier
                                                                    .weight(1.8f)
                                                                    .clickable(
                                                                        enabled = device != null,
                                                                        indication = null,
                                                                        interactionSource = remember { MutableInteractionSource() }
                                                                    ) {
                                                                        if (device != null) {
                                                                            val wasSelected = device in selectedDevices
                                                                            selectedDevices = if (wasSelected) {
                                                                                selectedDevices - device
                                                                            } else {
                                                                                selectedDevices + device
                                                                            }
                                                                            // Update allSelectedProducts list
                                                                            if (wasSelected) {
                                                                                // Remove product from allSelectedProducts
                                                                                allSelectedProducts = allSelectedProducts.filter { product ->
                                                                                    val deviceString = "${product.IMEI} ${product.carrierName}".trim()
                                                                                    deviceString != device
                                                                                }
                                                                            } else {
                                                                                // Add product to allSelectedProducts
                                                                                val productToAdd = productsState.find { product ->
                                                                                    val deviceString = "${product.IMEI} ${product.carrierName}".trim()
                                                                                    deviceString == device
                                                                                }
                                                                                if (productToAdd != null && !allSelectedProducts.any { it.id == productToAdd.id }) {
                                                                                    allSelectedProducts = allSelectedProducts + productToAdd
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                    .pointerHoverIcon(PointerIcon.Hand)
                                                                    .then(
                                                                        if (isDeviceSelected) {
                                                                            Modifier
                                                                                .background(Color(0xFF2196F3), RoundedCornerShape(6.dp))
                                                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                                        } else {
                                                                            Modifier.padding(horizontal = 4.dp)
                                                                        }
                                                                    ),
                                                                contentAlignment = Alignment.CenterStart
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                if (deviceText.isNotEmpty()) {
                                                                    val parts = deviceText.split(" ", limit = 2)
                                                                    val imei = parts.getOrNull(0) ?: ""
                                                                    val carrier = parts.getOrNull(1) ?: ""
                                                                    
                                                                    Column {
                                                                        if (imei.isNotEmpty()) {
                                                                                Text(
                                                                                    text = imei,
                                                                                    fontSize = 14.sp,
                                                                                    fontWeight = if (isDeviceSelected) FontWeight.Medium else FontWeight.Normal,
                                                                                    color = if (isDeviceSelected) Color.White else Color.Black,
                                                                                    maxLines = 1,
                                                                                    overflow = TextOverflow.Ellipsis
                                                                                )
                                                                        }
                                                                        if (carrier.isNotEmpty()) {
                                                                            Text(
                                                                                text = carrier,
                                                                                    fontSize = 12.sp,
                                                                                    color = if (isDeviceSelected) Color.White.copy(alpha = 0.9f) else Color(0xFF666666),
                                                                                maxLines = 1,
                                                                                overflow = TextOverflow.Ellipsis
                                                                            )
                                                                            }
                                                                        }
                                                                    }

                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                if (priceText.isNotEmpty()) {
                                                                    Text(
                                                                        text = priceText,
                                                                                fontSize = 14.sp,
                                                                                fontWeight = if (isDeviceSelected) FontWeight.Medium else FontWeight.Normal,
                                                                                color = if (isDeviceSelected) Color.White else Color.Black
                                                                            )
                                                                        }

                                                                if (statusText.isNotEmpty()) {
                                                                    Surface(
                                                                        color = if (statusText.lowercase() == "active")
                                                                            Color(0xFF4CAF50)
                                                                        else
                                                                            Color.Gray,
                                                                        shape = RoundedCornerShape(12.dp)
                                                                        ) {
                                                                            Text(
                                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                                                text = statusText,
                                                                                color = Color.White,
                                                                                fontSize = 11.sp,
                                                                                    fontWeight = FontWeight.Medium
                                                                            )
                                                                            }
                                                                        }

                                                                        if (isDeviceSelected) {
                                                                            Icon(
                                                                                Icons.Default.Check,
                                                                                contentDescription = null,
                                                                                tint = Color.White,
                                                                                modifier = Modifier.size(18.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                                
                                        Spacer(modifier = Modifier.height(16.dp))
                                        
                                        // Action Buttons - Fixed at bottom (outside scroll)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = onDismiss,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .pointerHoverIcon(PointerIcon.Hand),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                                            ) {
                                                Text(
                                                    text = "Cancel",
                                                    color = Color.Black,
                                                    fontSize = 15.sp
                                                )
                                            }
                                            
                                            Button(
                                                onClick = {
                                                    if (selectedStorageLocation != null && allSelectedProducts.isNotEmpty()) {
                                                        storageLocationExpanded = false
                                                        currentStep = 1
                                                    }
                                                },
                                                enabled = selectedStorageLocation != null && allSelectedProducts.isNotEmpty(),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .pointerHoverIcon(PointerIcon.Hand),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFF2196F3),
                                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                                                ),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "Next",
                                                    color = Color.White,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                                1 -> {
                                    // Step 2: Set selling prices
                                    val selectedStorage = storageLocationsState.find { it.id == selectedStorageLocation?.id }
                                    if (selectedStorage != null) {
                                        SetSellingPricesContent(
                                            storageLocation = selectedStorage,
                                            selectedProducts = allSelectedProducts,
                                            salesViewModel = salesViewModel,
                                            onAddProducts = { productPricings ->
                                                salesViewModel.resetPricingState()
                                                onAddProducts(productPricings)
                                            },
                                            onPrevious = { currentStep = 0 },
                                            isDarkTheme = isDarkTheme
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Dropdown positioned outside the Column to avoid layout constraints (only show on step 0)
                if (currentStep == 0) {
                SearchableDropdown(
                    items = storageLocations,
                    selectedItem = selectedStorageLocation,
                    searchQuery = storageLocationSearchQuery,
                    expanded = storageLocationExpanded,
                    onItemSelected = { item ->
                        selectedStorageLocation = item
                        storageLocationSearchQuery = item.name
                        storageLocationExpanded = false
                    },
                    onSearchQueryChange = { newValue ->
                        storageLocationSearchQuery = newValue
                        if (selectedStorageLocation != null && newValue != selectedStorageLocation?.name) {
                            selectedStorageLocation = null
                        }
                    },
                    onExpandedChange = { storageLocationExpanded = it },
                    onAddNew = null,
                    fieldPosition = storageLocationFieldPosition,
                    fieldHeight = storageLocationFieldHeight,
                    fieldWidth = storageLocationFieldWidth,
                    rootPosition = rootPosition,
                    density = density,
                    isDarkTheme = isDarkTheme,
                    placeholder = "Choose storage location",
                    getItemDisplayName = { it.name },
                    getItemId = { it.id },
                    getItemType = null,
                    showRolePill = false
                )
                }
            }
        }
    }
}
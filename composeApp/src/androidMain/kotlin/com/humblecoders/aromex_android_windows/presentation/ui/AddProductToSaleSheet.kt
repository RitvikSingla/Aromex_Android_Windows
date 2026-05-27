package com.humblecoders.aromex_android_windows.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humblecoders.aromex_android_windows.domain.model.Product
import com.humblecoders.aromex_android_windows.domain.model.ProductFilterSelections
import com.humblecoders.aromex_android_windows.domain.model.ProductPricing
import com.humblecoders.aromex_android_windows.domain.model.StorageLocation
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SalesViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SpecificationViewModel
import androidx.compose.runtime.collectAsState

// Simple data class for dropdown items
data class StorageLocationDropdownItem(
    val id: String,
    val name: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductToSaleSheet(
    onDismiss: () -> Unit,
    onAddProducts: (List<ProductPricing>) -> Unit,
    specificationViewModel: SpecificationViewModel,
    salesViewModel: SalesViewModel,
    isDarkTheme: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    // Step navigation: 0 = Product selection (Storage + Devices), 1 = Set selling prices (matches Windows)
    var currentStep by remember { mutableStateOf(0) }

    val storageLocationsState by specificationViewModel.storageLocations.collectAsState()
    val storageLocationsLoading by specificationViewModel.storageLocationsLoading.collectAsState()
    val productsState by specificationViewModel.products.collectAsState()

    var selectedStorageLocation by remember { mutableStateOf<StorageLocationDropdownItem?>(null) }
    var storageLocationSearchQuery by remember { mutableStateOf("") }
    var storageLocationExpanded by remember { mutableStateOf(false) }

    // Product selection state (remembered when navigating back)
    var selectedBrand by remember { mutableStateOf<String?>(null) }
    var selectedModel by remember { mutableStateOf<String?>(null) }
    var selectedCapacity by remember { mutableStateOf<String?>(null) }
    var selectedColor by remember { mutableStateOf<String?>(null) }
    var selectedDevices by remember { mutableStateOf<Set<String>>(emptySet()) }
    var allSelectedProducts by remember { mutableStateOf<List<Product>>(emptyList()) }

    // Reset step when sheet closes
    LaunchedEffect(sheetState.isVisible) {
        if (!sheetState.isVisible) {
            currentStep = 0
        }
    }

    // Fetch storage locations when sheet opens
    LaunchedEffect(Unit) {
        specificationViewModel.fetchStorageLocations()
    }

    // Reset all fields and pricing state when sheet closes
    LaunchedEffect(sheetState.isVisible) {
        if (!sheetState.isVisible) {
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
            specificationViewModel.clearProducts()
        }
    }

    // Reset dependent filters when parent changes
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

    // Fetch products when storage location is selected
    LaunchedEffect(selectedStorageLocation?.id) {
        val storageLocationId = selectedStorageLocation?.id
        if (storageLocationId != null) {
            specificationViewModel.clearProducts()
            specificationViewModel.fetchProductsByStorageLocation(
                storageLocationId = storageLocationId,
                showActiveOnly = false
            )
        } else {
            specificationViewModel.clearProducts()
        }
    }

    val filterSelections = remember(selectedBrand, selectedModel, selectedCapacity, selectedColor) {
        ProductFilterSelections(
            brand = selectedBrand,
            model = selectedModel,
            capacity = selectedCapacity,
            color = selectedColor
        )
    }
    val tableData = remember(productsState, filterSelections) {
        specificationViewModel.computeProductTableData(
            filteredProducts = productsState,
            filterSelections = filterSelections
        )
    }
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .onGloballyPositioned { coordinates ->
                    rootPosition = coordinates.positionInRoot()
                },
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header (fixed across steps)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add Product to Sale",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Content area with slide transitions
            AnimatedContent(
                    targetState = currentStep,
                    modifier = Modifier.fillMaxWidth(),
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
                            // Step 0: Product selection (Storage + Available Devices) - same as Windows
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.95f),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(20.dp)
                                ) {
                                    SearchableDropdownField(
                                        items = storageLocations,
                                        selectedItem = selectedStorageLocation,
                                        onItemSelected = { item ->
                                            selectedStorageLocation = item
                                        },
                                        onAddNew = null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { coordinates ->
                                                storageLocationFieldPosition = coordinates.positionInRoot()
                                                storageLocationFieldHeight = with(density) {
                                                    coordinates.size.height.toDp()
                                                }
                                                storageLocationFieldWidth = with(density) {
                                                    coordinates.size.width.toDp()
                                                }
                                            },
                                        rootPosition = rootPosition,
                                        isDarkTheme = isDarkTheme,
                                        placeholder = "Choose storage location",
                                        label = "Storage Location",
                                        helperText = "Select storage location to view devices",
                                        required = false,
                                        getItemDisplayName = { it.name },
                                        getItemId = { it.id },
                                        getItemType = null,
                                        showRolePill = false,
                                        externalExpanded = storageLocationExpanded,
                                        onExpandedChange = { storageLocationExpanded = it },
                                        enabled = !storageLocationsLoading,
                                        isLoading = storageLocationsLoading
                                    )
                                    
                                    // Available Devices (when storage selected) - same as Windows
                                    if (selectedStorageLocation != null) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Available Devices",
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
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
                                                            modifier = Modifier.padding(
                                                                horizontal = 12.dp,
                                                                vertical = 6.dp
                                                            )
                                                        )
                                                    }
                                                }
                                            }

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
                                                            text = "Device",
                                                            modifier = Modifier.weight(1.8f).widthIn(min = 64.dp),
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF666666)
                                                        )
                                                    }

                                                    Spacer(modifier = Modifier.height(12.dp))

                                                    if (maxRows == 0 || productsState.isEmpty()) {
                                                        Text(
                                                            text = "No devices available",
                                                            fontSize = 14.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(vertical = 16.dp)
                                                        )
                                                    } else {
                                                        LazyColumn(
                                                            modifier = Modifier.height(350.dp),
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
                                                                    // Brand
                                                                    val isBrandSelected = brand != null && selectedBrand == brand
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .clickable(
                                                                                enabled = brand != null,
                                                                                indication = null,
                                                                                interactionSource = remember { MutableInteractionSource() }
                                                                            ) {
                                                                                selectedBrand = if (selectedBrand == brand) null else brand
                                                                                selectedModel = null
                                                                                selectedCapacity = null
                                                                                selectedColor = null
                                                                            }
                                                                            .then(
                                                                                if (isBrandSelected) Modifier
                                                                                    .background(
                                                                                        Color(0xFF9C27B0),
                                                                                        RoundedCornerShape(6.dp)
                                                                                    )
                                                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                                                                else Modifier.padding(horizontal = 4.dp)
                                                                            ),
                                                                        contentAlignment = Alignment.CenterStart
                                                                    ) {
                                                                        Text(
                                                                            text = brand.orEmpty(),
                                                                            fontSize = 12.sp,
                                                                            fontWeight = if (isBrandSelected) FontWeight.Medium else FontWeight.Normal,
                                                                            color = if (isBrandSelected) Color.White else Color.Black,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                    }
                                                                    // Model
                                                                    val isModelSelected = model != null && selectedModel == model
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .clickable(
                                                                                enabled = model != null,
                                                                                indication = null,
                                                                                interactionSource = remember { MutableInteractionSource() }
                                                                            ) {
                                                                                selectedModel = if (selectedModel == model) null else model
                                                                                selectedCapacity = null
                                                                                selectedColor = null
                                                                            }
                                                                            .then(
                                                                                if (isModelSelected) Modifier
                                                                                    .background(
                                                                                        Color(0xFFFF9800),
                                                                                        RoundedCornerShape(6.dp)
                                                                                    )
                                                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                                                                else Modifier.padding(horizontal = 4.dp)
                                                                            ),
                                                                        contentAlignment = Alignment.CenterStart
                                                                    ) {
                                                                        Text(
                                                                            text = model.orEmpty(),
                                                                            fontSize = 12.sp,
                                                                            fontWeight = if (isModelSelected) FontWeight.Medium else FontWeight.Normal,
                                                                            color = if (isModelSelected) Color.White else Color.Black,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                    }
                                                                    // Capacity
                                                                    val isCapacitySelected = capacity != null && selectedCapacity == capacity
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .clickable(
                                                                                enabled = capacity != null,
                                                                                indication = null,
                                                                                interactionSource = remember { MutableInteractionSource() }
                                                                            ) {
                                                                                selectedCapacity = if (selectedCapacity == capacity) null else capacity
                                                                                selectedColor = null
                                                                            }
                                                                            .then(
                                                                                if (isCapacitySelected) Modifier
                                                                                    .background(
                                                                                        Color(0xFF2196F3),
                                                                                        RoundedCornerShape(6.dp)
                                                                                    )
                                                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                                                                else Modifier.padding(horizontal = 4.dp)
                                                                            ),
                                                                        contentAlignment = Alignment.CenterStart
                                                                    ) {
                                                                        Text(
                                                                            text = capacity.orEmpty(),
                                                                            fontSize = 12.sp,
                                                                            fontWeight = if (isCapacitySelected) FontWeight.Medium else FontWeight.Normal,
                                                                            color = if (isCapacitySelected) Color.White else Color.Black,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                    }
                                                                    // Color
                                                                    val isColorSelected = color != null && selectedColor == color
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .clickable(
                                                                                enabled = color != null,
                                                                                indication = null,
                                                                                interactionSource = remember { MutableInteractionSource() }
                                                                            ) {
                                                                                selectedColor = if (selectedColor == color) null else color
                                                                            }
                                                                            .then(
                                                                                if (isColorSelected) Modifier
                                                                                    .background(
                                                                                        Color(0xFF4CAF50),
                                                                                        RoundedCornerShape(6.dp)
                                                                                    )
                                                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                                                                else Modifier.padding(horizontal = 4.dp)
                                                                            ),
                                                                        contentAlignment = Alignment.CenterStart
                                                                    ) {
                                                                        Text(
                                                                            text = color.orEmpty(),
                                                                            fontSize = 12.sp,
                                                                            fontWeight = if (isColorSelected) FontWeight.Medium else FontWeight.Normal,
                                                                            color = if (isColorSelected) Color.White else Color.Black,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                    }
                                                                    // Device
                                                                    val isDeviceSelected = device != null && device in selectedDevices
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
                                                                                    if (wasSelected) {
                                                                                        allSelectedProducts = allSelectedProducts.filter { p ->
                                                                                            "${p.IMEI} ${p.carrierName}".trim() != device
                                                                                        }
                                                                                    } else {
                                                                                        val productToAdd = productsState.find { p ->
                                                                                            "${p.IMEI} ${p.carrierName}".trim() == device
                                                                                        }
                                                                                        if (productToAdd != null && !allSelectedProducts.any { it.id == productToAdd.id }) {
                                                                                            allSelectedProducts = allSelectedProducts + productToAdd
                                                                                        }
                                                                                    }
                                                                                }
                                                                            }
                                                                            .then(
                                                                                if (isDeviceSelected) Modifier
                                                                                    .background(
                                                                                        Color(0xFF2196F3),
                                                                                        RoundedCornerShape(6.dp)
                                                                                    )
                                                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                                                                else Modifier.padding(horizontal = 4.dp)
                                                                            ),
                                                                        contentAlignment = Alignment.CenterStart
                                                                    ) {
                                                                        Row(
                                                                            modifier = Modifier.fillMaxWidth(),
                                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                                            verticalAlignment = Alignment.CenterVertically
                                                                        ) {
                                                                            Column {
                                                                                val parts = (device.orEmpty()).split(" ", limit = 2)
                                                                                Text(
                                                                                    text = parts.getOrNull(0) ?: "",
                                                                                    fontSize = 12.sp,
                                                                                    fontWeight = if (isDeviceSelected) FontWeight.Medium else FontWeight.Normal,
                                                                                    color = if (isDeviceSelected) Color.White else Color.Black,
                                                                                    maxLines = 1,
                                                                                    overflow = TextOverflow.Ellipsis
                                                                                )
                                                                                if (parts.size > 1) {
                                                                                    Text(
                                                                                        text = parts[1],
                                                                                        fontSize = 11.sp,
                                                                                        color = if (isDeviceSelected) Color.White.copy(alpha = 0.9f) else Color(0xFF666666),
                                                                                        maxLines = 1,
                                                                                        overflow = TextOverflow.Ellipsis
                                                                                    )
                                                                                }
                                                                            }
                                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                                if (!(price.orEmpty()).isEmpty()) {
                                                                                    Text(
                                                                                        text = price.orEmpty(),
                                                                                        fontSize = 12.sp,
                                                                                        color = if (isDeviceSelected) Color.White else Color.Black
                                                                                    )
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
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) {
                                        Text(text = "Cancel")
                                    }
                                    Button(
                                        onClick = {
                                            if (selectedStorageLocation != null && allSelectedProducts.isNotEmpty()) {
                                                currentStep = 1
                                            }
                                        },
                                        enabled = selectedStorageLocation != null && allSelectedProducts.isNotEmpty(),
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF1976D2),
                                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    ) {
                                        Text(
                                            text = "Next",
                                            color = if (selectedStorageLocation != null && allSelectedProducts.isNotEmpty()) Color.White
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        1 -> {
                            // Step 1: Set selling prices - same as Windows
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

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
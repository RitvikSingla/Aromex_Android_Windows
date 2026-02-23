package com.humblecoders.aromex_android_windows.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humblecoders.aromex_android_windows.ui.theme.AromexColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import com.humblecoders.aromex_android_windows.ui.theme.getAromexSuccessColor
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SalesViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.HomeViewModel
import com.humblecoders.aromex_android_windows.domain.model.Entity
import com.humblecoders.aromex_android_windows.domain.model.EntityType
import com.humblecoders.aromex_android_windows.domain.model.Product
import com.humblecoders.aromex_android_windows.domain.model.StorageLocation
import androidx.compose.runtime.collectAsState
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WindowsSalesScreen(
    viewModel: SalesViewModel,
    homeViewModel: HomeViewModel,
    isDarkTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    
    // Order number state
    var orderNumber by remember { mutableStateOf("") }
    var isOrderNumberLoading by remember { mutableStateOf(true) }
    
    // Initialize date with current date
    val currentDate = LocalDate.now()
    val dateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    var date by remember { mutableStateOf(currentDate.format(dateFormatter)) }
    
    // Calendar popup state - initialize with current date
    var calendarExpanded by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(currentDate) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(currentDate)) }
    
    // Date field position tracking
    var dateFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var dateFieldHeight by remember { mutableStateOf(0.dp) }
    var rootPosition by remember { mutableStateOf(Offset.Zero) }
    
    // Customer dropdown state
    var customerExpanded by remember { mutableStateOf(false) }
    var selectedCustomer by remember { mutableStateOf<Entity?>(null) }
    var customerSearchQuery by remember { mutableStateOf("") }
    
    // Get entities from viewmodel (using shared EntityRepository)
    val entities by viewModel.entities.collectAsState()
    
    // Start listening when Sales screen is opened (ensures entities are loaded)
    LaunchedEffect(Unit) {
        com.humblecoders.aromex_android_windows.data.repository.FirestoreEntityRepository.startListening()
    }
    
    // Add Entity Dialog state
    var showAddEntityDialog by remember { mutableStateOf(false) }
    var addEntityInitialName by remember { mutableStateOf("") }
    var addEntityInitialType by remember { mutableStateOf<EntityType?>(null) }
    
    // Add Product to Sale Dialog state
    var showAddProductToSaleDialog by remember { mutableStateOf(false) }
    var showSetPricesDialog by remember { mutableStateOf(false) }
    var selectedStorageLocationForPricing by remember { mutableStateOf<StorageLocation?>(null) }
    var selectedProductsForPricing by remember { mutableStateOf<List<Product>>(emptyList()) }
    
    // Track newly created entity to auto-select it
    var pendingEntitySelection by remember { mutableStateOf<Pair<String, EntityType>?>(null) }
    
    // Track if we're currently typing to prevent position updates during typing
    var isTyping by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    
    // Customer field position tracking
    var customerFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var customerFieldHeight by remember { mutableStateOf(0.dp) }
    var customerFieldWidth by remember { mutableStateOf(0.dp) }
    
    // Auto-select newly created entity when it appears in the list
    LaunchedEffect(entities, pendingEntitySelection) {
        val pending = pendingEntitySelection
        if (pending != null) {
            val (entityName, entityType) = pending
            // Find the entity that matches the name and type
            val newEntity = entities.find { it.name == entityName && it.type == entityType }
            if (newEntity != null) {
                selectedCustomer = newEntity
                customerSearchQuery = newEntity.name
                pendingEntitySelection = null
            }
        }
    }
    
    // Fetch order number when screen opens
    LaunchedEffect(Unit) {
        isOrderNumberLoading = true
        val nextOrderNumber = viewModel.getNextOrderNumber()
        orderNumber = nextOrderNumber
        isOrderNumberLoading = false
    }

    // Stable scroll state
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                rootPosition = coordinates.positionInRoot()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp)
                .verticalScroll(scrollState)
        ) {
            // Header with Title and Icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 32.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Sales",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Form Card with White Background
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite()
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        // Labels Row - All labels on the same line
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Order Number Label
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Order number",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = " *",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = getAromexSuccessColor(),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            // Date Label
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Date",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = " *",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD32F2F)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = getAromexSuccessColor(),
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Customer Label
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Customer",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = " *",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD32F2F)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Input Fields Row - All inputs on the same line - Fixed height container
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Order Number Field
                                OutlinedTextField(
                                    value = orderNumber,
                                    onValueChange = { orderNumber = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp),
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                    shape = RoundedCornerShape(10.dp),
                                    trailingIcon = {
                                        if (isOrderNumberLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                        unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                        focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                        unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                        cursorColor = if (isDarkTheme) Color.White else Color.Black
                                    )
                                )

                                // Date Field
                                OutlinedTextField(
                                    value = date,
                                    onValueChange = { date = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .onGloballyPositioned { coordinates ->
                                            dateFieldPosition = coordinates.positionInRoot()
                                            dateFieldHeight = with(density) { coordinates.size.height.toDp() }
                                        },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                    shape = RoundedCornerShape(10.dp),
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = "Select date",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) { calendarExpanded = !calendarExpanded }
                                                .pointerHoverIcon(PointerIcon.Hand)
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                        unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                        focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                        unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                        cursorColor = if (isDarkTheme) Color.White else Color.Black
                                    )
                                )

                                // Customer Field
                                val selected = selectedCustomer // Store in local variable for smart cast
                                // Display selected customer name when selected, otherwise show search query
                                val displayValue = if (selected != null && !customerExpanded) {
                                    selected.name
                                } else {
                                    customerSearchQuery
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .onGloballyPositioned { coordinates ->
                                            if (!isTyping || customerExpanded) {
                                                customerFieldPosition = coordinates.positionInRoot()
                                                customerFieldHeight = with(density) { coordinates.size.height.toDp() }
                                                customerFieldWidth = with(density) { coordinates.size.width.toDp() }
                                            }
                                        }
                                ) {
                                    OutlinedTextField(
                                        value = displayValue,
                                        onValueChange = { newValue: String ->
                                            isTyping = true
                                            customerSearchQuery = newValue
                                            // Clear selection if user types something different
                                            if (selected != null && newValue != selected.name) {
                                                selectedCustomer = null
                                            }
                                            customerExpanded = true
                                            // Reset typing flag after a delay
                                            scope.launch {
                                                delay(300)
                                                isTyping = false
                                            }
                                        },
                                        placeholder = {
                                            if (selected == null) {
                                                Text(
                                                    text = "Search customer...",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 14.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { focusState: FocusState ->
                                                // Open dropdown when field gains focus (clicked)
                                                if (focusState.isFocused && !customerExpanded) {
                                                    customerExpanded = true
                                                }
                                            },
                                        singleLine = true,
                                        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                        shape = RoundedCornerShape(10.dp),
                                        // Use leadingIcon as spacer when selected
                                        leadingIcon = if (selected != null) {
                                            {
                                                Box(modifier = Modifier.width(105.dp))
                                            }
                                        } else null,
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { customerExpanded = !customerExpanded },
                                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                                            ) {
                                                Icon(
                                                    imageVector = if (customerExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                                    contentDescription = if (customerExpanded) "Hide" else "Show"
                                                )
                                            }
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                            focusedBorderColor = AromexColors.TextGrey(),
                                            unfocusedBorderColor = AromexColors.TextGrey(),
                                            focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                            unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            cursorColor = if (isDarkTheme) Color.White else Color.Black
                                        )
                                    )
                                    // Overlay content matching dropdown layout exactly - only show when customer is selected
                                    if (selected != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .align(Alignment.Center)
                                                .padding(start = 16.dp, end = 48.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Role pill - exactly matching dropdown
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = when (selected.type) {
                                                    EntityType.CUSTOMER -> Color(0xFF2196F3).copy(alpha = 0.2f)
                                                    EntityType.SUPPLIER -> Color(0xFF4CAF50).copy(alpha = 0.2f)
                                                    EntityType.MIDDLEMAN -> Color(0xFFFF9800).copy(alpha = 0.2f)
                                                },
                                                modifier = Modifier
                                                    .width(85.dp)
                                                    .height(24.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = when (selected.type) {
                                                            EntityType.CUSTOMER -> "Customer"
                                                            EntityType.SUPPLIER -> "Supplier"
                                                            EntityType.MIDDLEMAN -> "Middleman"
                                                        },
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = when (selected.type) {
                                                            EntityType.CUSTOMER -> Color(0xFF1976D2)
                                                            EntityType.SUPPLIER -> Color(0xFF388E3C)
                                                            EntityType.MIDDLEMAN -> Color(0xFFF57C00)
                                                        },
                                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            // Customer name text
                                            Text(
                                                text = selected.name,
                                                fontSize = 14.sp,
                                                color = if (isDarkTheme) Color.White else Color.Black,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Helper Texts Row - All helper texts on the same line
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "Auto-generated order number",
                                fontSize = 12.sp,
                                color = if (isDarkTheme) Color(0xFFB0B0B0) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "The date when this sale was made",
                                fontSize = 12.sp,
                                color = if (isDarkTheme) Color(0xFFB0B0B0) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Select a customer for this sale",
                                fontSize = 12.sp,
                                color = if (isDarkTheme) Color(0xFFB0B0B0) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Add Product Button (Dark Blue)
                Button(
                    onClick = { showAddProductToSaleDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .pointerHoverIcon(PointerIcon.Hand),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1976D2) // Dark blue color
                    ),
                    shape = RoundedCornerShape(12.dp),
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add Product",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Add Service Button (Orange-brown)
                Button(
                    onClick = { /* No functionality */ },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .pointerHoverIcon(PointerIcon.Hand),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD2691E) // Orange-brown color
                    ),
                    shape = RoundedCornerShape(12.dp),
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add Service",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        
        // Calendar Popup - Outside the Column so it can overflow and overlap
        AnimatedVisibility(
            visible = calendarExpanded,
            enter = fadeIn(tween(200)) + scaleIn(
                initialScale = 0.8f,
                animationSpec = tween(300)
            ) + slideInVertically(
                initialOffsetY = { -it / 4 },
                animationSpec = tween(300)
            ),
            exit = fadeOut(tween(200)) + scaleOut(
                targetScale = 0.8f,
                animationSpec = tween(300)
            ) + slideOutVertically(
                targetOffsetY = { -it / 4 },
                animationSpec = tween(300)
            )
        ) {
            // Calendar positioned below the date field
            Box(
                modifier = Modifier
                    .offset(
                        x = with(density) { (dateFieldPosition.x - rootPosition.x).toDp() },
                        y = with(density) { (dateFieldPosition.y - rootPosition.y).toDp() } + dateFieldHeight
                    )
                    .zIndex(1000f)
            ) {
                CalendarPopup(
                    selectedDate = selectedDate,
                    currentMonth = currentMonth,
                    onDateSelected = { dateSelected: LocalDate ->
                        selectedDate = dateSelected
                        val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
                        date = dateSelected.format(formatter)
                        calendarExpanded = false
                    },
                    onMonthChange = { newMonth: YearMonth ->
                        currentMonth = newMonth
                    },
                    onDismiss = { calendarExpanded = false },
                    isDarkTheme = isDarkTheme,
                    maxDate = LocalDate.now(), // Prevent selecting future dates
                    showCloseButton = true // Windows shows close button
                )
            }
        }
        
        // Customer Dropdown - Using reusable composable
        SearchableDropdown(
            items = entities,
            selectedItem = selectedCustomer,
            searchQuery = customerSearchQuery,
            expanded = customerExpanded,
            onItemSelected = { entity ->
                selectedCustomer = entity
                customerSearchQuery = entity.name
                customerExpanded = false
            },
            onSearchQueryChange = { newValue ->
                customerSearchQuery = newValue
                if (selectedCustomer != null && newValue != selectedCustomer?.name) {
                    selectedCustomer = null
                }
            },
            onExpandedChange = { expanded ->
                customerExpanded = expanded
            },
            onAddNew = { searchQuery, _ ->
                addEntityInitialName = searchQuery
                addEntityInitialType = EntityType.CUSTOMER
                showAddEntityDialog = true
                customerExpanded = false
                // Note: Entity selection happens after dialog saves
            },
            fieldPosition = customerFieldPosition,
            fieldHeight = customerFieldHeight,
            fieldWidth = customerFieldWidth,
            rootPosition = rootPosition,
            density = density,
            isDarkTheme = isDarkTheme,
            typeFilter = EntityType.CUSTOMER,
            placeholder = "Search customer...",
            getItemDisplayName = { it.name },
            getItemId = { it.id },
            getItemType = { it.type },
            showRolePill = true
        )
        
        // Add Entity Dialog
        if (showAddEntityDialog) {
            AddEntityDialog(
                onDismiss = {
                    showAddEntityDialog = false
                    addEntityInitialName = ""
                    addEntityInitialType = null
                },
                onSave = { entity ->
                    homeViewModel.addEntity(entity)
                    // Store entity info to auto-select when it appears in the list
                    pendingEntitySelection = Pair(entity.name, entity.type)
                    showAddEntityDialog = false
                    addEntityInitialName = ""
                    addEntityInitialType = null
                },
                viewModel = homeViewModel,
                isDarkTheme = isDarkTheme,
                initialName = addEntityInitialName,
                initialType = addEntityInitialType
            )
        }
        
        // Add Product to Sale Card
        AddProductToSaleCard(
            showCard = showAddProductToSaleDialog,
            onDismiss = { showAddProductToSaleDialog = false },
            onNext = { storageLocation, products ->
                selectedStorageLocationForPricing = storageLocation
                selectedProductsForPricing = products
                showAddProductToSaleDialog = false
                showSetPricesDialog = true
            },
            specificationViewModel = viewModel.specificationViewModel,
            isDarkTheme = isDarkTheme
        )
        
        // Set Selling Prices Card
        if (selectedStorageLocationForPricing != null) {
            SetSellingPricesCard(
                showCard = showSetPricesDialog,
                onDismiss = { 
                    showSetPricesDialog = false
                    selectedStorageLocationForPricing = null
                    selectedProductsForPricing = emptyList()
                    viewModel.resetPricingState()
                },
                onPrevious = {
                    showSetPricesDialog = false
                    showAddProductToSaleDialog = true
                },
                onAddProducts = { productPricings ->
                    // TODO: Add products to sale with pricing
                    showSetPricesDialog = false
                    selectedStorageLocationForPricing = null
                    selectedProductsForPricing = emptyList()
                },
                storageLocation = selectedStorageLocationForPricing!!,
                selectedProducts = selectedProductsForPricing,
                salesViewModel = viewModel,
                isDarkTheme = isDarkTheme
            )
        }
    }
}


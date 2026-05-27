package com.humblecoders.aromex_android_windows.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humblecoders.aromex_android_windows.ui.theme.AromexColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SalesViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.HomeViewModel
import com.humblecoders.aromex_android_windows.domain.model.Entity
import com.humblecoders.aromex_android_windows.domain.model.EntityType
import androidx.compose.runtime.collectAsState
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.runtime.saveable.Saver
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material.icons.Icons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// Custom savers for LocalDate and YearMonth
@RequiresApi(Build.VERSION_CODES.O)
private val LocalDateSaver = Saver<LocalDate, String>(
    save = { it.toString() },
    restore = { LocalDate.parse(it) }
)

@RequiresApi(Build.VERSION_CODES.O)
private val YearMonthSaver = Saver<YearMonth, String>(
    save = { it.toString() },
    restore = {
        // Parse manually for API level 24 compatibility
        val parts = it.split("-")
        if (parts.size == 2) {
            YearMonth.of(parts[0].toInt(), parts[1].toInt())
        } else {
            // Fallback to current month if parsing fails
            YearMonth.now()
        }
    }
)

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AndroidSalesScreen(
    viewModel: SalesViewModel,
    homeViewModel: HomeViewModel,
    onMenuClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDarkTheme = isSystemInDarkTheme()
    val density = LocalDensity.current
    
    // Order number state
    var orderNumber by rememberSaveable { mutableStateOf("") }
    var isOrderNumberLoading by rememberSaveable { mutableStateOf(true) }
    
    // Initialize date with current date
    val currentDate = LocalDate.now()
    val dateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    var date by rememberSaveable { mutableStateOf(currentDate.format(dateFormatter)) }
    
    // Calendar popup state - initialize with current date
    var calendarExpanded by rememberSaveable { mutableStateOf(false) }
    var selectedDate by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(currentDate) }
    var currentMonth by rememberSaveable(stateSaver = YearMonthSaver) { mutableStateOf(YearMonth.from(currentDate)) }
    
    // Date field position tracking
    var dateFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var dateFieldHeight by remember { mutableStateOf(0.dp) }
    var rootPosition by remember { mutableStateOf(Offset.Zero) }
    
    // Customer dropdown state
    var customerExpanded by rememberSaveable { mutableStateOf(false) }
    var customerSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCustomer by rememberSaveable { mutableStateOf<Entity?>(null) }
    var isTyping by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    
    // Get entities from viewmodel (using shared EntityRepository)
    val entities by viewModel.entities.collectAsState()
    
    // Start listening when Sales screen is opened (ensures entities are loaded)
    LaunchedEffect(Unit) {
        com.humblecoders.aromex_android_windows.data.repository.FirestoreEntityRepository.startListening()
    }
    
    // Add Entity Dialog state
    var showAddEntityDialog by rememberSaveable { mutableStateOf(false) }
    var addEntityInitialName by rememberSaveable { mutableStateOf("") }
    var addEntityInitialType by rememberSaveable { mutableStateOf<EntityType?>(null) }
    
    // Add Product to Sale Sheet state
    var showAddProductToSaleSheet by rememberSaveable { mutableStateOf(false) }
    
    // Track newly created entity to auto-select it
    var pendingEntitySelection by remember { mutableStateOf<Pair<String, EntityType>?>(null) }
    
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
        ) {
        // Top Bar with Menu, Title, and Profile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Sales",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(onClick = { /* Profile action - no logic */ }) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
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
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Order Number Section
                        Column {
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
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = orderNumber,
                                onValueChange = { orderNumber = it },
                                modifier = Modifier.fillMaxWidth(),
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
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    cursorColor = if (isDarkTheme) Color.White else Color.Black
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Auto-generated order number",
                                fontSize = 12.sp,
                                color = if (isDarkTheme) Color(0xFFB0B0B0) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Date Section
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = date,
                                onValueChange = { date = it },
                                modifier = Modifier
                                    .fillMaxWidth()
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
                                        modifier = Modifier.clickable { calendarExpanded = !calendarExpanded }
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    cursorColor = if (isDarkTheme) Color.White else Color.Black
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "The date when this sale was made",
                                fontSize = 12.sp,
                                color = if (isDarkTheme) Color(0xFFB0B0B0) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Customer Section - field only; dropdown rendered outside scroll at Box level
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            val selected = selectedCustomer
                            val displayValue = if (selected != null && !customerExpanded) {
                                selected.name
                            } else {
                                customerSearchQuery
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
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
                                        if (selected != null && newValue != selected.name) {
                                            selectedCustomer = null
                                        }
                                        customerExpanded = true
                                        scope.launch {
                                            delay(300)
                                            isTyping = false
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { focusState: FocusState ->
                                            if (focusState.isFocused && !customerExpanded) {
                                                customerExpanded = true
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
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                    shape = RoundedCornerShape(10.dp),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { customerExpanded = !customerExpanded }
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
                                        focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                        unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                        cursorColor = if (isDarkTheme) Color.White else Color.Black
                                    )
                                )
                                if (selected != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.CenterStart)
                                            .padding(start = 16.dp, end = 48.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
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
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Select a customer for this sale",
                                fontSize = 12.sp,
                                color = if (isDarkTheme) Color(0xFFB0B0B0) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons - Side by side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Add Product Button (Dark Blue)
                Button(
                    onClick = { showAddProductToSaleSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1976D2) // Dark blue color
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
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
                }

                // Add Service Button (Orange-brown)
                Button(
                    onClick = { /* No functionality */ },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD2691E) // Orange-brown color
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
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
                    showCloseButton = false // Android doesn't show close button
                )
            }
        }
        
        // Customer Dropdown - Outside the scroll so it can overflow and show entries (same as Windows)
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
            onExpandedChange = { customerExpanded = it },
            onAddNew = { searchQuery, _ ->
                addEntityInitialName = searchQuery
                addEntityInitialType = EntityType.CUSTOMER
                showAddEntityDialog = true
                customerExpanded = false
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
            AddEntitySheet(
                onDismiss = { 
                    showAddEntityDialog = false
                    addEntityInitialName = ""
                    addEntityInitialType = null
                },
                onSave = { entity ->
                    homeViewModel.addEntity(entity)
                    // Track the newly created entity to auto-select it
                    pendingEntitySelection = Pair(entity.name, entity.type)
                    showAddEntityDialog = false
                    addEntityInitialName = ""
                    addEntityInitialType = null
                },
                viewModel = homeViewModel,
                initialName = addEntityInitialName,
                initialType = addEntityInitialType
            )
        }
        
        // Add Product to Sale Sheet (same flow as Windows: step 0 = Storage+Devices, step 1 = Set prices)
        if (showAddProductToSaleSheet) {
            AddProductToSaleSheet(
                onDismiss = {
                    viewModel.resetPricingState()
                    showAddProductToSaleSheet = false
                },
                onAddProducts = { productPricings ->
                    // TODO: Add products to sale with pricing
                    showAddProductToSaleSheet = false
                },
                specificationViewModel = viewModel.specificationViewModel,
                salesViewModel = viewModel,
                isDarkTheme = isDarkTheme
            )
        }
    }
}


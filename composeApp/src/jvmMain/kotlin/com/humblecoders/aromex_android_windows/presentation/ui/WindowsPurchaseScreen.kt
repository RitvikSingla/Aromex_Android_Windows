package com.humblecoders.aromex_android_windows.presentation.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.humblecoders.aromex_android_windows.ui.theme.AromexColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import com.humblecoders.aromex_android_windows.ui.theme.getAromexSuccessColor
import com.humblecoders.aromex_android_windows.presentation.viewmodel.PurchaseViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.HomeViewModel
import com.humblecoders.aromex_android_windows.domain.model.Entity
import com.humblecoders.aromex_android_windows.domain.model.EntityType
import androidx.compose.runtime.collectAsState
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale


@Suppress("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WindowsPurchaseScreen(
    viewModel: PurchaseViewModel,
    homeViewModel: HomeViewModel,
    isDarkTheme: Boolean = false,
    onPaymentConfirmed: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var orderNumber by remember { mutableStateOf("") }
    var isOrderNumberLoading by remember { mutableStateOf(true) }
    
    // Initialize date with current date
    val currentDate = LocalDate.now()
    val dateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    var date by remember { mutableStateOf(currentDate.format(dateFormatter)) }
    var supplierExpanded by remember { mutableStateOf(false) }
    var selectedSupplier by remember { mutableStateOf<Entity?>(null) }
    var supplierSearchQuery by remember { mutableStateOf("") }
    
    // Get entities from viewmodel (using shared EntityRepository)
    val entities by viewModel.entities.collectAsState()
    
    // Calendar popup state - initialize with current date
    var calendarExpanded by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(currentDate) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(currentDate)) }
    
    // Date field position tracking
    var dateFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var dateFieldHeight by remember { mutableStateOf(0.dp) }
    var rootPosition by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    
    // Supplier field position tracking
    var supplierFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var textFieldHeight by remember { mutableStateOf(0.dp) }
    var supplierFieldWidth by remember { mutableStateOf(0.dp) }
    
    // Stable scroll state to prevent layout shifts
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    
    // Track if we're currently typing to prevent position updates during typing
    var isTyping by remember { mutableStateOf(false) }
    
    // Add Product Dialog state
    var showAddProductDialog by remember { mutableStateOf(false) }
    var editingProductIndex by remember { mutableStateOf<Int?>(null) }
    
    // Track if we're saving a product (to show confirmation dialog)
    var isSavingProduct by remember { mutableStateOf(false) }
    
    // Track added products for display in table
    var addedProducts by remember { mutableStateOf<List<com.humblecoders.aromex_android_windows.domain.model.Product>>(emptyList()) }
    
    // Payment Options state
    var cashAmount by remember { mutableStateOf("") }
    var bankTransferAmount by remember { mutableStateOf("") }
    var creditCardAmount by remember { mutableStateOf("") }
    
    // Order Summary state
    var gstPercent by remember { mutableStateOf("") }
    var pstPercent by remember { mutableStateOf("") }
    var adjustmentAmount by remember { mutableStateOf("") }
    var adjustmentType by remember { mutableStateOf("Discount") } // "Discount" or "Receive"
    var notes by remember { mutableStateOf("") }
    var middlemanPayment by remember { mutableStateOf(false) }
    
    // Middleman Payment state
    var selectedMiddleman by remember { mutableStateOf<Entity?>(null) }
    var middlemanSearchQuery by remember { mutableStateOf("") }
    var middlemanExpanded by remember { mutableStateOf(false) }
    var middlemanAmount by remember { mutableStateOf("") }
    var middlemanBalanceType by remember { mutableStateOf("Receive") } // "Give" or "Receive"
    var middlemanCashAmount by remember { mutableStateOf("") }
    var middlemanBankAmount by remember { mutableStateOf("") }
    var middlemanCardAmount by remember { mutableStateOf("") }
    var middlemanCreditAmount by remember { mutableStateOf("") }
    
    // Validation dialog state
    var showValidationDialog by remember { mutableStateOf(false) }
    var validationMissingFields by remember { mutableStateOf<List<String>>(emptyList()) }
    
    // Overpayment dialog state
    var showOverpaymentDialog by remember { mutableStateOf(false) }
    var previousTotalPayment by remember { mutableStateOf(0.0) }
    
    // Middleman overpayment dialog state
    var showMiddlemanOverpaymentDialog by remember { mutableStateOf(false) }
    var previousMiddlemanTotalPayment by remember { mutableStateOf(0.0) }
    
    // Payment confirmation state
    var isConfirmingPayment by remember { mutableStateOf(false) }
    var showPaymentSuccessDialog by remember { mutableStateOf(false) }
    var showPaymentErrorDialog by remember { mutableStateOf(false) }
    var paymentErrorMessage by remember { mutableStateOf("") }
    
    // Middleman field position tracking
    var middlemanFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var middlemanTextFieldHeight by remember { mutableStateOf(0.dp) }
    var middlemanTextFieldWidth by remember { mutableStateOf(0.dp) }
    
    // Collect account balance from homeViewModel
    val accountBalance by homeViewModel.accountBalance.collectAsState()
    
    // Collect product save states from specificationViewModel
    val isLoadingProduct by viewModel.specificationViewModel.isLoading.collectAsState()
    val productSuccessMessage by viewModel.specificationViewModel.successMessage.collectAsState()
    
    val isProductSaveSuccess = productSuccessMessage != null && 
        (productSuccessMessage!!.contains("Product added", ignoreCase = true) ||
         productSuccessMessage!!.contains("Product updated", ignoreCase = true))
    
    LaunchedEffect(productSuccessMessage, isLoadingProduct) {
        if (isSavingProduct && !isLoadingProduct && productSuccessMessage != null && !isProductSaveSuccess) {
            isSavingProduct = false
        }
    }
    
    LaunchedEffect(isProductSaveSuccess, isSavingProduct) {
        if (isProductSaveSuccess && isSavingProduct) {
            showAddProductDialog = false
            editingProductIndex = null
        }
    }
    
    // Monitor payment amounts and show overpayment dialog automatically
    LaunchedEffect(cashAmount, bankTransferAmount, creditCardAmount, addedProducts, gstPercent, pstPercent, adjustmentAmount, adjustmentType) {
        // Only check if there are products added
        if (addedProducts.isNotEmpty()) {
            val calculations = viewModel.calculatePurchaseTotals(
                products = addedProducts,
                gstPercent = gstPercent,
                pstPercent = pstPercent,
                adjustmentAmount = adjustmentAmount,
                adjustmentType = adjustmentType,
                cashAmount = cashAmount,
                bankAmount = bankTransferAmount,
                cardAmount = creditCardAmount
            )
            
            // Only show dialog if payment exceeds grand total AND payment is increasing (not decreasing/backspacing)
            val isPaymentIncreasing = viewModel.isPurchasePaymentIncreasing(
                currentTotalPayment = calculations.totalPayment,
                previousTotalPayment = previousTotalPayment
            )
            if (calculations.isOverpayment && isPaymentIncreasing) {
                showOverpaymentDialog = true
            }
            
            // Update previous total payment for next comparison
            previousTotalPayment = calculations.totalPayment
        } else {
            // Reset previous total when no products
            previousTotalPayment = 0.0
        }
    }
    
    // Calculate middleman payment using ViewModel
    // Credit is always auto-calculated, so isCreditManuallyEdited is always false
    val middlemanCalculations = viewModel.calculateMiddlemanPayment(
        totalAmount = middlemanAmount,
        cashAmount = middlemanCashAmount,
        bankAmount = middlemanBankAmount,
        cardAmount = middlemanCardAmount,
        creditAmount = middlemanCreditAmount,
        isCreditManuallyEdited = false
    )
    
    // Monitor middleman amount changes to auto-populate credit
    LaunchedEffect(middlemanAmount) {
        // Check if credit should be auto-populated using ViewModel
        if (viewModel.shouldAutoPopulateMiddlemanCredit(
            totalAmount = middlemanAmount,
            cashAmount = middlemanCashAmount,
            bankAmount = middlemanBankAmount,
            cardAmount = middlemanCardAmount
        )) {
            val autoCredit = viewModel.getAutoCalculatedCredit(
                totalAmount = middlemanAmount,
                cashAmount = middlemanCashAmount,
                bankAmount = middlemanBankAmount,
                cardAmount = middlemanCardAmount
            )
            middlemanCreditAmount = autoCredit
        } else if (middlemanAmount.isBlank() || middlemanAmount.toDoubleOrNull() == 0.0) {
            // Reset when amount is cleared
            middlemanCreditAmount = ""
            previousMiddlemanTotalPayment = 0.0
        }
    }
    
    // Monitor cash/bank/card changes to reduce credit automatically
    LaunchedEffect(middlemanCashAmount, middlemanBankAmount, middlemanCardAmount) {
        // Check if credit should be auto-updated using ViewModel
        if (viewModel.shouldAutoUpdateMiddlemanCredit(middlemanAmount)) {
            // Calculate remaining credit using ViewModel
            val autoCredit = viewModel.getAutoCalculatedCredit(
                totalAmount = middlemanAmount,
                cashAmount = middlemanCashAmount,
                bankAmount = middlemanBankAmount,
                cardAmount = middlemanCardAmount
            )
            middlemanCreditAmount = autoCredit
        }
    }
    
    // Clear card amount when switching to "Receive" mode
    LaunchedEffect(middlemanBalanceType) {
        if (middlemanBalanceType == "Receive") {
            middlemanCardAmount = ""
        }
    }
    
    // Monitor all payment amounts for overpayment detection
    LaunchedEffect(middlemanCalculations.totalPayment) {
        if (middlemanCalculations.totalAmount > 0) {
            // Check for overpayment (only if payment is increasing)
            val isPaymentIncreasing = viewModel.isMiddlemanPaymentIncreasing(
                currentTotalPayment = middlemanCalculations.totalPayment,
                previousTotalPayment = previousMiddlemanTotalPayment
            )
            if (middlemanCalculations.isOverpayment && isPaymentIncreasing) {
                showMiddlemanOverpaymentDialog = true
            }
            
            // Update previous total for next comparison
            previousMiddlemanTotalPayment = middlemanCalculations.totalPayment
        }
    }
    
    // Add Service Dialog state
    var showAddServiceDialog by remember { mutableStateOf(false) }
    var editingServiceIndex by remember { mutableStateOf<Int?>(null) }
    
    // Add Entity Dialog state
    var showAddEntityDialog by remember { mutableStateOf(false) }
    var addEntityInitialName by remember { mutableStateOf("") }
    var addEntityInitialType by remember { mutableStateOf<EntityType?>(null) }
    
    // Track newly created entity to auto-select it
    var pendingEntitySelection by remember { mutableStateOf<Pair<String, EntityType>?>(null) }
    
    // Initialize purchase screen data (entities and specifications)
    LaunchedEffect(Unit) {
        viewModel.specificationViewModel.initializePurchaseScreenData()
    }
    
    // Fetch order number when screen opens
    LaunchedEffect(Unit) {
        isOrderNumberLoading = true
        val nextOrderNumber = viewModel.getNextOrderNumber()
        orderNumber = nextOrderNumber
        isOrderNumberLoading = false
    }
    
    // Collect specification data from ViewModel
    val brands by viewModel.specificationViewModel.brands.collectAsState()
    val capacities by viewModel.specificationViewModel.capacities.collectAsState()
    val carriers by viewModel.specificationViewModel.carriers.collectAsState()
    val colors by viewModel.specificationViewModel.colors.collectAsState()
    val storageLocations by viewModel.specificationViewModel.storageLocations.collectAsState()
    val unitCosts by viewModel.specificationViewModel.unitCosts.collectAsState()
    
    // Auto-select newly created entity when it appears in the list
    LaunchedEffect(entities, pendingEntitySelection) {
        val pending = pendingEntitySelection
        if (pending != null) {
            val (entityName, entityType) = pending
            // Find the entity that matches the name and type
            val newEntity = entities.find { it.name == entityName && it.type == entityType }
            if (newEntity != null) {
                selectedSupplier = newEntity
                supplierSearchQuery = newEntity.name
                pendingEntitySelection = null
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                if (!isTyping) {
                    rootPosition = coordinates.positionInRoot()
                }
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
                text = "Purchase",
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

                    // Supplier Label
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Supplier",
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
                        onValueChange = { newValue -> orderNumber = newValue },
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
                        onValueChange = { newValue -> date = newValue },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .onGloballyPositioned { coordinates ->
                                if (calendarExpanded || !isTyping) {
                                    dateFieldPosition = coordinates.positionInRoot()
                                    dateFieldHeight = with(density) { coordinates.size.height.toDp() }
                                }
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

                    // Supplier Field
                    val selected = selectedSupplier // Store in local variable for smart cast
                    // Display selected supplier name when selected, otherwise show search query
                    val displayValue = if (selected != null && !supplierExpanded) {
                        selected.name
                    } else {
                        supplierSearchQuery
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .onGloballyPositioned { coordinates ->
                                if (!isTyping || supplierExpanded) {
                                    supplierFieldPosition = coordinates.positionInRoot()
                                    textFieldHeight = with(density) { coordinates.size.height.toDp() }
                                    supplierFieldWidth = with(density) { coordinates.size.width.toDp() }
                                }
                            }
                    ) {
                        OutlinedTextField(
                            value = displayValue,
                            onValueChange = { newValue: String ->
                                isTyping = true
                                supplierSearchQuery = newValue
                                // Clear selection if user types something different
                                if (selected != null && newValue != selected.name) {
                                    selectedSupplier = null
                                }
                                supplierExpanded = true
                                // Reset typing flag after a delay
                                scope.launch {
                                    delay(300)
                                    isTyping = false
                                }
                            },
                            placeholder = {
                                if (selected == null) {
                                    Text(
                                        text = "Search supplier...",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    // Open dropdown when field gains focus (clicked)
                                    if (focusState.isFocused && !supplierExpanded) {
                                        supplierExpanded = true
                                    }
                                },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                            shape = RoundedCornerShape(10.dp),
                            // Use leadingIcon as spacer when selected - needs to account for 16dp padding + 85dp pill + 8dp spacing
                            // Dropdown text starts at: 16dp + 85dp + 8dp = 109dp from field start
                            // Text field's leadingIcon area starts around 12dp, text starts after icon with ~8dp spacing
                            // So we need spacer: 109 - 12 - 8 = 89dp, but add extra to prevent overlap
                            leadingIcon = if (selected != null) {
                                {
                                    Box(modifier = Modifier.width(105.dp))
                                }
                            } else null,
                            trailingIcon = {
                                IconButton(
                                    onClick = { supplierExpanded = !supplierExpanded },
                                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                                ) {
                                    Icon(
                                        imageVector = if (supplierExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                        contentDescription = if (supplierExpanded) "Hide" else "Show"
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
                        // Overlay content matching dropdown layout exactly - only show when supplier is selected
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
                        text = "Custom order number (will not affect auto-increment)",
                        fontSize = 12.sp,
                        color = Color(0xFFFF9800),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "The date when this purchase was made",
                        fontSize = 12.sp,
                        color = if (isDarkTheme) Color(0xFFB0B0B0) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Select a supplier for this purchase",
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
            // Add Product Button
            Button(
                onClick = { showAddProductDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .pointerHoverIcon(PointerIcon.Hand),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AromexColors.AccentBlue()
                ),
                shape = RoundedCornerShape(12.dp),
                interactionSource = remember { MutableInteractionSource() }
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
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

            // Add Service Button
            Button(
                onClick = { showAddServiceDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .pointerHoverIcon(PointerIcon.Hand),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF9800) // Orange color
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
        
        // Product List Table - Only show when products are added
        if (addedProducts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(40.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite()
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // Table Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // # Column
                        Text(
                            text = "#",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(30.dp),
                            textAlign = TextAlign.Start
                        )
                        // Brand / Model Column
                        Text(
                            text = "Brand / Model",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1.5f),
                            textAlign = TextAlign.Start
                        )
                        // Capacity Column
                        Text(
                            text = "Capacity",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Start
                        )
                        // Color Column
                        Text(
                            text = "Color",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(0.8f),
                            textAlign = TextAlign.Start
                        )
                        // Carrier Column
                        Text(
                            text = "Carrier",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(0.8f),
                            textAlign = TextAlign.Start
                        )
                        // Status Column
                        Text(
                            text = "Status",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(0.8f),
                            textAlign = TextAlign.Start
                        )
                        // Storage Column
                        Text(
                            text = "Storage",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(0.8f),
                            textAlign = TextAlign.Start
                        )
                        // IMEI Column
                        Text(
                            text = "IMEI",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1.3f),
                            textAlign = TextAlign.Start
                        )
                        // Unit Cost Column
                        Text(
                            text = "Unit Cost",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1.3f),
                            textAlign = TextAlign.Start
                        )
                        // Actions Column
                        Text(
                            text = "Actions",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(80.dp),
                            textAlign = TextAlign.Start
                        )
                    }
                    
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                    
                    // Table Rows
                    addedProducts.forEachIndexed { index, product ->
                        // Check if this is a service (status is "Service" or modelName contains "Service")
                        val isService = product.status.equals("Service", ignoreCase = true) || 
                                       product.modelName.equals("Service", ignoreCase = true) ||
                                       product.modelName.equals("Service Item", ignoreCase = true)
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // # Column
                            Box(
                                modifier = Modifier.width(30.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Start
                                )
                            }
                            // Brand / Model Column
                            Column(
                                modifier = Modifier.weight(1.5f),
                                horizontalAlignment = Alignment.Start
                            ) {
                                if (isService) {
                                    // Service display: service name (bold) only
                                    Text(
                                        text = product.brandName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    // Regular product display
                                    Text(
                                        text = product.brandName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Start
                                    )
                                    Text(
                                        text = product.modelName,
                                        fontSize = 12.sp,
                                        color = if (isDarkTheme) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Start
                                    )
                                }
                            }
                            // Capacity Column
                            Text(
                                text = if (isService) "-" else "${product.capacity} ${product.capacityUnit}",
                                fontSize = 14.sp,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start
                            )
                            // Color Column
                            Text(
                                text = if (isService) "-" else product.colorName,
                                fontSize = 14.sp,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start
                            )
                            // Carrier Column
                            Text(
                                text = if (isService) "-" else product.carrierName,
                                fontSize = 14.sp,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start
                            )
                            // Status Column
                            Text(
                                text = if (isService) "-" else product.status,
                                fontSize = 14.sp,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start
                            )
                            // Storage Column
                            Text(
                                text = if (isService) "-" else product.storageLocation,
                                fontSize = 14.sp,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start
                            )
                            // IMEI Column
                            Text(
                                text = if (isService) "-" else product.IMEI,
                                fontSize = 14.sp,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1.3f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start
                            )
                            // Unit Cost Column
                            Text(
                                text = "$${String.format("%.2f", product.unitCost)}",
                                fontSize = 14.sp,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1.3f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start
                            )
                            // Actions Column
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.width(80.dp)
                            ) {
                                // Edit Button
                                IconButton(
                                    onClick = { 
                                        if (isService) {
                                            // Open service dialog for editing
                                            editingServiceIndex = index
                                            showAddServiceDialog = true
                                        } else {
                                            // Open product dialog for editing
                                            editingProductIndex = index
                                            showAddProductDialog = true
                                        }
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .pointerHoverIcon(PointerIcon.Hand)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit",
                                        tint = AromexColors.AccentBlue(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                // Delete Button
                                IconButton(
                                    onClick = { 
                                        addedProducts = addedProducts.filterIndexed { i, _ -> i != index }
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .pointerHoverIcon(PointerIcon.Hand)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        
                        if (index < addedProducts.size - 1) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }
            
            // Payment Options and Order Summary - Only show when products are added
            Spacer(modifier = Modifier.height(40.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Payment Options Section (Left)
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite()
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        // Header with blue background
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = AromexColors.PrimaryBlue(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Payment Options",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Complete your transaction",
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "TOTAL DUE",
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    val calculations = viewModel.calculatePurchaseTotals(
                                        products = addedProducts,
                                        gstPercent = gstPercent,
                                        pstPercent = pstPercent,
                                        adjustmentAmount = adjustmentAmount,
                                        adjustmentType = adjustmentType,
                                        cashAmount = cashAmount,
                                        bankAmount = bankTransferAmount,
                                        cardAmount = creditCardAmount
                                    )
                                    Text(
                                        text = "$${String.format("%.2f", calculations.grandTotal)}",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Payment Methods
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Cash
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = getAromexSuccessColor().copy(alpha = 0.2f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AttachMoney,
                                            contentDescription = null,
                                            tint = getAromexSuccessColor(),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Cash",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(100.dp)
                                )
                                OutlinedTextField(
                                    value = cashAmount,
                                    onValueChange = { cashAmount = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp),
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                        unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                        focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                        unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                                    )
                                )
                            }
                            
                            // Bank Transfer
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF2196F3).copy(alpha = 0.2f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalance,
                                            contentDescription = null,
                                            tint = Color(0xFF2196F3),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Bank Transfer",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(100.dp)
                                )
                                OutlinedTextField(
                                    value = bankTransferAmount,
                                    onValueChange = { bankTransferAmount = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp),
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                        unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                        focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                        unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                                    )
                                )
                            }
                            
                            // Credit Card
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF9C27B0).copy(alpha = 0.2f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.CreditCard,
                                            contentDescription = null,
                                            tint = Color(0xFF9C27B0),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Credit Card",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(100.dp)
                                )
                                OutlinedTextField(
                                    value = creditCardAmount,
                                    onValueChange = { creditCardAmount = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp),
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                        unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                        focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                        unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                                    )
                                )
                            }
                            
                            // Credit (Remaining)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Credit (Remaining)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(100.dp)
                                )
                                val calculations = viewModel.calculatePurchaseTotals(
                                    products = addedProducts,
                                    gstPercent = gstPercent,
                                    pstPercent = pstPercent,
                                    adjustmentAmount = adjustmentAmount,
                                    adjustmentType = adjustmentType,
                                    cashAmount = cashAmount,
                                    bankAmount = bankTransferAmount,
                                    cardAmount = creditCardAmount
                                )
                                Text(
                                    text = "$${String.format("%.2f", if (calculations.remaining > 0) calculations.remaining else 0.0)}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Confirm Payment Button
                        Button(
                            onClick = {
                                if (isConfirmingPayment) return@Button
                                // Validate fields before confirming payment using ViewModel
                                val validationResult = viewModel.validatePurchasePayment(
                                    selectedSupplier = selectedSupplier,
                                    gstPercent = gstPercent,
                                    pstPercent = pstPercent,
                                    isMiddlemanPaymentEnabled = middlemanPayment,
                                    selectedMiddleman = selectedMiddleman,
                                    middlemanAmount = middlemanAmount
                                )
                                
                                if (validationResult.isValid) {
                                    // Confirm payment and save to Firestore
                                    isConfirmingPayment = true
                                    scope.launch {
                                        try {
                                            println("[WindowsPurchaseScreen] 🚀 Starting payment confirmation...")
                                            println("[WindowsPurchaseScreen] Products count: ${addedProducts.size}")
                                            println("[WindowsPurchaseScreen] Supplier: ${selectedSupplier?.name}")
                                            
                                            // Combine selected date with current time to create timestamp
                                            val selectedDateTime = selectedDate.atTime(java.time.LocalTime.now())
                                            val selectedDateTimestamp = selectedDateTime.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                                            
                                            val result = viewModel.confirmPurchasePayment(
                                                addedProducts = addedProducts,
                                                selectedSupplier = selectedSupplier!!,
                                                orderNumber = orderNumber,
                                                gstPercent = gstPercent,
                                                pstPercent = pstPercent,
                                                adjustmentAmount = adjustmentAmount,
                                                adjustmentType = adjustmentType,
                                                cashAmount = cashAmount,
                                                bankAmount = bankTransferAmount,
                                                cardAmount = creditCardAmount,
                                                notes = notes,
                                                selectedDateTimestamp = selectedDateTimestamp,
                                                isMiddlemanPaymentEnabled = middlemanPayment,
                                                selectedMiddleman = selectedMiddleman,
                                                middlemanAmount = middlemanAmount,
                                                middlemanBalanceType = middlemanBalanceType,
                                                middlemanCashAmount = middlemanCashAmount,
                                                middlemanBankAmount = middlemanBankAmount,
                                                middlemanCardAmount = middlemanCardAmount,
                                                middlemanCreditAmount = middlemanCreditAmount
                                            )
                                            
                                            result.fold(
                                                onSuccess = { documentId ->
                                                    println("[WindowsPurchaseScreen] ✅ Purchase saved successfully with ID: $documentId")
                                                    isConfirmingPayment = false
                                                    showPaymentSuccessDialog = true
                                                    // Clear form after successful save
                                                    addedProducts = emptyList()
                                                    cashAmount = ""
                                                    bankTransferAmount = ""
                                                    creditCardAmount = ""
                                                    notes = ""
                                                    adjustmentAmount = ""
                                                    // Get next order number and reset supplier
                                                    isOrderNumberLoading = true
                                                    val nextOrderNumber = viewModel.getNextOrderNumber()
                                                    orderNumber = nextOrderNumber
                                                    isOrderNumberLoading = false
                                                    selectedSupplier = null
                                                    supplierSearchQuery = ""
                                                    // Call callback to navigate to bill screen
                                                    onPaymentConfirmed(documentId)
                                                },
                                                onFailure = { error ->
                                                    println("[WindowsPurchaseScreen] ❌ Error saving purchase: ${error.message}")
                                                    println("[WindowsPurchaseScreen] ❌ Error stack trace: ${error.stackTraceToString()}")
                                                    isConfirmingPayment = false
                                                    paymentErrorMessage = error.message ?: "Unknown error occurred"
                                                    showPaymentErrorDialog = true
                                                }
                                            )
                                        } catch (e: Exception) {
                                            println("[WindowsPurchaseScreen] ❌ Exception in payment confirmation: ${e.message}")
                                            println("[WindowsPurchaseScreen] ❌ Exception stack trace: ${e.stackTraceToString()}")
                                            isConfirmingPayment = false
                                            paymentErrorMessage = e.message ?: "Unknown error occurred"
                                            showPaymentErrorDialog = true
                                        }
                                    }
                                } else {
                                    validationMissingFields = validationResult.missingFields
                                    showValidationDialog = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .pointerHoverIcon(PointerIcon.Hand),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = getAromexSuccessColor(),
                                disabledContainerColor = Color(0xFFCCCCCC)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            interactionSource = remember { MutableInteractionSource() },
                            enabled = !isConfirmingPayment
                        ) {
                            if (isConfirmingPayment) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Saving...",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Confirm Payment",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Account Balances
                        Column {
                            Text(
                                text = "Account Balances",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Current account status",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // Cash Account
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = getAromexSuccessColor().copy(alpha = 0.2f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AttachMoney,
                                            contentDescription = null,
                                            tint = getAromexSuccessColor(),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Cash Account",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = String.format("$%.2f", accountBalance.cash),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = getAromexSuccessColor()
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // Bank Account
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF2196F3).copy(alpha = 0.2f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalance,
                                            contentDescription = null,
                                            tint = Color(0xFF2196F3),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Bank Account",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = String.format("$%.2f", accountBalance.bankBalance),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF2196F3)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // Credit Card Account
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = getAromexSuccessColor().copy(alpha = 0.2f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.CreditCard,
                                            contentDescription = null,
                                            tint = getAromexSuccessColor(),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Credit Card",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = String.format("$%.2f", accountBalance.creditCard),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = getAromexSuccessColor()
                                )
                            }
                        }
                    }
                }
                
                // Order Summary Section (Right)
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite()
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        // Header with blue background
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = AromexColors.PrimaryBlue(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Order Summary",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // GST (%)
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "GST (%)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = " *",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = gstPercent,
                                onValueChange = { gstPercent = it },
                                modifier = Modifier
                                    .fillMaxWidth(),
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                    unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                    focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                                )
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // PST (%)
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "PST (%)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = " *",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = pstPercent,
                                onValueChange = { pstPercent = it },
                                modifier = Modifier
                                    .fillMaxWidth(),
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                    unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                    focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                                )
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Adjustment
                        Column {
                            Text(
                                text = "Adjustment",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = adjustmentAmount,
                                onValueChange = { adjustmentAmount = it },
                                modifier = Modifier
                                    .fillMaxWidth(),
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                    unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                    focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                                ),
                                trailingIcon = {
                                    Row(
                                        modifier = Modifier.padding(end = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Inline Discount button - styled like BalanceTypeOption
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (adjustmentType == "Discount") MaterialTheme.colorScheme.error else Color(0xFFFAFAFA))
                                                .border(
                                                    width = if (adjustmentType == "Discount") 0.dp else 1.dp,
                                                    color = if (adjustmentType == "Discount") Color.Transparent else Color(0xFFE8E8E8),
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable(
                                                    indication = null,
                                                    interactionSource = remember { MutableInteractionSource() }
                                                ) { adjustmentType = "Discount" }
                                                .pointerHoverIcon(PointerIcon.Hand)
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Discount",
                                                color = if (adjustmentType == "Discount") Color.White else Color(0xFF424242),
                                                fontWeight = if (adjustmentType == "Discount") FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 10.sp
                                            )
                                        }
                                        // Inline Receive button - styled like BalanceTypeOption
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (adjustmentType == "Receive") AromexColors.PrimaryBlue() else Color(0xFFFAFAFA))
                                                .border(
                                                    width = if (adjustmentType == "Receive") 0.dp else 1.dp,
                                                    color = if (adjustmentType == "Receive") Color.Transparent else Color(0xFFE8E8E8),
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable(
                                                    indication = null,
                                                    interactionSource = remember { MutableInteractionSource() }
                                                ) { adjustmentType = "Receive" }
                                                .pointerHoverIcon(PointerIcon.Hand)
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Receive",
                                                color = if (adjustmentType == "Receive") Color.White else Color(0xFF424242),
                                                fontWeight = if (adjustmentType == "Receive") FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Notes
                        Column {
                            Text(
                                text = "Notes",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                shape = RoundedCornerShape(8.dp),
                                placeholder = {
                                    Text(
                                        text = "Add transaction notes...",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                    unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                    focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                                )
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Middleman Payment
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isDarkTheme) 
                                        AromexColors.SelectedBlue().copy(alpha = 0.3f)
                                    else 
                                        AromexColors.PrimaryBlue().copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(16.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = middlemanPayment,
                                    onCheckedChange = { 
                                        middlemanPayment = it
                                        if (!it) {
                                            // Clear selection when unchecked
                                            selectedMiddleman = null
                                            middlemanSearchQuery = ""
                                            middlemanAmount = ""
                                            middlemanCashAmount = ""
                                            middlemanBankAmount = ""
                                            middlemanCardAmount = ""
                                            middlemanCreditAmount = ""
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Middleman Payment",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            
                            // Show searchable dropdown when checkbox is checked
                                AnimatedVisibility(
                                    visible = middlemanPayment,
                                    enter = expandVertically(
                                        animationSpec = tween(300),
                                        expandFrom = Alignment.Top
                                    ) + fadeIn(animationSpec = tween(300)),
                                    exit = shrinkVertically(
                                        animationSpec = tween(300),
                                        shrinkTowards = Alignment.Top
                                    ) + fadeOut(animationSpec = tween(300))
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .onGloballyPositioned { coordinates ->
                                            if (!isTyping || middlemanExpanded) {
                                                middlemanFieldPosition = coordinates.positionInRoot()
                                                middlemanTextFieldHeight = with(density) { coordinates.size.height.toDp() }
                                                middlemanTextFieldWidth = with(density) { coordinates.size.width.toDp() }
                                            }
                                        }
                                ) {
                                    val selected = selectedMiddleman
                                    val displayValue = if (selected != null && !middlemanExpanded) {
                                        selected.name
                                    } else {
                                        middlemanSearchQuery
                                    }
                                    
                                    OutlinedTextField(
                                        value = displayValue,
                                        onValueChange = { newValue ->
                                            middlemanSearchQuery = newValue
                                            if (selected != null && newValue != selected.name) {
                                                selectedMiddleman = null
                                            }
                                            middlemanExpanded = true
                                            scope.launch {
                                                delay(300)
                                                isTyping = false
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    middlemanExpanded = true
                                                }
                                            },
                                        placeholder = {
                                            if (selected == null) {
                                                Text(
                                                    text = "Search middleman...",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { middlemanExpanded = !middlemanExpanded }
                                            ) {
                                                Icon(
                                                    imageVector = if (middlemanExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                                    contentDescription = if (middlemanExpanded) "Collapse" else "Expand"
                                                )
                                            }
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                            unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                            focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                            unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                                        )
                                    )
                                }
                                
                                // Show amount field and payment method boxes when checkbox is checked
                                Spacer(modifier = Modifier.height(8.dp))
                                    
                                    // Amount field with Give/Receive buttons
                                    OutlinedTextField(
                                        value = middlemanAmount,
                                        onValueChange = { input ->
                                            val filtered = input.filter { it.isDigit() || it == '.' }
                                            middlemanAmount = filtered
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(60.dp),
                                        singleLine = true,
                                        textStyle = LocalTextStyle.current.copy(
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp
                                        ),
                                        label = { 
                                            Text(
                                                "Amount",
                                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            ) 
                                        },
                                        leadingIcon = {
                                            Text(
                                                text = "$",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(start = 16.dp)
                                            )
                                        },
                                        trailingIcon = {
                                            Row(
                                                modifier = Modifier.padding(end = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Give button
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(if (middlemanBalanceType == "Give") Color(0xFFFF9800) else Color(0xFFFAFAFA))
                                                        .border(
                                                            width = if (middlemanBalanceType == "Give") 0.dp else 1.dp,
                                                            color = if (middlemanBalanceType == "Give") Color.Transparent else Color(0xFFE8E8E8),
                                                            shape = RoundedCornerShape(6.dp)
                                                        )
                                                        .clickable(
                                                            indication = null,
                                                            interactionSource = remember { MutableInteractionSource() }
                                                        ) { 
                                                            middlemanBalanceType = "Give"
                                                        }
                                                        .pointerHoverIcon(PointerIcon.Hand)
                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "Give",
                                                        color = if (middlemanBalanceType == "Give") Color.White else Color(0xFF424242),
                                                        fontWeight = if (middlemanBalanceType == "Give") FontWeight.Bold else FontWeight.Normal,
                                                        fontSize = 10.sp
                                                    )
                                                }
                                                // Receive button
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(if (middlemanBalanceType == "Receive") AromexColors.PrimaryBlue() else Color(0xFFFAFAFA))
                                                        .border(
                                                            width = if (middlemanBalanceType == "Receive") 0.dp else 1.dp,
                                                            color = if (middlemanBalanceType == "Receive") Color.Transparent else Color(0xFFE8E8E8),
                                                            shape = RoundedCornerShape(6.dp)
                                                        )
                                                        .clickable(
                                                            indication = null,
                                                            interactionSource = remember { MutableInteractionSource() }
                                                        ) { 
                                                            middlemanBalanceType = "Receive"
                                                            // Clear card amount when switching to Receive mode
                                                            middlemanCardAmount = ""
                                                        }
                                                        .pointerHoverIcon(PointerIcon.Hand)
                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "Receive",
                                                        color = if (middlemanBalanceType == "Receive") Color.White else Color(0xFF424242),
                                                        fontWeight = if (middlemanBalanceType == "Receive") FontWeight.Bold else FontWeight.Normal,
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                            unfocusedContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite(),
                                            focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                            unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                                        )
                                    )
                                    
                                    Spacer(modifier = Modifier.height(12.dp))
                                    
                                    // Payment method boxes
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Cash box
                                        PaymentMethodBox(
                                            label = "Cash",
                                            icon = Icons.Default.Money,
                                            iconColor = getAromexSuccessColor(),
                                            amount = middlemanCashAmount,
                                            onValueChange = { input ->
                                                val filtered = input.filter { it.isDigit() || it == '.' }
                                                middlemanCashAmount = filtered
                                            },
                                            modifier = Modifier.weight(1f),
                                            isDarkTheme = isDarkTheme
                                        )
                                        
                                        // Bank box
                                        PaymentMethodBox(
                                            label = "Bank",
                                            icon = Icons.Default.AccountBalance,
                                            iconColor = Color(0xFF2196F3),
                                            amount = middlemanBankAmount,
                                            onValueChange = { input ->
                                                val filtered = input.filter { it.isDigit() || it == '.' }
                                                middlemanBankAmount = filtered
                                            },
                                            modifier = Modifier.weight(1f),
                                            isDarkTheme = isDarkTheme
                                        )
                                        
                                        // Card box (disabled when balance type is "Receive")
                                        PaymentMethodBox(
                                            label = "Card",
                                            icon = Icons.Default.CreditCard,
                                            iconColor = Color(0xFF9C27B0),
                                            amount = middlemanCardAmount,
                                            onValueChange = { input ->
                                                val filtered = input.filter { it.isDigit() || it == '.' }
                                                middlemanCardAmount = filtered
                                            },
                                            modifier = Modifier.weight(1f),
                                            isDarkTheme = isDarkTheme,
                                            enabled = middlemanBalanceType == "Give"
                                        )
                                        
                                        // Credit box (read-only, auto-calculated)
                                        PaymentMethodBox(
                                            label = "Credit",
                                            icon = Icons.Default.Timer,
                                            iconColor = MaterialTheme.colorScheme.error,
                                            amount = middlemanCreditAmount,
                                            onValueChange = { /* Credit field is read-only */ },
                                            modifier = Modifier.weight(1f),
                                            isCredit = true,
                                            isDarkTheme = isDarkTheme,
                                            enabled = false
                                        )
                                    }
                                }
                            }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Summary Details
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val summaryCalculations = viewModel.calculatePurchaseTotals(
                                products = addedProducts,
                                gstPercent = gstPercent,
                                pstPercent = pstPercent,
                                adjustmentAmount = adjustmentAmount,
                                adjustmentType = adjustmentType,
                                cashAmount = cashAmount,
                                bankAmount = bankTransferAmount,
                                cardAmount = creditCardAmount
                            )
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Subtotal",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$${String.format("%.2f", summaryCalculations.subtotal)}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "GST",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$${String.format("%.2f", summaryCalculations.gstAmount)}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "PST",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$${String.format("%.2f", summaryCalculations.pstAmount)}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Adjustment",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$${String.format("%.2f", summaryCalculations.adjustmentAmount)}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (summaryCalculations.adjustmentAmount < 0) MaterialTheme.colorScheme.error else (if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface)
                                )
                            }
                            
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                            )
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Grand Total",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$${String.format("%.2f", summaryCalculations.grandTotal)}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        
        // Supplier Dropdown - Using reusable composable
        SearchableDropdown(
            items = entities,
            selectedItem = selectedSupplier,
            searchQuery = supplierSearchQuery,
            expanded = supplierExpanded,
            onItemSelected = { entity ->
                selectedSupplier = entity
                supplierSearchQuery = entity.name
                supplierExpanded = false
            },
            onSearchQueryChange = { newValue ->
                supplierSearchQuery = newValue
                if (selectedSupplier != null && newValue != selectedSupplier?.name) {
                    selectedSupplier = null
                }
            },
            onExpandedChange = { expanded ->
                supplierExpanded = expanded
            },
            onAddNew = { searchQuery, _ ->
                addEntityInitialName = searchQuery
                addEntityInitialType = EntityType.SUPPLIER
                showAddEntityDialog = true
                supplierExpanded = false
                // Note: Entity selection happens after dialog saves
            },
            fieldPosition = supplierFieldPosition,
            fieldHeight = textFieldHeight,
            fieldWidth = supplierFieldWidth,
            rootPosition = rootPosition,
            density = density,
            isDarkTheme = isDarkTheme,
            typeFilter = EntityType.SUPPLIER,
            placeholder = "Search supplier...",
            getItemDisplayName = { it.name },
            getItemId = { it.id },
            getItemType = { it.type },
            showRolePill = true
        )
        
        // Middleman Dropdown - Using reusable composable
        if (middlemanPayment) {
            SearchableDropdown(
                items = entities,
                selectedItem = selectedMiddleman,
                searchQuery = middlemanSearchQuery,
                expanded = middlemanExpanded,
                onItemSelected = { entity ->
                    selectedMiddleman = entity
                    middlemanSearchQuery = entity.name
                    middlemanExpanded = false
                },
                onSearchQueryChange = { newValue ->
                    middlemanSearchQuery = newValue
                    if (selectedMiddleman != null && newValue != selectedMiddleman?.name) {
                        selectedMiddleman = null
                    }
                },
                onExpandedChange = { expanded ->
                    middlemanExpanded = expanded
                },
                onAddNew = { searchQuery, _ ->
                    addEntityInitialName = searchQuery
                    addEntityInitialType = EntityType.MIDDLEMAN
                    showAddEntityDialog = true
                    middlemanExpanded = false
                    // Note: Entity selection happens after dialog saves
                },
                fieldPosition = middlemanFieldPosition,
                fieldHeight = middlemanTextFieldHeight,
                fieldWidth = middlemanTextFieldWidth,
                rootPosition = rootPosition,
                density = density,
                isDarkTheme = isDarkTheme,
                typeFilter = EntityType.MIDDLEMAN,
                placeholder = "Search middleman...",
                getItemDisplayName = { it.name },
                getItemId = { it.id },
                getItemType = { it.type },
                showRolePill = false,
                getItemBalance = { it.balance }
            )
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
                    maxDate = LocalDate.now() // Prevent selecting future dates
                )
            }
        }

        // Add Product Dialog - Inside Box
        AddProductCard(
            showCard = showAddProductDialog,
            isDarkTheme = isDarkTheme,
            specificationViewModel = viewModel.specificationViewModel,
            onClose = { 
                showAddProductDialog = false
                editingProductIndex = null
            },
            onSaveStarted = { isSavingProduct = true },
            onProductAdded = { product ->
                val editIndex = editingProductIndex
                if (editIndex != null && editIndex < addedProducts.size) {
                    // Update existing product
                    addedProducts = addedProducts.toMutableList().apply {
                        this[editIndex] = product
                    }
                    editingProductIndex = null
                } else {
                    // Add new product
                    addedProducts = addedProducts + product
                }
            },
            productToEdit = editingProductIndex?.let { 
                if (it < addedProducts.size) addedProducts[it] else null 
            }
        )
        // Add Service Dialog - Inside Box
        if (showAddServiceDialog) {
            AddServiceDialog(
                isDarkTheme = isDarkTheme,
                onDismiss = { 
                    showAddServiceDialog = false
                    editingServiceIndex = null
                },
                onServiceAdded = { serviceProduct ->
                    val editIndex = editingServiceIndex
                    if (editIndex != null && editIndex < addedProducts.size) {
                        // Update existing service
                        addedProducts = addedProducts.toMutableList().apply {
                            this[editIndex] = serviceProduct
                        }
                        editingServiceIndex = null
                    } else {
                        // Add new service
                        addedProducts = addedProducts + serviceProduct
                    }
                },
                serviceToEdit = editingServiceIndex?.let { 
                    if (it < addedProducts.size) addedProducts[it] else null 
                }
            )
        }
        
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
        
        // Validation Required Dialog
        // Payment Success Dialog
        if (showPaymentSuccessDialog) {
            AlertDialog(
                onDismissRequest = { showPaymentSuccessDialog = false },
                title = {
                    Text(
                        text = "Payment Confirmed",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = "Purchase transaction has been saved successfully!",
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showPaymentSuccessDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = getAromexSuccessColor()
                        )
                    ) {
                        Text("OK")
                    }
                }
            )
        }
        
        // Payment Error Dialog
        if (showPaymentErrorDialog) {
            AlertDialog(
                onDismissRequest = { showPaymentErrorDialog = false },
                title = {
                    Text(
                        text = "Payment Error",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                },
                text = {
                    Text(
                        text = paymentErrorMessage,
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showPaymentErrorDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("OK")
                    }
                }
            )
        }
        
        ValidationRequiredDialog(
            showDialog = showValidationDialog,
            missingFields = validationMissingFields,
            onDismiss = { showValidationDialog = false },
            isDarkTheme = isDarkTheme
        )
        
        // Overpayment Dialog
        if (showOverpaymentDialog) {
            val dialogCalculations = viewModel.calculatePurchaseTotals(
                products = addedProducts,
                gstPercent = gstPercent,
                pstPercent = pstPercent,
                adjustmentAmount = adjustmentAmount,
                adjustmentType = adjustmentType,
                cashAmount = cashAmount,
                bankAmount = bankTransferAmount,
                cardAmount = creditCardAmount
            )
            
            AlertDialog(
                onDismissRequest = { showOverpaymentDialog = false },
                title = {
                    Text(
                        text = "Overpayment Detected",
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) Color.White else Color.Black
                    )
                },
                text = {
                    Text(
                        text = "Total payment amount ($${String.format("%.2f", dialogCalculations.totalPayment)}) exceeds the grand total ($${String.format("%.2f", dialogCalculations.grandTotal)}). Please reduce the payment amounts.",
                        color = if (isDarkTheme) Color.White else Color.Black
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showOverpaymentDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("OK", color = Color.White)
                    }
                },
                containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }
        
        // Middleman Overpayment Dialog
        if (showMiddlemanOverpaymentDialog) {
            val dialogCalculations = viewModel.calculateMiddlemanPayment(
                totalAmount = middlemanAmount,
                cashAmount = middlemanCashAmount,
                bankAmount = middlemanBankAmount,
                cardAmount = middlemanCardAmount,
                creditAmount = middlemanCreditAmount,
                isCreditManuallyEdited = false
            )
            
            AlertDialog(
                onDismissRequest = { showMiddlemanOverpaymentDialog = false },
                title = {
                    Text(
                        text = "Overpayment Detected",
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) Color.White else Color.Black
                    )
                },
                text = {
                    Text(
                        text = "Total payment amount ($${String.format("%.2f", dialogCalculations.totalPayment)}) exceeds the middleman amount ($${String.format("%.2f", dialogCalculations.totalAmount)}). Please reduce the payment amounts.",
                        color = if (isDarkTheme) Color.White else Color.Black
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showMiddlemanOverpaymentDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("OK", color = Color.White)
                    }
                },
                containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}
// CalendarPopup is now in commonMain/presentation/ui/CalendarPopup.kt

@Composable
fun PaymentMethodBox(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    amount: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isCredit: Boolean = false,
    isDarkTheme: Boolean = false,
    enabled: Boolean = true
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFFAFAFA),
        border = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            OutlinedTextField(
                value = if (isCredit && amount.isNotEmpty() && !amount.startsWith("$")) "$$amount" else if (isCredit && amount.isEmpty()) "" else amount,
                onValueChange = { newValue: String ->
                    if (enabled) {
                        if (isCredit) {
                            // Remove "$" if user tries to type it, and filter to allow only digits and decimal point
                            val cleaned = newValue.replace("$", "").filter { it.isDigit() || it == '.' }
                            onValueChange(cleaned)
                        } else {
                            onValueChange(newValue)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                singleLine = true,
                enabled = enabled,
                readOnly = !enabled,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedBorderColor = iconColor,
                    unfocusedBorderColor = iconColor.copy(alpha = if (enabled) 0.5f else 0.3f),
                    focusedTextColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    unfocusedTextColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    cursorColor = if (isDarkTheme) Color.White else Color.Black,
                    disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledBorderColor = iconColor.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(6.dp)
            )
        }
    }
}
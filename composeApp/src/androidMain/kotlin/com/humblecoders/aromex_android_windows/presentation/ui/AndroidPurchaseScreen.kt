package com.humblecoders.aromex_android_windows.presentation.ui

import android.annotation.SuppressLint
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.humblecoders.aromex_android_windows.ui.theme.AromexColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.LocalTextStyle
import com.humblecoders.aromex_android_windows.presentation.viewmodel.PurchaseViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.HomeViewModel
import com.humblecoders.aromex_android_windows.domain.model.Entity
import com.humblecoders.aromex_android_windows.domain.model.EntityType
import androidx.compose.runtime.collectAsState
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

// CalendarPopup is now in commonMain/presentation/ui/CalendarPopup.kt

// Helper function for success color based on theme
@Composable
fun getAromexSuccessColor(isDarkTheme: Boolean): Color {
    return if (isDarkTheme) Color(0xFF66BB6A) else Color(0xFF4CAF50)
}

@Composable
fun PaymentMethodBoxAndroid(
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
                onValueChange = { newValue ->
                    if (enabled) {
                        if (isCredit) {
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
                shape = RoundedCornerShape(6.dp),
                singleLine = true
            )
        }
    }
}

@SuppressLint("DefaultLocale", "AutoboxingStateCreation")
@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AndroidPurchaseScreen(
    viewModel: PurchaseViewModel,
    homeViewModel: HomeViewModel,
    onMenuClick: () -> Unit = {},
    onPaymentConfirmed: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDarkTheme = isSystemInDarkTheme()
    var orderNumber by rememberSaveable { mutableStateOf("") }
    var isOrderNumberLoading by rememberSaveable { mutableStateOf(true) }
    // Initialize date with current date
    val currentDate = LocalDate.now()
    val dateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    var date by rememberSaveable { mutableStateOf(currentDate.format(dateFormatter)) }
    var supplierExpanded by rememberSaveable { mutableStateOf(false) }
    var selectedSupplier by rememberSaveable { mutableStateOf<Entity?>(null) }
    var supplierSearchQuery by rememberSaveable { mutableStateOf("") }

    // Get entities from viewmodel (using shared EntityRepository)
    val entities by viewModel.entities.collectAsState()
    
    // Collect account balance from homeViewModel
    val accountBalance by homeViewModel.accountBalance.collectAsState()

    // Calendar popup state - initialize with current date
    var calendarExpanded by rememberSaveable { mutableStateOf(false) }
    var selectedDate by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(currentDate) }
    var currentMonth by rememberSaveable(stateSaver = YearMonthSaver) { mutableStateOf(YearMonth.from(currentDate)) }

    // Add Product Sheet state
    var showAddProductSheet by rememberSaveable { mutableStateOf(false) }

    // Add Service Sheet state
    var showAddServiceSheet by rememberSaveable { mutableStateOf(false) }

    // Add Entity Dialog state
    var showAddEntityDialog by rememberSaveable { mutableStateOf(false) }
    var addEntityInitialName by rememberSaveable { mutableStateOf("") }
    var addEntityInitialType by rememberSaveable { mutableStateOf<EntityType?>(null) }

    // Track newly created entity to auto-select it
    var pendingEntitySelection by remember { mutableStateOf<Pair<String, EntityType>?>(null) }

    // Track added products for display
    var addedProducts by rememberSaveable { mutableStateOf<List<com.humblecoders.aromex_android_windows.domain.model.Product>>(emptyList()) }
    var editingProductIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var editingServiceIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    // Order Summary state
    var gstPercent by rememberSaveable { mutableStateOf("") }
    var pstPercent by rememberSaveable { mutableStateOf("") }
    var adjustmentAmount by rememberSaveable { mutableStateOf("") }
    var adjustmentType by rememberSaveable { mutableStateOf("Discount") } // "Discount" or "Receive"
    var notes by rememberSaveable { mutableStateOf("") }
    var isMiddlemanPayment by rememberSaveable { mutableStateOf(false) }
    
    // Middleman Payment state
    var selectedMiddleman by rememberSaveable { mutableStateOf<Entity?>(null) }
    var middlemanSearchQuery by rememberSaveable { mutableStateOf("") }
    var middlemanExpanded by rememberSaveable { mutableStateOf(false) }
    var middlemanAmount by rememberSaveable { mutableStateOf("") }
    var middlemanBalanceType by rememberSaveable { mutableStateOf("Receive") } // "Give" or "Receive"
    var middlemanCashAmount by rememberSaveable { mutableStateOf("") }
    var middlemanBankAmount by rememberSaveable { mutableStateOf("") }
    var middlemanCardAmount by rememberSaveable { mutableStateOf("") }
    var middlemanCreditAmount by rememberSaveable { mutableStateOf("") }

    // Payment Options state
    var cashAmount by rememberSaveable { mutableStateOf("") }
    var bankAmount by rememberSaveable { mutableStateOf("") }
    var cardAmount by rememberSaveable { mutableStateOf("") }
    
    // Validation dialog state
    var showValidationDialog by rememberSaveable { mutableStateOf(false) }
    var validationMissingFields by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    
    // Overpayment dialog state for payment options
    var showOverpaymentDialog by rememberSaveable { mutableStateOf(false) }
    var previousTotalPayment by rememberSaveable { mutableDoubleStateOf(0.0) }
    
    // Middleman overpayment dialog state
    var showMiddlemanOverpaymentDialog by rememberSaveable { mutableStateOf(false) }
    var previousMiddlemanTotalPayment by rememberSaveable { mutableStateOf(0.0) }
    
    // Payment confirmation state
    var isConfirmingPayment by rememberSaveable { mutableStateOf(false) }
    var showPaymentSuccessDialog by rememberSaveable { mutableStateOf(false) }
    var showPaymentErrorDialog by rememberSaveable { mutableStateOf(false) }
    var paymentErrorMessage by rememberSaveable { mutableStateOf("") }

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

    // Root position tracking for dropdown
    var rootPosition by remember { mutableStateOf(Offset.Zero) }

    // Supplier field position tracking - moved outside Column scope
    val density = LocalDensity.current
    var supplierFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var textFieldHeight by remember { mutableStateOf(0.dp) }
    var supplierFieldWidth by remember { mutableStateOf(0.dp) }

    // Date field position tracking for calendar popup
    var dateFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var dateFieldHeight by remember { mutableStateOf(0.dp) }
    
    // Middleman field position tracking
    var middlemanFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var middlemanTextFieldHeight by remember { mutableStateOf(0.dp) }
    var middlemanTextFieldWidth by remember { mutableStateOf(0.dp) }
    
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
    
    // Monitor payment options amounts and show overpayment dialog automatically
    LaunchedEffect(cashAmount, bankAmount, cardAmount, addedProducts, gstPercent, pstPercent, adjustmentAmount, adjustmentType) {
        // Only check if there are products added
        if (addedProducts.isNotEmpty()) {
            val calculations = viewModel.calculatePurchaseTotals(
                products = addedProducts,
                gstPercent = gstPercent,
                pstPercent = pstPercent,
                adjustmentAmount = adjustmentAmount,
                adjustmentType = adjustmentType,
                cashAmount = cashAmount,
                bankAmount = bankAmount,
                cardAmount = cardAmount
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
    
    // Track if we're currently typing to prevent position updates during typing
    var isTyping by remember { mutableStateOf(false) }
    
    // Coroutine scope for delays
    val scope = rememberCoroutineScope()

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
                    text = "Purchase",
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

            // Calculate totals (used in both Order Summary and Payment Options)
            // Define before Column scope using remember to ensure proper scoping
            val calculations: com.humblecoders.aromex_android_windows.presentation.viewmodel.PurchaseCalculations =
                remember(
                    addedProducts,
                    gstPercent,
                    pstPercent,
                    adjustmentAmount,
                    adjustmentType,
                    cashAmount,
                    bankAmount,
                    cardAmount
                ) {
                    viewModel.calculatePurchaseTotals(
                        products = addedProducts,
                        gstPercent = gstPercent,
                        pstPercent = pstPercent,
                        adjustmentAmount = adjustmentAmount,
                        adjustmentType = adjustmentType,
                        cashAmount = cashAmount,
                        bankAmount = bankAmount,
                        cardAmount = cardAmount
                    )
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
                                    text = "The date when this purchase was made",
                                    fontSize = 12.sp,
                                    color = if (isDarkTheme) Color(0xFFB0B0B0) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Supplier Section
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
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
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                val selected = selectedSupplier // Store in local variable for smart cast
                                val displayValue = selected?.name ?: supplierSearchQuery
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { coordinates ->
                                            supplierFieldPosition = coordinates.positionInRoot()
                                            textFieldHeight = with(density) { coordinates.size.height.toDp() }
                                            supplierFieldWidth = with(density) { coordinates.size.width.toDp() }
                                        }
                                ) {
                                    OutlinedTextField(
                                        value = displayValue,
                                        onValueChange = { newValue: String ->
                                            supplierSearchQuery = newValue
                                            // Clear selection if user types something different
                                            if (selected != null && newValue != selected.name) {
                                                selectedSupplier = null
                                            }
                                            supplierExpanded = true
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
                                        // Use leadingIcon as spacer when selected
                                        leadingIcon = if (selected != null) {
                                            {
                                                Box(modifier = Modifier.width(105.dp))
                                            }
                                        } else null,
                                        trailingIcon = {
                                            IconButton(onClick = { supplierExpanded = !supplierExpanded }) {
                                                Icon(
                                                    imageVector = if (supplierExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                                    contentDescription = if (supplierExpanded) "Hide" else "Show"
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
                                            // Supplier name text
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
                                    text = "Select a supplier for this purchase",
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
                    // Add Product Button
                    Button(
                        onClick = {
                            editingProductIndex = null
                            showAddProductSheet = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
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

                    // Add Service Button
                    Button(
                        onClick = {
                            editingServiceIndex = null
                            showAddServiceSheet = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF9800) // Orange color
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

                // Helper function to check if product is a service
                fun isService(product: com.humblecoders.aromex_android_windows.domain.model.Product): Boolean {
                    return product.status.equals("Service", ignoreCase = true) ||
                            product.modelName.equals("Service", ignoreCase = true) ||
                            product.modelName.equals("Service Item", ignoreCase = true)
                }

                // Separate products and services with their original indices
                val phonesWithIndices = addedProducts.mapIndexedNotNull { index, product ->
                    if (!isService(product)) index to product else null
                }
                val servicesWithIndices = addedProducts.mapIndexedNotNull { index, product ->
                    if (isService(product)) index to product else null
                }

                // Added Phones Section - Show when phones are added
                if (phonesWithIndices.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Added Phones",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Phone Cards
                    phonesWithIndices.forEach { (originalIndex, product) ->

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite()
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                // Top row: Brand/Model and Price
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = product.brandName,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${product.modelName} ${product.capacity} ${product.capacityUnit}",
                                            fontSize = 14.sp,
                                            color = if (isDarkTheme) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = "$${String.format("%.2f", product.unitCost)}",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = Color(0xFF4CAF50).copy(alpha = 0.2f),
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            Text(
                                                text = product.status,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF388E3C),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Tags row: Color, Carrier, Storage Location
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ) {
                                        Text(
                                            text = product.colorName,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ) {
                                        Text(
                                            text = product.carrierName,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = product.storageLocation,
                                                fontSize = 12.sp,
                                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Send,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // IMEI row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "IMEI:",
                                        fontSize = 12.sp,
                                        color = if (isDarkTheme) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                    ) {
                                        Text(
                                            text = product.IMEI,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Actions row: Edit and Delete
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = {
                                            editingProductIndex = originalIndex
                                            showAddProductSheet = true
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit",
                                            tint = AromexColors.AccentBlue(),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            addedProducts = addedProducts.filterIndexed { i, _ -> i != originalIndex }
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Added Services Section - Show when services are added
                if (servicesWithIndices.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Added Services",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Service Cards
                    servicesWithIndices.forEach { (originalIndex, product) ->

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else AromexColors.ForegroundWhite()
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                // Top row: Service Name and Price
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        // Service name only
                                        Text(
                                            text = product.brandName,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = "$${String.format("%.2f", product.unitCost)}",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Actions row: Edit and Delete
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = {
                                            editingServiceIndex = originalIndex
                                            showAddServiceSheet = true
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit",
                                            tint = AromexColors.AccentBlue(),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            addedProducts = addedProducts.filterIndexed { i, _ -> i != originalIndex }
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Order Summary and Payment Options - Only show when products are added
                if (addedProducts.isNotEmpty()) {
                    // Order Summary Section
                    Spacer(modifier = Modifier.height(24.dp))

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
                            .padding(16.dp)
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

                        Spacer(modifier = Modifier.height(16.dp))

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
                                    unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    cursorColor = if (isDarkTheme) Color.White else Color.Black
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
                                    unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    cursorColor = if (isDarkTheme) Color.White else Color.Black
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
                                    unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    cursorColor = if (isDarkTheme) Color.White else Color.Black
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            // Adjustment type toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clickable { adjustmentType = "Discount" },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (adjustmentType == "Discount") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text(
                                            text = "Discount",
                                            fontSize = 12.sp,
                                            fontWeight = if (adjustmentType == "Discount") FontWeight.Bold else FontWeight.Normal,
                                            color = if (adjustmentType == "Discount") Color.White else (if (isDarkTheme) Color.White else Color.Black)
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clickable { adjustmentType = "Receive" },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (adjustmentType == "Receive") Color(0xFF4CAF50) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text(
                                            text = "Receive",
                                            fontSize = 12.sp,
                                            fontWeight = if (adjustmentType == "Receive") FontWeight.Bold else FontWeight.Normal,
                                            color = if (adjustmentType == "Receive") Color.White else (if (isDarkTheme) Color.White else Color.Black)
                                        )
                                    }
                                }
                            }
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
                                placeholder = {
                                    Text(
                                        text = "Add transaction notes...",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                maxLines = 4,
                                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                shape = RoundedCornerShape(8.dp),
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
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isMiddlemanPayment,
                                        onCheckedChange = {
                                            isMiddlemanPayment = it
                                            if (!it) {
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
                                
                                // Show middleman payment fields when checkbox is checked
                                AnimatedVisibility(
                                    visible = isMiddlemanPayment,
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
                                    // Middleman Dropdown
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
                                                unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                                cursorColor = if (isDarkTheme) Color.White else Color.Black
                                            )
                                        )
                                    }
                                    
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
                                                        .clickable { 
                                                            middlemanBalanceType = "Give"
                                                        }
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
                                                        .clickable { 
                                                            middlemanBalanceType = "Receive"
                                                            // Clear card amount when switching to Receive mode
                                                            middlemanCardAmount = ""
                                                        }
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
                                    
                                    // Payment method boxes (2 rows with 2 boxes each)
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // First row: Cash and Bank
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Cash box
                                            PaymentMethodBoxAndroid(
                                                label = "Cash",
                                                icon = Icons.Default.Money,
                                                iconColor = getAromexSuccessColor(isDarkTheme),
                                                amount = middlemanCashAmount,
                                                onValueChange = { input: String ->
                                                    val filtered = input.filter { it.isDigit() || it == '.' }
                                                    middlemanCashAmount = filtered
                                                },
                                                modifier = Modifier.weight(1f),
                                                isDarkTheme = isDarkTheme
                                            )
                                            
                                            // Bank box
                                            PaymentMethodBoxAndroid(
                                                label = "Bank",
                                                icon = Icons.Default.AccountBalance,
                                                iconColor = Color(0xFF2196F3),
                                                amount = middlemanBankAmount,
                                                onValueChange = { input: String ->
                                                    val filtered = input.filter { it.isDigit() || it == '.' }
                                                    middlemanBankAmount = filtered
                                                },
                                                modifier = Modifier.weight(1f),
                                                isDarkTheme = isDarkTheme
                                            )
                                        }
                                        
                                        // Second row: Card and Credit
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Card box (disabled when balance type is "Receive")
                                            PaymentMethodBoxAndroid(
                                                label = "Card",
                                                icon = Icons.Default.CreditCard,
                                                iconColor = Color(0xFF9C27B0),
                                                amount = middlemanCardAmount,
                                                onValueChange = { input: String ->
                                                    val filtered = input.filter { it.isDigit() || it == '.' }
                                                    middlemanCardAmount = filtered
                                                },
                                                modifier = Modifier.weight(1f),
                                                isDarkTheme = isDarkTheme,
                                                enabled = middlemanBalanceType == "Give"
                                            )
                                            
                                            // Credit box (read-only, auto-calculated)
                                            PaymentMethodBoxAndroid(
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
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Summary Table
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Subtotal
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
                                    text = "$${String.format("%.2f", calculations.subtotal)}",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // GST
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
                                    text = "$${String.format("%.2f", calculations.gstAmount)}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // PST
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
                                    text = "$${String.format("%.2f", calculations.pstAmount)}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Adjustment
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
                                    text = "${if (adjustmentType == "Discount") "-" else "+"}$${String.format("%.2f", calculations.adjustmentAmount)}",
                                    fontSize = 14.sp,
                                    color = if (adjustmentType == "Discount") MaterialTheme.colorScheme.error else Color(0xFF4CAF50)
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            // Grand Total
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
                                    text = "$${String.format("%.2f", calculations.grandTotal)}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                    // Payment Options Section
                    Spacer(modifier = Modifier.height(24.dp))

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
                        .padding(16.dp)
                ) {
                    // Header with blue background
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = AromexColors.PrimaryBlue(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Payment Options",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Complete your transaction.",
                                        fontSize = 14.sp,
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "TOTAL DUE",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = "$${String.format("%.2f", calculations.grandTotal)}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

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
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        Color(0xFF4CAF50).copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Money,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "Cash",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = cashAmount,
                                onValueChange = { input ->
                                    cashAmount = input.filter { it.isDigit() || it == '.' }
                                },
                                modifier = Modifier.widthIn(min = 120.dp),
                                singleLine = true,
                                leadingIcon = {
                                    Text(
                                        text = "$",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = "0.00",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                shape = RoundedCornerShape(8.dp),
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
                        }

                        // Bank
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        Color(0xFF2196F3).copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = Color(0xFF2196F3),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "Bank Transfer",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = bankAmount,
                                onValueChange = { input ->
                                    bankAmount = input.filter { it.isDigit() || it == '.' }
                                },
                                modifier = Modifier.widthIn(min = 120.dp),
                                singleLine = true,
                                leadingIcon = {
                                    Text(
                                        text = "$",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = "0.00",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                shape = RoundedCornerShape(8.dp),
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
                        }

                        // Credit Card
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        Color(0xFF9C27B0).copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CreditCard,
                                    contentDescription = null,
                                    tint = Color(0xFF9C27B0),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "Credit Card",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = cardAmount,
                                onValueChange = { input ->
                                    cardAmount = input.filter { it.isDigit() || it == '.' }
                                },
                                modifier = Modifier.widthIn(min = 120.dp),
                                singleLine = true,
                                leadingIcon = {
                                    Text(
                                        text = "$",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = "0.00",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                shape = RoundedCornerShape(8.dp),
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
                        }

                        // Credit (Remaining)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "Credit (Remaining)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$${String.format("%.2f", calculations.remaining)}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                    }

                    // Confirm Payment Button
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Button(
                    onClick = {
                        if (isConfirmingPayment) return@Button
                        // Validate fields before confirming payment using ViewModel
                        val validationResult = viewModel.validatePurchasePayment(
                            selectedSupplier = selectedSupplier,
                            gstPercent = gstPercent,
                            pstPercent = pstPercent,
                            isMiddlemanPaymentEnabled = isMiddlemanPayment,
                            selectedMiddleman = selectedMiddleman,
                            middlemanAmount = middlemanAmount
                        )
                        
                        if (validationResult.isValid) {
                            // Confirm payment and save to Firestore
                            isConfirmingPayment = true
                            scope.launch {
                                try {
                                    println("[AndroidPurchaseScreen] 🚀 Starting payment confirmation...")
                                    println("[AndroidPurchaseScreen] Products count: ${addedProducts.size}")
                                    println("[AndroidPurchaseScreen] Supplier: ${selectedSupplier?.name}")
                                    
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
                                        bankAmount = bankAmount,
                                        cardAmount = cardAmount,
                                        notes = notes,
                                        selectedDateTimestamp = selectedDateTimestamp,
                                        isMiddlemanPaymentEnabled = isMiddlemanPayment,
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
                                            println("[AndroidPurchaseScreen] ✅ Purchase saved successfully with ID: $documentId")
                                            isConfirmingPayment = false
                                            showPaymentSuccessDialog = true
                                            // Clear form after successful save
                                            addedProducts = emptyList()
                                            cashAmount = ""
                                            bankAmount = ""
                                            cardAmount = ""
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
                                            println("[AndroidPurchaseScreen] ❌ Error saving purchase: ${error.message}")
                                            println("[AndroidPurchaseScreen] ❌ Error stack trace: ${error.stackTraceToString()}")
                                            isConfirmingPayment = false
                                            paymentErrorMessage = error.message ?: "Unknown error occurred"
                                            showPaymentErrorDialog = true
                                        }
                                    )
                                } catch (e: Exception) {
                                    println("[AndroidPurchaseScreen] ❌ Exception in payment confirmation: ${e.message}")
                                    println("[AndroidPurchaseScreen] ❌ Exception stack trace: ${e.stackTraceToString()}")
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
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50),
                        disabledContainerColor = Color(0xFFCCCCCC)
                    ),
                    shape = RoundedCornerShape(12.dp),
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
                            fontWeight = FontWeight.Bold,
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
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            
            // Account Balances Section - Only show when products or services are added
            if (addedProducts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                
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
                        color = getAromexSuccessColor(isDarkTheme).copy(alpha = 0.2f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AttachMoney,
                                contentDescription = null,
                                tint = getAromexSuccessColor(isDarkTheme),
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
                        color = getAromexSuccessColor(isDarkTheme)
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
                        color = getAromexSuccessColor(isDarkTheme).copy(alpha = 0.2f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CreditCard,
                                contentDescription = null,
                                tint = getAromexSuccessColor(isDarkTheme),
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
                        color = getAromexSuccessColor(isDarkTheme)
                    )
                }
            }
            }
            }
        }

        // Supplier Dropdown - Using reusable composable (outside Column so it can overflow)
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

        // Middleman Dropdown - Using reusable composable (outside Column so it can overflow)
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
            showRolePill = true
        )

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

        // Add Product Bottom Sheet
        if (showAddProductSheet) {
            AddProductSheet(
                isDarkTheme = isDarkTheme,
                specificationViewModel = viewModel.specificationViewModel,
                onDismiss = {
                    showAddProductSheet = false
                    editingProductIndex = null
                },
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
        }

        // Add Service Bottom Sheet
        if (showAddServiceSheet) {
            AddServiceSheet(
                isDarkTheme = isDarkTheme,
                onDismiss = {
                    showAddServiceSheet = false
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

        // Add Entity Bottom Sheet
        if (showAddEntityDialog) {
            AddEntitySheet(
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
                            containerColor = Color(0xFF4CAF50)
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
        
        // Overpayment Dialog for Payment Options
        if (showOverpaymentDialog) {
            val dialogCalculations = viewModel.calculatePurchaseTotals(
                products = addedProducts,
                gstPercent = gstPercent,
                pstPercent = pstPercent,
                adjustmentAmount = adjustmentAmount,
                adjustmentType = adjustmentType,
                cashAmount = cashAmount,
                bankAmount = bankAmount,
                cardAmount = cardAmount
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
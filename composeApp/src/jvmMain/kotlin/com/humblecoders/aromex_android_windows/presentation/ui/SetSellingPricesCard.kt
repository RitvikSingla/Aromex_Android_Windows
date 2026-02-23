package com.humblecoders.aromex_android_windows.presentation.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.humblecoders.aromex_android_windows.domain.model.Product
import com.humblecoders.aromex_android_windows.domain.model.ProductPricing
import com.humblecoders.aromex_android_windows.domain.model.StorageLocation
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SalesViewModel
import com.humblecoders.aromex_android_windows.ui.theme.AromexColors
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetSellingPricesCard(
    showCard: Boolean,
    onDismiss: () -> Unit,
    onPrevious: () -> Unit,
    onAddProducts: (List<ProductPricing>) -> Unit,
    storageLocation: StorageLocation,
    selectedProducts: List<Product>,
    salesViewModel: SalesViewModel,
    isDarkTheme: Boolean = false
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.US) }

    // Get state from ViewModel
    val productPricings by salesViewModel.productPricings.collectAsState()
    val useCommonPrice by salesViewModel.useCommonPrice.collectAsState()
    val commonPrice by salesViewModel.commonPrice.collectAsState()
    
    var shouldBlinkCheckbox by remember { mutableStateOf(false) }
    
    // Blinking animation for checkbox using InfiniteTransition
    val infiniteTransition = rememberInfiniteTransition(label = "checkboxBlink")
    val checkboxAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "checkboxBlink"
    )
    
    // Control the blinking animation
    val actualAlpha = if (shouldBlinkCheckbox) checkboxAlpha else 1f
    
    // Reset blink state after animation
    LaunchedEffect(shouldBlinkCheckbox) {
        if (shouldBlinkCheckbox) {
            delay(600) // 3 blinks * 200ms each
            shouldBlinkCheckbox = false
        }
    }

    // Initialize product pricings when products change
    // Use a key based on product IDs to ensure re-initialization when products change
    val productsKey = remember(selectedProducts) {
        selectedProducts.map { it.id }.sorted().joinToString(",")
    }
    
    LaunchedEffect(productsKey) {
        if (selectedProducts.isNotEmpty()) {
            salesViewModel.initializeProductPricings(selectedProducts)
        }
    }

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
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .fillMaxHeight(0.9f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surface else Color.White
                ),
                elevation = CardDefaults.cardElevation(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF2F80ED)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = "Add Product to Sale",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDarkTheme) Color.White else Color.Black
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 16.dp))

                    // Scrollable content
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Storage Location
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Storage Location",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedTextField(
                                value = storageLocation.storageLocation,
                                onValueChange = { },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = false,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = AromexColors.TextGrey(),
                                    unfocusedBorderColor = AromexColors.TextGrey(),
                                    focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                                    unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                                )
                            )
                        }

                        // Set Selling Prices Section
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Set Selling Prices",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDarkTheme) Color.White else Color.Black
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.alpha(actualAlpha)
                                ) {
                                    Checkbox(
                                        checked = useCommonPrice,
                                        onCheckedChange = { 
                                            shouldBlinkCheckbox = false // Stop blinking when clicked
                                            salesViewModel.setUseCommonPrice(it)
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = Color(0xFF2196F3)
                                        )
                                    )
                                }
                                Text(
                                    text = "Use common selling price for all items",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else Color.Black,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(100.dp)
                                        .height(40.dp)
                                        .clickable(enabled = !useCommonPrice) {
                                            // Trigger blink when field is clicked while checkbox is unchecked
                                            if (!useCommonPrice) {
                                                shouldBlinkCheckbox = true
                                            }
                                        }
                                        .background(
                                            if (useCommonPrice) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                            RoundedCornerShape(4.dp)
                                        )
                                        .border(
                                            1.dp,
                                            AromexColors.TextGrey(),
                                            RoundedCornerShape(4.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    BasicTextField(
                                        value = commonPrice,
                                        onValueChange = {
                                            // If checkbox is not checked and user tries to type, trigger blink animation
                                            if (!useCommonPrice) {
                                                shouldBlinkCheckbox = true
                                                return@BasicTextField // Don't update the value
                                            }
                                            salesViewModel.updateCommonPrice(it)
                                        },
                                        enabled = useCommonPrice,
                                        modifier = Modifier.fillMaxSize(),
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 13.sp,
                                            color = if (isDarkTheme) Color.White else Color.Black
                                        ),
                                        cursorBrush = SolidColor(if (isDarkTheme) Color.White else Color.Black)
                                    )
                                }
                            }
                        }

                        // Product List
                        productPricings.forEachIndexed { index, pricing ->
                            val product = pricing.product
                            val profitLoss = salesViewModel.calculateProfitLoss(pricing)

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDarkTheme)
                                        MaterialTheme.colorScheme.surfaceVariant
                                    else
                                        MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Product Info
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        // First line: IMEI
                                        Text(
                                            text = product.IMEI,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isDarkTheme) Color.White else Color.Black
                                        )
                                        // Second line: Brand and Model
                                        Text(
                                            text = "${product.brandName} ${product.modelName}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = if (isDarkTheme) Color.White else Color.Black
                                        )
                                        // Third line: Capacity, Color, Carrier, and Location
                                        Text(
                                            text = "${product.capacity} ${product.capacityUnit} - ${product.colorName} - ${product.carrierName} - ${product.storageLocation}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Price Columns
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Cost Price
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Cost Price",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = currencyFormat.format(product.unitCost),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isDarkTheme) Color.White else Color.Black
                                            )
                                        }

                                        // Selling Price
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Selling Price",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                Text(
                                                    text = "$ ",
                                                    fontSize = 14.sp,
                                                    color = if (isDarkTheme) Color.White else Color.Black,
                                                    modifier = Modifier.padding(end = 4.dp)
                                                )
                                                BasicTextField(
                                                    value = if (pricing.sellingPrice > 0) String.format("%.2f", pricing.sellingPrice) else "",
                                                    onValueChange = { newValue: String ->
                                                        val price = newValue.toDoubleOrNull() ?: 0.0
                                                        salesViewModel.updateProductPrice(index, price)
                                                    },
                                                    enabled = true,
                                                    modifier = Modifier
                                                        .width(80.dp)
                                                        .height(32.dp)
                                                        .background(
                                                            MaterialTheme.colorScheme.surface,
                                                            RoundedCornerShape(4.dp)
                                                        )
                                                        .border(
                                                            1.dp,
                                                            AromexColors.TextGrey(),
                                                            RoundedCornerShape(4.dp)
                                                        )
                                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                                    singleLine = true,
                                                    textStyle = TextStyle(
                                                        fontSize = 13.sp,
                                                        color = if (isDarkTheme) Color.White else Color.Black
                                                    ),
                                                    cursorBrush = SolidColor(if (isDarkTheme) Color.White else Color.Black)
                                                )
                                            }
                                        }

                                        // P/L
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "P/L",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = currencyFormat.format(profitLoss),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (profitLoss >= 0) Color(0xFF4CAF50) else Color(0xFFE53935)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onPrevious,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pointerHoverIcon(PointerIcon.Hand),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "Previous",
                                color = Color.Black,
                                fontSize = 15.sp
                            )
                        }

                        Button(
                            onClick = { onAddProducts(salesViewModel.getProductPricings()) },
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
                                text = "Add Products",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
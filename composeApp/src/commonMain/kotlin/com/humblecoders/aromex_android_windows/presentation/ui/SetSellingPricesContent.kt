package com.humblecoders.aromex_android_windows.presentation.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humblecoders.aromex_android_windows.domain.model.Product
import com.humblecoders.aromex_android_windows.domain.model.ProductPricing
import com.humblecoders.aromex_android_windows.domain.model.StorageLocation
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SalesViewModel
import com.humblecoders.aromex_android_windows.ui.theme.AromexColors
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

/**
 * Reusable pricing content - used in both SetSellingPricesCard (standalone) and AddProductToSale step 2.
 * Shared between Android and Windows.
 */
@Composable
fun SetSellingPricesContent(
    storageLocation: StorageLocation,
    selectedProducts: List<Product>,
    salesViewModel: SalesViewModel,
    onAddProducts: (List<ProductPricing>) -> Unit,
    onPrevious: () -> Unit,
    isDarkTheme: Boolean = false
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    val productPricings by salesViewModel.productPricings.collectAsState()
    val useCommonPrice by salesViewModel.useCommonPrice.collectAsState()
    val commonPrice by salesViewModel.commonPrice.collectAsState()

    var shouldBlinkCheckbox by remember { mutableStateOf(false) }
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
    val actualAlpha = if (shouldBlinkCheckbox) checkboxAlpha else 1f

    LaunchedEffect(shouldBlinkCheckbox) {
        if (shouldBlinkCheckbox) {
            delay(600)
            shouldBlinkCheckbox = false
        }
    }

    val productsKey = remember(selectedProducts) {
        selectedProducts.map { it.id }.sorted().joinToString(",")
    }
    LaunchedEffect(productsKey) {
        if (selectedProducts.isNotEmpty()) {
            salesViewModel.initializeProductPricings(selectedProducts)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Divider(modifier = Modifier.padding(vertical = 16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    Box(modifier = Modifier.alpha(actualAlpha)) {
                        Checkbox(
                            checked = useCommonPrice,
                            onCheckedChange = {
                                shouldBlinkCheckbox = false
                                salesViewModel.setUseCommonPrice(it)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2196F3))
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
                                if (!useCommonPrice) shouldBlinkCheckbox = true
                            }
                            .background(
                                if (useCommonPrice) MaterialTheme.colorScheme.surface
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                RoundedCornerShape(4.dp)
                            )
                            .border(1.dp, AromexColors.TextGrey(), RoundedCornerShape(4.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        BasicTextField(
                            value = commonPrice,
                            onValueChange = {
                                if (!useCommonPrice) {
                                    shouldBlinkCheckbox = true
                                    return@BasicTextField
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
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = product.IMEI,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else Color.Black
                            )
                            Text(
                                text = "${product.brandName} ${product.modelName}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (isDarkTheme) Color.White else Color.Black
                            )
                            Text(
                                text = "${product.capacity} ${product.capacityUnit} - ${product.colorName} - ${product.carrierName} - ${product.storageLocation}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                                            .border(1.dp, AromexColors.TextGrey(), RoundedCornerShape(4.dp))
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

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPrevious,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
            ) {
                Text(text = "Previous", color = Color.Black, fontSize = 15.sp)
            }
            Button(
                onClick = { onAddProducts(salesViewModel.getProductPricings()) },
                modifier = Modifier.weight(1f).height(48.dp),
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

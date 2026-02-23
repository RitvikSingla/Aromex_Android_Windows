package com.humblecoders.aromex_android_windows.domain.model

/**
 * Data class for product pricing information
 */
data class ProductPricing(
    val product: Product,
    var sellingPrice: Double = 0.0
)


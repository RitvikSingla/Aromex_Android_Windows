package com.humblecoders.aromex_android_windows.presentation.viewmodel

import com.humblecoders.aromex_android_windows.data.repository.EntityRepository
import com.humblecoders.aromex_android_windows.data.repository.PurchaseRepository
import com.humblecoders.aromex_android_windows.domain.model.Entity
import com.humblecoders.aromex_android_windows.domain.model.Product
import com.humblecoders.aromex_android_windows.domain.model.ProductPricing
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel for Sales screen.
 * Uses the shared EntityRepository singleton to access entities.
 * No need to start/stop listeners - the repository manages that.
 */
class SalesViewModel(
    private val entityRepository: EntityRepository,
    private val purchaseRepository: PurchaseRepository,
    val specificationViewModel: SpecificationViewModel
) {
    /**
     * Expose the shared entities StateFlow directly from the repository.
     * When any screen loads entities, all screens see the update immediately.
     */
    val entities: StateFlow<List<Entity>> = entityRepository.entities
    
    /**
     * Filter entities by type (e.g., CUSTOMER for sales screen)
     */
    fun getEntitiesByType(type: com.humblecoders.aromex_android_windows.domain.model.EntityType): List<Entity> {
        return entities.value.filter { it.type == type }
    }
    
    /**
     * Fetches the max order number from the backend and returns the next order number
     * formatted as "ORD - {maxOrderNumber + 1}".
     * 
     * @return The formatted order number string (e.g., "ORD - 1", "ORD - 2", etc.)
     */
    suspend fun getNextOrderNumber(): String {
        val result = purchaseRepository.fetchMaxOrderNumber()
        val maxOrderNumber = result.getOrElse { 0 }
        val nextOrderNumber = maxOrderNumber + 1
        return "ORD - $nextOrderNumber"
    }
    
    // Product Pricing State
    private val _productPricings = MutableStateFlow<List<ProductPricing>>(emptyList())
    val productPricings: StateFlow<List<ProductPricing>> = _productPricings.asStateFlow()
    
    private val _useCommonPrice = MutableStateFlow(false)
    val useCommonPrice: StateFlow<Boolean> = _useCommonPrice.asStateFlow()
    
    private val _commonPrice = MutableStateFlow("")
    val commonPrice: StateFlow<String> = _commonPrice.asStateFlow()
    
    /**
     * Initialize product pricings from a list of products
     */
    fun initializeProductPricings(products: List<Product>) {
        _productPricings.value = products.map { ProductPricing(it) }
    }
    
    /**
     * Set whether to use common price for all items
     */
    fun setUseCommonPrice(useCommon: Boolean) {
        _useCommonPrice.value = useCommon
        // If enabled and common price exists, apply it to all items
        if (useCommon && _commonPrice.value.isNotBlank()) {
            val price = _commonPrice.value.toDoubleOrNull() ?: 0.0
            applyCommonPrice(price)
        }
    }
    
    /**
     * Update the common price value
     */
    fun updateCommonPrice(price: String) {
        _commonPrice.value = price
        // If use common price is enabled, apply the new price to all items
        if (_useCommonPrice.value) {
            val priceValue = price.toDoubleOrNull() ?: 0.0
            applyCommonPrice(priceValue)
        }
    }
    
    /**
     * Apply common price to all product pricings
     */
    private fun applyCommonPrice(price: Double) {
        _productPricings.value = _productPricings.value.map { 
            it.copy(sellingPrice = price) 
        }
    }
    
    /**
     * Update the selling price for a specific product by index
     */
    fun updateProductPrice(index: Int, price: Double) {
        if (index in _productPricings.value.indices && !_useCommonPrice.value) {
            val currentPricings = _productPricings.value.toMutableList()
            val pricing = currentPricings[index]
            currentPricings[index] = pricing.copy(sellingPrice = price)
            _productPricings.value = currentPricings
        }
    }
    
    /**
     * Calculate profit/loss for a product pricing
     */
    fun calculateProfitLoss(pricing: ProductPricing): Double {
        return pricing.sellingPrice - pricing.product.unitCost
    }
    
    /**
     * Get all product pricings
     */
    fun getProductPricings(): List<ProductPricing> {
        return _productPricings.value
    }
    
    /**
     * Reset pricing state
     */
    fun resetPricingState() {
        _productPricings.value = emptyList()
        _useCommonPrice.value = false
        _commonPrice.value = ""
    }
}



package com.humblecoders.aromex_android_windows.presentation.viewmodel

import com.humblecoders.aromex_android_windows.data.repository.EntityRepository
import com.humblecoders.aromex_android_windows.data.repository.PurchaseRepository
import com.humblecoders.aromex_android_windows.domain.model.AdjustmentUnit
import com.humblecoders.aromex_android_windows.domain.model.Entity
import com.humblecoders.aromex_android_windows.domain.model.MiddlemanPaymentCalculations
import com.humblecoders.aromex_android_windows.domain.model.MiddleTransactionType
import com.humblecoders.aromex_android_windows.domain.model.OrderType
import com.humblecoders.aromex_android_windows.domain.model.PaymentMethods
import com.humblecoders.aromex_android_windows.domain.model.Product
import com.humblecoders.aromex_android_windows.domain.model.PurchaseItem
import com.humblecoders.aromex_android_windows.domain.model.PurchaseSale
import com.humblecoders.aromex_android_windows.domain.model.Service
import com.humblecoders.aromex_android_windows.presentation.ui.PurchaseValidationResult
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

/**
 * Data class to hold purchase calculation results.
 * All calculation values are computed and stored here for reuse.
 */
data class PurchaseCalculations(
    val subtotal: Double = 0.0,
    val gstAmount: Double = 0.0,
    val pstAmount: Double = 0.0,
    val adjustmentAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val totalPayment: Double = 0.0,
    val remaining: Double = 0.0,
    val isOverpayment: Boolean = false
)

/**
 * ViewModel for Purchase screen.
 * Uses the shared EntityRepository singleton to access entities.
 * No need to start/stop listeners - the repository manages that.
 */
class PurchaseViewModel(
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
     * Filter entities by type (e.g., SUPPLIER for purchase screen)
     */
    fun getEntitiesByType(type: com.humblecoders.aromex_android_windows.domain.model.EntityType): List<Entity> {
        return entities.value.filter { it.type == type }
    }
    
    /**
     * Calculate purchase totals based on products, taxes, and payments.
     * This is a common calculation function that can be used by both Android and Windows.
     * 
     * @param products List of products in the purchase
     * @param gstPercent GST percentage as string (e.g., "5" for 5%)
     * @param pstPercent PST percentage as string (e.g., "7" for 7%)
     * @param adjustmentAmount Adjustment amount as string
     * @param adjustmentType "Discount" (negative) or "Receive" (positive)
     * @param cashAmount Cash payment amount as string
     * @param bankAmount Bank transfer payment amount as string (may include "$" prefix)
     * @param cardAmount Credit card payment amount as string (may include "$" prefix)
     * @return PurchaseCalculations object with all calculated values
     */
    fun calculatePurchaseTotals(
        products: List<Product>,
        gstPercent: String,
        pstPercent: String,
        adjustmentAmount: String,
        adjustmentType: String,
        cashAmount: String,
        bankAmount: String,
        cardAmount: String
    ): PurchaseCalculations {
        // Calculate subtotal from products
        val subtotal = products.sumOf { it.unitCost }
        
        // Calculate tax amounts
        val gstPercentValue = gstPercent.toDoubleOrNull() ?: 0.0
        val pstPercentValue = pstPercent.toDoubleOrNull() ?: 0.0
        val gstAmount = subtotal * gstPercentValue / 100.0
        val pstAmount = subtotal * pstPercentValue / 100.0
        
        // Calculate adjustment (negative for discount, positive for receive)
        val adjustmentValue = adjustmentAmount.toDoubleOrNull() ?: 0.0
        val adjustmentFinal = if (adjustmentType == "Discount") -adjustmentValue else adjustmentValue
        
        // Calculate grand total
        val grandTotal = subtotal + gstAmount + pstAmount + adjustmentFinal
        
        // Calculate total payment (remove "$" prefix if present)
        val cashValue = cashAmount.toDoubleOrNull() ?: 0.0
        val bankValue = bankAmount.replace("$", "").toDoubleOrNull() ?: 0.0
        val cardValue = cardAmount.replace("$", "").toDoubleOrNull() ?: 0.0
        val totalPayment = cashValue + bankValue + cardValue
        
        // Calculate remaining amount
        val remaining = grandTotal - totalPayment
        
        // Check for overpayment
        val isOverpayment = totalPayment > grandTotal && grandTotal > 0
        
        return PurchaseCalculations(
            subtotal = subtotal,
            gstAmount = gstAmount,
            pstAmount = pstAmount,
            adjustmentAmount = adjustmentFinal,
            grandTotal = grandTotal,
            totalPayment = totalPayment,
            remaining = remaining,
            isOverpayment = isOverpayment
        )
    }
    
    /**
     * Calculate subtotal only (for simple calculations without taxes).
     * 
     * @param products List of products
     * @return Subtotal amount
     */
    fun calculateSubtotal(products: List<Product>): Double {
        return products.sumOf { it.unitCost }
    }
    
    /**
     * Calculate total payment from payment amounts.
     * 
     * @param cashAmount Cash payment amount as string
     * @param bankAmount Bank transfer payment amount as string (may include "$" prefix)
     * @param cardAmount Credit card payment amount as string (may include "$" prefix)
     * @return Total payment amount
     */
    fun calculateTotalPayment(
        cashAmount: String,
        bankAmount: String,
        cardAmount: String
    ): Double {
        val cashValue = cashAmount.toDoubleOrNull() ?: 0.0
        val bankValue = bankAmount.replace("$", "").toDoubleOrNull() ?: 0.0
        val cardValue = cardAmount.replace("$", "").toDoubleOrNull() ?: 0.0
        return cashValue + bankValue + cardValue
    }
    
    /**
     * Calculate middleman payment totals and auto-calculate credit.
     * 
     * @param totalAmount Middleman total amount as string
     * @param cashAmount Cash payment amount as string
     * @param bankAmount Bank payment amount as string
     * @param cardAmount Card payment amount as string
     * @param creditAmount Current credit amount as string (may be manually edited)
     * @param isCreditManuallyEdited Whether credit was manually edited (if true, don't auto-update)
     * @return MiddlemanPaymentCalculations object with all calculated values
     */
    fun calculateMiddlemanPayment(
        totalAmount: String,
        cashAmount: String,
        bankAmount: String,
        cardAmount: String,
        creditAmount: String,
        isCreditManuallyEdited: Boolean = false
    ): MiddlemanPaymentCalculations {
        val total = totalAmount.toDoubleOrNull() ?: 0.0
        val cash = cashAmount.toDoubleOrNull() ?: 0.0
        val bank = bankAmount.toDoubleOrNull() ?: 0.0
        val card = cardAmount.toDoubleOrNull() ?: 0.0
        val credit = creditAmount.toDoubleOrNull() ?: 0.0
        
        // Calculate remaining credit (total amount minus cash, bank, card)
        val calculatedCredit = if (total > 0) {
            maxOf(0.0, total - cash - bank - card)
        } else {
            0.0
        }
        
        // Use calculated credit if not manually edited, otherwise use provided credit
        val finalCredit = if (isCreditManuallyEdited) credit else calculatedCredit
        
        val totalPayment = cash + bank + card + finalCredit
        
        // Check for overpayment
        val isOverpayment = totalPayment > total && total > 0
        
        return MiddlemanPaymentCalculations(
            totalAmount = total,
            cash = cash,
            bank = bank,
            card = card,
            credit = finalCredit,
            totalPayment = totalPayment,
            calculatedCredit = calculatedCredit,
            isOverpayment = isOverpayment
        )
    }
    
    /**
     * Get auto-calculated credit amount for middleman payment.
     * This is used when amount is first set or when cash/bank/card change.
     * 
     * @param totalAmount Middleman total amount as string
     * @param cashAmount Cash payment amount as string
     * @param bankAmount Bank payment amount as string
     * @param cardAmount Card payment amount as string
     * @return Auto-calculated credit amount as formatted string, or empty string if total is 0
     */
    fun getAutoCalculatedCredit(
        totalAmount: String,
        cashAmount: String,
        bankAmount: String,
        cardAmount: String
    ): String {
        val total = totalAmount.toDoubleOrNull() ?: 0.0
        val cash = cashAmount.toDoubleOrNull() ?: 0.0
        val bank = bankAmount.toDoubleOrNull() ?: 0.0
        val card = cardAmount.toDoubleOrNull() ?: 0.0
        
        if (total > 0) {
            val calculatedCredit = maxOf(0.0, total - cash - bank - card)
            return String.format("%.2f", calculatedCredit)
        }
        return ""
    }
    
    /**
     * Check if middleman payment is increasing (for overpayment dialog trigger).
     * 
     * @param currentTotalPayment Current total payment amount
     * @param previousTotalPayment Previous total payment amount
     * @return True if payment is increasing
     */
    fun isMiddlemanPaymentIncreasing(
        currentTotalPayment: Double,
        previousTotalPayment: Double
    ): Boolean {
        return currentTotalPayment > previousTotalPayment
    }
    
    /**
     * Check if purchase payment is increasing (for overpayment dialog trigger).
     * 
     * @param currentTotalPayment Current total payment amount
     * @param previousTotalPayment Previous total payment amount
     * @return True if payment is increasing
     */
    fun isPurchasePaymentIncreasing(
        currentTotalPayment: Double,
        previousTotalPayment: Double
    ): Boolean {
        return currentTotalPayment > previousTotalPayment
    }
    
    /**
     * Check if middleman credit should be auto-populated.
     * Credit should be auto-populated when amount is set and no other payments are entered.
     * 
     * @param totalAmount Middleman total amount as string
     * @param cashAmount Cash payment amount as string
     * @param bankAmount Bank payment amount as string
     * @param cardAmount Card payment amount as string
     * @return True if credit should be auto-populated
     */
    fun shouldAutoPopulateMiddlemanCredit(
        totalAmount: String,
        cashAmount: String,
        bankAmount: String,
        cardAmount: String
    ): Boolean {
        val total = totalAmount.toDoubleOrNull() ?: 0.0
        val cash = cashAmount.toDoubleOrNull() ?: 0.0
        val bank = bankAmount.toDoubleOrNull() ?: 0.0
        val card = cardAmount.toDoubleOrNull() ?: 0.0
        
        return total > 0 && cash == 0.0 && bank == 0.0 && card == 0.0
    }
    
    /**
     * Check if middleman credit should be auto-updated based on cash/bank/card changes.
     * 
     * @param totalAmount Middleman total amount as string
     * @return True if credit should be auto-updated
     */
    fun shouldAutoUpdateMiddlemanCredit(totalAmount: String): Boolean {
        val total = totalAmount.toDoubleOrNull() ?: 0.0
        return total > 0
    }
    
    /**
     * Validate purchase payment fields.
     * Wraps PurchaseValidationResult.validate() to keep validation logic accessible from ViewModel.
     * 
     * @param selectedSupplier The selected supplier entity (null if not selected)
     * @param gstPercent GST percentage string (empty if not entered)
     * @param pstPercent PST percentage string (empty if not entered)
     * @param isMiddlemanPaymentEnabled Whether middleman payment checkbox is enabled
     * @param selectedMiddleman The selected middleman entity (null if not selected)
     * @param middlemanAmount Middleman payment amount string (empty if not entered)
     * @return PurchaseValidationResult with validation status and missing fields list
     */
    fun validatePurchasePayment(
        selectedSupplier: Entity?,
        gstPercent: String,
        pstPercent: String,
        isMiddlemanPaymentEnabled: Boolean,
        selectedMiddleman: Entity?,
        middlemanAmount: String
    ): PurchaseValidationResult {
        return PurchaseValidationResult.validate(
            selectedSupplier = selectedSupplier,
            gstPercent = gstPercent,
            pstPercent = pstPercent,
            isMiddlemanPaymentEnabled = isMiddlemanPaymentEnabled,
            selectedMiddleman = selectedMiddleman,
            middlemanAmount = middlemanAmount
        )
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
    
    /**
     * Helper function to check if a product is a service
     */
    private fun isService(product: Product): Boolean {
        return product.status.equals("Service", ignoreCase = true) ||
                product.modelName.equals("Service", ignoreCase = true) ||
                product.modelName.equals("Service Item", ignoreCase = true)
    }
    
    /**
     * Confirms purchase payment and saves the transaction to Firestore.
     * Creates a Purchase_Sale document and saves products to Products collection.
     * 
     * @param addedProducts All products (including services) added to the purchase
     * @param selectedSupplier The selected supplier entity
     * @param orderNumber The order number (e.g., "ORD - 1")
     * @param gstPercent GST percentage as string
     * @param pstPercent PST percentage as string
     * @param adjustmentAmount Adjustment amount as string
     * @param adjustmentType "Discount" or "Receive"
     * @param cashAmount Cash payment amount as string
     * @param bankAmount Bank payment amount as string
     * @param cardAmount Credit card payment amount as string
     * @param notes Notes for the transaction
     * @param isMiddlemanPaymentEnabled Whether middleman payment is enabled
     * @param selectedMiddleman The selected middleman entity (if applicable)
     * @param middlemanAmount Middleman amount as string
     * @param middlemanBalanceType "Give" or "Receive"
     * @param middlemanCashAmount Middleman cash amount as string
     * @param middlemanBankAmount Middleman bank amount as string
     * @param middlemanCardAmount Middleman card amount as string
     * @param middlemanCreditAmount Middleman credit amount as string
     * @return Result containing the Purchase_Sale document ID or error
     */
    suspend fun confirmPurchasePayment(
        addedProducts: List<Product>,
        selectedSupplier: Entity,
        orderNumber: String,
        gstPercent: String,
        pstPercent: String,
        adjustmentAmount: String,
        adjustmentType: String,
        cashAmount: String,
        bankAmount: String,
        cardAmount: String,
        notes: String,
        selectedDateTimestamp: Long, // Timestamp combining selected date with current time
        isMiddlemanPaymentEnabled: Boolean = false,
        selectedMiddleman: Entity? = null,
        middlemanAmount: String = "",
        middlemanBalanceType: String = "Receive",
        middlemanCashAmount: String = "",
        middlemanBankAmount: String = "",
        middlemanCardAmount: String = "",
        middlemanCreditAmount: String = ""
    ): Result<String> {
        return try {
            // Separate products and services
            val products = addedProducts.filter { !isService(it) }
            val services = addedProducts.filter { isService(it) }
            
            // Calculate totals
            val itemsTotalWithoutTax = products.sumOf { it.unitCost }
            val serviceTotalWithoutTax = services.sumOf { it.unitCost }
            val subTotalWithoutTax = itemsTotalWithoutTax + serviceTotalWithoutTax
            
            val gstPercentValue = gstPercent.toDoubleOrNull() ?: 0.0
            val pstPercentValue = pstPercent.toDoubleOrNull() ?: 0.0
            val gstAmount = subTotalWithoutTax * gstPercentValue / 100.0
            val pstAmount = subTotalWithoutTax * pstPercentValue / 100.0
            
            val adjustmentValue = adjustmentAmount.toDoubleOrNull() ?: 0.0
            val adjustmentFinal = if (adjustmentType == "Discount") -adjustmentValue else adjustmentValue
            val adjustmentUnit = if (adjustmentType == "Discount") AdjustmentUnit.DISCOUNT else AdjustmentUnit.RECEIVE
            
            val grandTotal = subTotalWithoutTax + gstAmount + pstAmount + adjustmentFinal
            
            // Payment methods (negative if we have to give, positive if we have to receive)
            // For purchase: we pay supplier, so amounts are negative (we give money)
            val cashValue = cashAmount.toDoubleOrNull() ?: 0.0
            val bankValue = bankAmount.replace("$", "").toDoubleOrNull() ?: 0.0
            val cardValue = cardAmount.replace("$", "").toDoubleOrNull() ?: 0.0
            val creditValue = grandTotal - cashValue - bankValue - cardValue // Remaining amount is credit
            val totalPaid = cashValue + bankValue + cardValue
            
            val paymentMethods = PaymentMethods(
                bank = -bankValue, // Negative for purchase (we give)
                cash = -cashValue, // Negative for purchase (we give)
                creditCard = -cardValue, // Negative for purchase (we give)
                credit = -creditValue, // Negative for purchase (we give)
                totalPaid = -totalPaid // Negative for purchase (we give)
            )
            
            // Convert services to Service objects
            val serviceList = services.map { service ->
                Service(
                    serviceName = service.brandName, // Service name is stored in brandName
                    serviceAmount = service.unitCost
                )
            }
            
            // Generate transaction ID
            val transactionId = UUID.randomUUID().toString()
            
            // Extract order number (remove "ORD - " prefix if present, otherwise use as is)
            val orderNumberValue = if (orderNumber.startsWith("ORD - ")) {
                orderNumber.substring(6).trim()
            } else {
                orderNumber
            }
            
            // Create items list with itemId and itemName (will be populated with actual product IDs after saving)
            // For now, create placeholder items - they will be updated in the repository with actual IDs
            val itemsList: List<PurchaseItem> = products.map { product ->
                // Create item name with full details separated by commas
                val itemDetails = mutableListOf<String>()
                
                if (product.brandName.isNotBlank()) itemDetails.add(product.brandName)
                if (product.modelName.isNotBlank()) itemDetails.add(product.modelName)
                
                // Add capacity with unit if available
                val capacityStr = if (product.capacity.isNotBlank()) {
                    if (product.capacityUnit.isNotBlank()) {
                        "${product.capacity} ${product.capacityUnit}"
                    } else {
                        product.capacity
                    }
                } else ""
                if (capacityStr.isNotBlank()) itemDetails.add(capacityStr)
                
                if (product.carrierName.isNotBlank()) itemDetails.add(product.carrierName)
                if (product.colorName.isNotBlank()) itemDetails.add(product.colorName)
                if (product.IMEI.isNotBlank()) itemDetails.add(product.IMEI)
                if (product.status.isNotBlank()) itemDetails.add(product.status)
                if (product.storageLocation.isNotBlank()) itemDetails.add(product.storageLocation)
                
                val itemName = itemDetails.joinToString(", ")
                
                PurchaseItem(
                    itemId = "", // Will be set after product is saved
                    itemName = itemName
                )
            }
            
            // Build PurchaseSale object
            val purchaseSale = PurchaseSale(
                adjustmentAmount = adjustmentFinal,
                adjustmentUnit = adjustmentUnit,
                grandTotal = grandTotal,
                gstAmount = gstAmount,
                gstPercent = gstPercentValue,
                notes = notes,
                orderNumber = orderNumberValue, // Store only the number
                paymentMethods = paymentMethods,
                pstAmount = pstAmount,
                pstPercent = pstPercentValue,
                items = itemsList, // Items with itemName (itemId will be set in repository)
                services = serviceList,
                serviceTotalWithoutTax = serviceTotalWithoutTax,
                itemsTotalWithoutTax = itemsTotalWithoutTax,
                subTotalWithoutTax = subTotalWithoutTax,
                entityId = selectedSupplier.id,
                entityName = selectedSupplier.name,
                transactionId = transactionId,
                orderType = OrderType.PURCHASE,
                soldAtProfitWithTax = null,
                soldAtProfitWithoutTax = null,
                middlemanId = if (isMiddlemanPaymentEnabled && selectedMiddleman != null) selectedMiddleman.id else null,
                middlemanName = if (isMiddlemanPaymentEnabled && selectedMiddleman != null) selectedMiddleman.name else null,
                middlemanPaymentMethods = if (isMiddlemanPaymentEnabled && selectedMiddleman != null) {
                    val middlemanCash = middlemanCashAmount.toDoubleOrNull() ?: 0.0
                    val middlemanBank = middlemanBankAmount.toDoubleOrNull() ?: 0.0
                    val middlemanCard = middlemanCardAmount.toDoubleOrNull() ?: 0.0
                    val middlemanCredit = middlemanCreditAmount.toDoubleOrNull() ?: 0.0
                    val middlemanTotal = middlemanCash + middlemanBank + middlemanCard + middlemanCredit
                    
                    // For middleman: positive if we receive, negative if we give
                    val sign = if (middlemanBalanceType == "Receive") 1.0 else -1.0
                    PaymentMethods(
                        bank = middlemanBank * sign,
                        cash = middlemanCash * sign,
                        creditCard = middlemanCard * sign,
                        credit = middlemanCredit * sign,
                        totalPaid = middlemanTotal * sign
                    )
                } else null,
                middleTransactionType = if (isMiddlemanPaymentEnabled && selectedMiddleman != null) {
                    if (middlemanBalanceType == "Give") MiddleTransactionType.GIVE else MiddleTransactionType.RECEIVE
                } else null,
                middlemanAmount = if (isMiddlemanPaymentEnabled && selectedMiddleman != null) {
                    middlemanAmount.toDoubleOrNull() ?: 0.0
                } else null,
                transactionAt = "" // Will be formatted in repository
            )
            
            // Save to Firestore (products will be saved and their IDs will be added to items array)
            purchaseRepository.savePurchaseSale(purchaseSale, products, selectedDateTimestamp)
        } catch (e: Exception) {
            println("[PurchaseViewModel] ❌ Error confirming purchase payment: ${e.message}")
            Result.failure(e)
        }
    }
}


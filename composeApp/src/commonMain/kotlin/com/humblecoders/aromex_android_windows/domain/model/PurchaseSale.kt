package com.humblecoders.aromex_android_windows.domain.model

/**
 * Enum for adjustment unit type
 */
enum class AdjustmentUnit {
    DISCOUNT,
    RECEIVE
}

/**
 * Enum for order type
 */
enum class OrderType {
    PURCHASE,
    SALE
}

/**
 * Enum for middleman transaction type
 */
enum class MiddleTransactionType {
    GIVE,
    RECEIVE
}

/**
 * Data class representing an item in a purchase/sale transaction
 */
data class PurchaseItem(
    val itemId: String,
    val itemName: String
)

/**
 * Data class representing a service in a purchase/sale transaction
 */
data class Service(
    val serviceName: String,
    val serviceAmount: Double
)

/**
 * Data class representing payment methods in a purchase/sale transaction
 */
data class PaymentMethods(
    val bank: Double = 0.0,
    val cash: Double = 0.0,
    val creditCard: Double = 0.0,
    val credit: Double = 0.0,
    val totalPaid: Double = 0.0
)

/**
 * Data class representing a Purchase/Sale transaction
 */
data class PurchaseSale(
    val adjustmentAmount: Double,
    val adjustmentUnit: AdjustmentUnit,
    val grandTotal: Double,
    val gstAmount: Double,
    val gstPercent: Double,
    val notes: String,
    val orderNumber: String,
    val paymentMethods: PaymentMethods,
    val pstAmount: Double,
    val pstPercent: Double,
    val items: List<PurchaseItem>, // Array of items with itemId and itemName
    val services: List<Service>,
    val serviceTotalWithoutTax: Double,
    val itemsTotalWithoutTax: Double,
    val subTotalWithoutTax: Double,
    val entityId: String, // Reference from Entity collection
    val entityName: String, // Fallback
    val transactionId: String,
    val orderType: OrderType,
    val soldAtProfitWithTax: Double? = null,
    val soldAtProfitWithoutTax: Double? = null,
    val middlemanId: String? = null, // Reference from Entity
    val middlemanName: String? = null,
    val middlemanPaymentMethods: PaymentMethods? = null,
    val middleTransactionType: MiddleTransactionType? = null,
    val middlemanAmount: Double? = null,
    val transactionAt: String = "" // Formatted timestamp: "January 09, 2026 at 1:05:33 AM UTC+5:30"
)



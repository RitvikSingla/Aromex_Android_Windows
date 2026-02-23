package com.humblecoders.aromex_android_windows.domain.model

/**
 * Data class to hold middleman payment calculation results.
 */
data class MiddlemanPaymentCalculations(
    val totalAmount: Double = 0.0,
    val cash: Double = 0.0,
    val bank: Double = 0.0,
    val card: Double = 0.0,
    val credit: Double = 0.0,
    val totalPayment: Double = 0.0,
    val calculatedCredit: Double = 0.0, // Auto-calculated credit based on other payments
    val isOverpayment: Boolean = false
)


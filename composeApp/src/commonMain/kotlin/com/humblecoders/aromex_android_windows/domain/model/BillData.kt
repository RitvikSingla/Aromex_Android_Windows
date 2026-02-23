package com.humblecoders.aromex_android_windows.domain.model

import java.util.Date

/**
 * Data class representing bill item (phone or service)
 */
data class BillItem(
    val itemType: String, // "phone" or "service"
    val description: String,
    val imei: String,
    val unitCost: Double,
    val total: Double,
    // Phone-specific fields
    val brand: String? = null,
    val model: String? = null,
    val capacity: String? = null,
    val capacityUnit: String? = null,
    val color: String? = null,
    val carrier: String? = null
)

/**
 * Data class representing purchase bill data for HTML generation
 */
data class PurchaseBillData(
    val id: String,
    val transactionDate: Date,
    val orderNumber: Int,
    val subtotal: Double,
    val gstPercentage: Double,
    val gstAmount: Double,
    val pstPercentage: Double,
    val pstAmount: Double,
    val adjustmentAmount: Double,
    val adjustmentUnit: String,
    val grandTotal: Double,
    val notes: String,
    val purchasedPhones: List<BillItem>,
    val services: List<BillItem>,
    val paymentMethods: Map<String, Double>, // cash, bank, creditCard, totalPaid, remainingCredit
    val supplierName: String,
    val supplierPhone: String? = null,
    val supplierAddress: String? = null,
    val middlemanName: String? = null,
    val middlemanPayment: Map<String, Double>? = null,
    // Company info
    val businessName: String = "AROMEX",
    val companyAddress: String? = null,
    val companyEmail: String? = null,
    val companyPhone: String? = null
)


package com.humblecoders.aromex_android_windows.domain.model

/**
 * Represents a row in the device table (Device, Price, Status columns)
 */
data class DeviceRow(
    val deviceLabel: String,
    val priceLabel: String,
    val status: String
)

/**
 * Represents the complete table data with all columns for cascading filter display
 */
data class ProductTableData(
    val brandColumn: List<String>,
    val modelColumn: List<String>,
    val capacityColumn: List<String>,
    val colorColumn: List<String>,
    val deviceColumn: List<String>,
    val priceColumn: List<String>,
    val statusColumn: List<String>,
    val maxRows: Int
)


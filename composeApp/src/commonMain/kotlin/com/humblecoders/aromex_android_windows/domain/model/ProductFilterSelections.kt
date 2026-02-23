package com.humblecoders.aromex_android_windows.domain.model

/**
 * Represents the filter selections for cascading product filtering
 */
data class ProductFilterSelections(
    val brand: String? = null,
    val model: String? = null,
    val capacity: String? = null,
    val color: String? = null
)


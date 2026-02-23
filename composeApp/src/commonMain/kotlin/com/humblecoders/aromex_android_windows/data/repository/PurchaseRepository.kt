package com.humblecoders.aromex_android_windows.data.repository

import com.humblecoders.aromex_android_windows.domain.model.Entity
import com.humblecoders.aromex_android_windows.domain.model.Product
import com.humblecoders.aromex_android_windows.domain.model.PurchaseSale
import kotlinx.coroutines.flow.Flow

interface PurchaseRepository {
    fun getAllEntities(): Flow<List<Entity>>
    
    /**
     * Fetches the maximum order number from the maxOrderNumber collection.
     * @return Result containing the max order number (Int) or error
     */
    suspend fun fetchMaxOrderNumber(): Result<Int>
    
    /**
     * Saves a purchase/sale transaction to Firestore.
     * Creates a document in Purchase_Sale collection and saves products to Products collection.
     * Uses Firebase transaction to ensure atomicity.
     * 
     * @param purchaseSale The purchase/sale data to save
     * @param products List of products to save to Products collection (only non-service products)
     * @param selectedDateTimestamp Timestamp combining selected date with current time
     * @return Result containing the document ID of the created Purchase_Sale document or error
     */
    suspend fun savePurchaseSale(
        purchaseSale: PurchaseSale,
        products: List<Product>,
        selectedDateTimestamp: Long
    ): Result<String>
}


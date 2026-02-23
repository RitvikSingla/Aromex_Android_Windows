package com.humblecoders.aromex_android_windows.data.repository

import com.humblecoders.aromex_android_windows.domain.model.PurchaseBillData
import java.util.Date

interface BillRepository {
    /**
     * Loads a purchase document from Firestore by ID
     * @param purchaseId The document ID
     * @param isSale Whether this is a sale (true) or purchase (false)
     * @return Result containing PurchaseBillData or error
     */
    suspend fun loadPurchaseBill(purchaseId: String, isSale: Boolean): Result<PurchaseBillData>
    
    /**
     * Loads company information from Data collection
     * @return Map with keys: businessName, address, email, phone
     */
    suspend fun loadCompanyInfo(): Result<Map<String, String?>>
}


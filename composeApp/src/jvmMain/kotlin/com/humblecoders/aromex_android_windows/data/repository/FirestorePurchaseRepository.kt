package com.humblecoders.aromex_android_windows.data.repository

import com.google.cloud.firestore.DocumentSnapshot
import com.google.cloud.firestore.EventListener
import com.google.cloud.firestore.Firestore
import com.google.cloud.firestore.QuerySnapshot
import com.google.cloud.firestore.Transaction
import com.humblecoders.aromex_android_windows.domain.model.BalanceType
import com.humblecoders.aromex_android_windows.domain.model.Entity
import com.humblecoders.aromex_android_windows.domain.model.EntityType
import com.humblecoders.aromex_android_windows.domain.model.Product
import com.humblecoders.aromex_android_windows.domain.model.PurchaseSale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class FirestorePurchaseRepository(
    private val firestore: Firestore
) : PurchaseRepository {
    
    override suspend fun fetchMaxOrderNumber(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val document: DocumentSnapshot = firestore.collection("Data")
                .document("maxOrderNumber")
                .get()
                .get()
            
            if (document.data == null) {
                // If document doesn't exist, return 0 as default
                return@withContext Result.success(0)
            }
            
            val data = document.data
            // Field name is the same as document name: "maxOrderNumber"
            val maxOrderNumber = (data?.get("maxOrderNumber") as? Number)?.toInt() ?: 0
            
            Result.success(maxOrderNumber)
        } catch (e: Exception) {
            println("[FirestorePurchaseRepository] ❌ Error fetching maxOrderNumber: ${e.message}")
            Result.failure(e)
        }
    }
    
    override fun getAllEntities(): Flow<List<Entity>> = callbackFlow {
        val listener = firestore.collection("Entities")
            .addSnapshotListener(EventListener<QuerySnapshot> { snapshot, error ->
                if (error != null) {
                    println("Error listening to Entities collection: ${error.message}")
                    trySend(emptyList())
                    return@EventListener
                }
                
                val entities = mutableListOf<Entity>()
                if (snapshot != null) {
                    snapshot.documents.forEach { document ->
                        try {
                            val data = document.data
                            val typeString = data?.get("type") as? String ?: ""
                            val type = try {
                                EntityType.valueOf(typeString)
                            } catch (e: IllegalArgumentException) {
                                EntityType.CUSTOMER // Default fallback
                            }
                            
                            val balance = (data?.get("balance") as? Number)?.toDouble() ?: 0.0
                            val balanceType = if (balance < 0) BalanceType.TO_GIVE else BalanceType.TO_RECEIVE
                            
                            val entity = Entity(
                                id = document.id,
                                type = type,
                                name = data?.get("name") as? String ?: "",
                                phone = data?.get("phone") as? String ?: "",
                                email = data?.get("email") as? String ?: "",
                                address = data?.get("address") as? String ?: "",
                                notes = data?.get("notes") as? String ?: "",
                                balance = balance,
                                balanceType = balanceType
                            )
                            entities.add(entity)
                        } catch (e: Exception) {
                            println("Error parsing entity document ${document.id}: ${e.message}")
                        }
                    }
                }
                
                trySend(entities)
            })
        
        awaitClose {
            listener.remove()
        }
    }
    
    override suspend fun savePurchaseSale(
        purchaseSale: PurchaseSale,
        products: List<Product>,
        selectedDateTimestamp: Long
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Use Firebase transaction to ensure atomicity
            // IMPORTANT: All reads must be executed before all writes in Firestore transactions
            val result = firestore.runTransaction { transaction: Transaction ->
                // ========== STEP 1: ALL READS FIRST ==========
                // Read maxOrderNumber first (before any writes)
                val maxOrderNumberRef = firestore.collection("Data").document("maxOrderNumber")
                val maxOrderNumberDoc: DocumentSnapshot = transaction.get(maxOrderNumberRef).get()
                val currentMax = if (maxOrderNumberDoc.data != null) {
                    (maxOrderNumberDoc.get("maxOrderNumber") as? Number)?.toInt() ?: 0
                } else {
                    0
                }
                
                // Read supplier entity to get current balance (before any writes)
                val supplierRef = firestore.collection("Entities").document(purchaseSale.entityId)
                val supplierDoc: DocumentSnapshot = transaction.get(supplierRef).get()
                val currentBalance = if (supplierDoc.data != null) {
                    (supplierDoc.get("balance") as? Number)?.toDouble() ?: 0.0
                } else {
                    0.0
                }
                
                // Read middleman entity (if present) to get current balance (before any writes)
                val middlemanRef = purchaseSale.middlemanId?.let {
                    firestore.collection("Entities").document(it)
                }
                val middlemanDoc: DocumentSnapshot? = middlemanRef?.let { transaction.get(it).get() }
                val currentMiddlemanBalance = if (middlemanDoc != null && middlemanDoc.data != null) {
                    (middlemanDoc.get("balance") as? Number)?.toDouble() ?: 0.0
                } else {
                    0.0
                }
                
                // Read user account balances (before any writes)
                val bankBalanceRef = firestore.collection("Balances").document("bank")
                val bankBalanceDoc: DocumentSnapshot = transaction.get(bankBalanceRef).get()
                val currentBankBalance = if (bankBalanceDoc.data != null) {
                    (bankBalanceDoc.get("amount") as? Number)?.toDouble() ?: 0.0
                } else {
                    0.0
                }
                
                val cashBalanceRef = firestore.collection("Balances").document("cash")
                val cashBalanceDoc: DocumentSnapshot = transaction.get(cashBalanceRef).get()
                val currentCashBalance = if (cashBalanceDoc.data != null) {
                    (cashBalanceDoc.get("amount") as? Number)?.toDouble() ?: 0.0
                } else {
                    0.0
                }
                
                val creditCardBalanceRef = firestore.collection("Balances").document("creditCard")
                val creditCardBalanceDoc: DocumentSnapshot = transaction.get(creditCardBalanceRef).get()
                val currentCreditCardBalance = if (creditCardBalanceDoc.data != null) {
                    (creditCardBalanceDoc.get("amount") as? Number)?.toDouble() ?: 0.0
                } else {
                    0.0
                }
                
                // ========== STEP 2: ALL WRITES AFTER READS ==========
                // Create Purchase_Sale document with auto-generated ID
                val purchaseSaleRef = firestore.collection("Purchase_Sale").document()
                
                // Prepare product references and IDs (document IDs are generated immediately)
                val productRefs = products.map { firestore.collection("Products").document() }
                val productIds = productRefs.map { it.id }
                
                // Create items array with itemId and itemName
                val itemsArray = products.mapIndexed { index, product ->
                    val productId = productIds[index]
                    val itemName = purchaseSale.items.getOrNull(index)?.itemName 
                        ?: if (product.IMEI.isNotBlank()) {
                            "${product.brandName} ${product.modelName} - ${product.IMEI}"
                        } else {
                            "${product.brandName} ${product.modelName}"
                        }
                    mapOf(
                        "itemId" to productId,
                        "itemName" to itemName
                    )
                }
                
                // Convert PurchaseSale to Firestore map
                val purchaseSaleMap = mutableMapOf<String, Any?>(
                    "adjustmentAmount" to purchaseSale.adjustmentAmount,
                    "adjustmentUnit" to purchaseSale.adjustmentUnit.name,
                    "grandTotal" to purchaseSale.grandTotal,
                    "gstAmount" to purchaseSale.gstAmount,
                    "gstPercent" to purchaseSale.gstPercent,
                    "notes" to purchaseSale.notes,
                    "orderNumber" to purchaseSale.orderNumber, // Already contains only the number
                    "paymentMethods" to mapOf(
                        "bank" to purchaseSale.paymentMethods.bank,
                        "cash" to purchaseSale.paymentMethods.cash,
                        "creditCard" to purchaseSale.paymentMethods.creditCard,
                        "credit" to purchaseSale.paymentMethods.credit,
                        "totalPaid" to purchaseSale.paymentMethods.totalPaid
                    ),
                    "pstAmount" to purchaseSale.pstAmount,
                    "pstPercent" to purchaseSale.pstPercent,
                    "items" to itemsArray, // Array of objects with itemId and itemName
                    "services" to purchaseSale.services.map { service ->
                        mapOf(
                            "serviceName" to service.serviceName,
                            "serviceAmount" to service.serviceAmount
                        )
                    },
                    "serviceTotalWithoutTax" to purchaseSale.serviceTotalWithoutTax,
                    "itemsTotalWithoutTax" to purchaseSale.itemsTotalWithoutTax,
                    "subTotalWithoutTax" to purchaseSale.subTotalWithoutTax,
                    "entityId" to purchaseSale.entityId,
                    "entityName" to purchaseSale.entityName,
                    "transactionId" to purchaseSale.transactionId,
                    "transactionAt" to formatTimestamp(selectedDateTimestamp), // Formatted timestamp: "January 09, 2026 at 1:05:33 AM UTC+5:30"
                    "orderType" to purchaseSale.orderType.name,
                    "soldAtProfitWithTax" to purchaseSale.soldAtProfitWithTax,
                    "soldAtProfitWithoutTax" to purchaseSale.soldAtProfitWithoutTax
                )
                
                // Add middleman fields if present
                purchaseSale.middlemanId?.let { purchaseSaleMap["middlemanId"] = it }
                purchaseSale.middlemanName?.let { purchaseSaleMap["middlemanName"] = it }
                purchaseSale.middlemanPaymentMethods?.let { methods ->
                    purchaseSaleMap["middlemanPaymentMethods"] = mapOf(
                        "bank" to methods.bank,
                        "cash" to methods.cash,
                        "creditCard" to methods.creditCard,
                        "credit" to methods.credit,
                        "totalPaid" to methods.totalPaid
                    )
                }
                purchaseSale.middleTransactionType?.let { purchaseSaleMap["middleTransactionType"] = it.name }
                purchaseSale.middlemanAmount?.let { purchaseSaleMap["middlemanAmount"] = it }
                
                // Save products to Products collection
                val timestamp = formatTimestamp(System.currentTimeMillis())
                products.forEachIndexed { index, product ->
                    val productRef = productRefs[index]
                    val productMap = mapOf(
                        "brandId" to product.brandId,
                        "brandName" to product.brandName,
                        "capacityId" to product.capacityId,
                        "capacity" to product.capacity,
                        "capacityUnit" to product.capacityUnit,
                        "carrierId" to product.carrierId,
                        "carrierName" to product.carrierName,
                        "colorId" to product.colorId,
                        "colorName" to product.colorName,
                        "IMEI" to product.IMEI,
                        "modelId" to product.modelId,
                        "modelName" to product.modelName,
                        "status" to product.status,
                        "storageLocationId" to product.storageLocationId,
                        "storageLocation" to product.storageLocation,
                        "unitCost" to product.unitCost,
                        "soldAtPrice" to product.soldAtPrice,
                        "isSold" to product.isSold,
                        "soldAtProfit" to product.soldAtProfit,
                        "updatedAt" to timestamp
                    )
                    transaction.set(productRef, productMap)
                }
                
                // Save Purchase_Sale document
                transaction.set(purchaseSaleRef, purchaseSaleMap)
                
                // Update maxOrderNumber
                transaction.set(maxOrderNumberRef, mapOf("maxOrderNumber" to (currentMax + 1)))
                
                // Update supplier balance if there's credit payment
                // Credit amount is negative in paymentMethods (because we're giving money in purchase)
                // We need to subtract it from supplier balance (make balance more positive/less negative)
                val creditAmount = -purchaseSale.paymentMethods.credit // Convert to positive
                if (creditAmount > 0) {
                    val newBalance = currentBalance - creditAmount
                    transaction.update(supplierRef, mapOf(
                        "balance" to newBalance,
                        "updatedAt" to formatTimestamp(System.currentTimeMillis())
                    ))
                    println("[FirestorePurchaseRepository] ✅ Updated supplier balance: $currentBalance -> $newBalance (subtracted credit: $creditAmount)")
                }
                
                // Update middleman balance using middleman credit, if middleman payment is present
                // middlemanPaymentMethods.credit already includes the correct sign based on Give/Receive:
                // - Positive for Receive (middleman owes us)
                // - Negative for Give (we owe middleman)
                val middlemanPaymentMethods = purchaseSale.middlemanPaymentMethods
                if (middlemanRef != null && middlemanPaymentMethods != null) {
                    val middlemanCreditWithSign = middlemanPaymentMethods.credit
                    if (middlemanCreditWithSign != 0.0) {
                        val newMiddlemanBalance = currentMiddlemanBalance + middlemanCreditWithSign
                        transaction.update(middlemanRef, mapOf(
                            "balance" to newMiddlemanBalance,
                            "updatedAt" to formatTimestamp(System.currentTimeMillis())
                        ))
                        println(
                            "[FirestorePurchaseRepository] ✅ Updated middleman balance: " +
                                    "$currentMiddlemanBalance -> $newMiddlemanBalance " +
                                    "(credit applied: $middlemanCreditWithSign)"
                        )
                    }
                }
                
                // Update user account balances based on payment methods
                // Purchase payment methods: bank, cash, creditCard are negative (we give money)
                // So we subtract from balances (convert negative to positive first)
                val purchaseBankAmount = -purchaseSale.paymentMethods.bank // Convert to positive
                val purchaseCashAmount = -purchaseSale.paymentMethods.cash // Convert to positive
                val purchaseCardAmount = -purchaseSale.paymentMethods.creditCard // Convert to positive
                
                // Calculate new balances after purchase payment
                var newBankBalance = currentBankBalance - purchaseBankAmount
                var newCashBalance = currentCashBalance - purchaseCashAmount
                var newCreditCardBalance = currentCreditCardBalance - purchaseCardAmount
                
                // Apply middleman payment methods if present
                // middlemanPaymentMethods already have correct signs:
                // - Negative for Give (we give money, decrease balances)
                // - Positive for Receive (we receive money, increase balances)
                if (middlemanPaymentMethods != null) {
                    // For middleman: negative means we give (decrease), positive means we receive (increase)
                    newBankBalance += middlemanPaymentMethods.bank // Already has correct sign
                    newCashBalance += middlemanPaymentMethods.cash // Already has correct sign
                    newCreditCardBalance += middlemanPaymentMethods.creditCard // Already has correct sign
                }
                
                // Update bank balance
                if (purchaseBankAmount > 0 || (middlemanPaymentMethods != null && middlemanPaymentMethods.bank != 0.0)) {
                    transaction.update(bankBalanceRef, mapOf(
                        "amount" to newBankBalance,
                        "updatedAt" to System.currentTimeMillis()
                    ))
                    println(
                        "[FirestorePurchaseRepository] ✅ Updated bank balance: " +
                                "$currentBankBalance -> $newBankBalance " +
                                "(purchase: -$purchaseBankAmount, middleman: ${middlemanPaymentMethods?.bank ?: 0.0})"
                    )
                }
                
                // Update cash balance
                if (purchaseCashAmount > 0 || (middlemanPaymentMethods != null && middlemanPaymentMethods.cash != 0.0)) {
                    transaction.update(cashBalanceRef, mapOf(
                        "amount" to newCashBalance,
                        "updatedAt" to System.currentTimeMillis()
                    ))
                    println(
                        "[FirestorePurchaseRepository] ✅ Updated cash balance: " +
                                "$currentCashBalance -> $newCashBalance " +
                                "(purchase: -$purchaseCashAmount, middleman: ${middlemanPaymentMethods?.cash ?: 0.0})"
                    )
                }
                
                // Update credit card balance
                if (purchaseCardAmount > 0 || (middlemanPaymentMethods != null && middlemanPaymentMethods.creditCard != 0.0)) {
                    transaction.update(creditCardBalanceRef, mapOf(
                        "amount" to newCreditCardBalance,
                        "updatedAt" to System.currentTimeMillis()
                    ))
                    println(
                        "[FirestorePurchaseRepository] ✅ Updated credit card balance: " +
                                "$currentCreditCardBalance -> $newCreditCardBalance " +
                                "(purchase: -$purchaseCardAmount, middleman: ${middlemanPaymentMethods?.creditCard ?: 0.0})"
                    )
                }
                
                // Return the Purchase_Sale document ID
                purchaseSaleRef.id
            }.get()
            
            println("[FirestorePurchaseRepository] ✅ Successfully saved Purchase_Sale with ID: $result")
            Result.success(result)
        } catch (e: Exception) {
            println("[FirestorePurchaseRepository] ❌ Error saving Purchase_Sale: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Helper function to format timestamp
     * Format: "January 09, 2026 at 1:05:33 AM UTC+5:30"
     */
    private fun formatTimestamp(timestamp: Long): String {
        val dateFormat = java.text.SimpleDateFormat("MMMM dd, yyyy 'at' h:mm:ss a 'UTC'XXX", java.util.Locale.ENGLISH)
        val formatted = dateFormat.format(java.util.Date(timestamp))
        // Remove leading zero from timezone offset (e.g., +05:30 -> +5:30)
        return formatted.replace("UTC+0", "UTC+").replace("UTC-0", "UTC-")
    }
}


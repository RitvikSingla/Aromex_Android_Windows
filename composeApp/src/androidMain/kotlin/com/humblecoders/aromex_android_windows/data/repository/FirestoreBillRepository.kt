package com.humblecoders.aromex_android_windows.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.humblecoders.aromex_android_windows.domain.model.BillItem
import com.humblecoders.aromex_android_windows.domain.model.PurchaseBillData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Date

class FirestoreBillRepository(
    private val firestore: FirebaseFirestore
) : BillRepository {
    
    override suspend fun loadPurchaseBill(purchaseId: String, isSale: Boolean): Result<PurchaseBillData> = withContext(Dispatchers.IO) {
        try {
            // Retry logic: try up to 3 times with 1 second delay
            var document: com.google.firebase.firestore.DocumentSnapshot? = null
            var lastError: Exception? = null
            
            for (attempt in 1..3) {
                try {
                    // Use Purchase_Sale collection and filter by orderType
                    document = firestore.collection("Purchase_Sale")
                        .document(purchaseId)
                        .get()
                        .await()
                    
                    if (document.exists()) {
                        break
                    }
                    
                    if (attempt < 3) {
                        delay(1000) // Wait 1 second before retry
                    }
                } catch (e: Exception) {
                    lastError = e
                    if (attempt < 3) {
                        delay(1000)
                    }
                }
            }
            
            if (document == null || !document.exists()) {
                val errorMsg = if (isSale) "Sale not found" else "Purchase not found"
                return@withContext Result.failure(Exception(errorMsg))
            }
            
            val data = document.data ?: return@withContext Result.failure(Exception("Document data is null"))
            
            // Verify orderType matches
            val orderType = (data["orderType"] as? String) ?: ""
            val expectedType = if (isSale) "SALE" else "PURCHASE"
            if (orderType != expectedType) {
                return@withContext Result.failure(Exception("Document orderType mismatch: expected $expectedType, got $orderType"))
            }
            
            // Parse transaction date
            val transactionDate = when (val dateField = data["transactionDate"]) {
                is com.google.firebase.Timestamp -> dateField.toDate()
                is Long -> Date(dateField)
                else -> Date()
            }
            
            // Parse order number (could be Int or String)
            val orderNumber = when (val orderNum = data["orderNumber"]) {
                is Number -> orderNum.toInt()
                is String -> orderNum.toIntOrNull() ?: 0
                else -> 0
            }
            
            // Parse numeric fields
            val subtotal = (data["subtotal"] as? Number)?.toDouble() ?: 0.0
            val gstPercentage = (data["gstPercent"] as? Number)?.toDouble() ?: 0.0
            val gstAmount = (data["gstAmount"] as? Number)?.toDouble() ?: 0.0
            val pstPercentage = (data["pstPercent"] as? Number)?.toDouble() ?: 0.0
            val pstAmount = (data["pstAmount"] as? Number)?.toDouble() ?: 0.0
            val adjustmentAmount = (data["adjustmentAmount"] as? Number)?.toDouble() ?: 0.0
            val adjustmentUnit = (data["adjustmentUnit"] as? String) ?: "Discount"
            val grandTotal = (data["grandTotal"] as? Number)?.toDouble() ?: 0.0
            val notes = (data["notes"] as? String) ?: "No additional notes"
            
            // Parse items (phones)
            val items = (data["items"] as? List<*>) ?: emptyList<Any>()
            val purchasedPhones = mutableListOf<BillItem>()
            
            // Load product details for each item
            for (item in items) {
                if (item is Map<*, *>) {
                    val itemId = (item["itemId"] as? String) ?: continue
                    // Fetch product document
                    try {
                        val productDoc = firestore.collection("Products").document(itemId).get().await()
                        if (productDoc.exists()) {
                            val productData = productDoc.data ?: continue
                            val brand = (productData["brandName"] as? String) ?: ""
                            val model = (productData["modelName"] as? String) ?: ""
                            val capacity = (productData["capacity"] as? String)
                            val capacityUnit = (productData["capacityUnit"] as? String)
                            val color = (productData["colorName"] as? String)
                            val carrier = (productData["carrierName"] as? String)
                            val imei = (productData["IMEI"] as? String) ?: "-"
                            val unitCost = (productData["unitCost"] as? Number)?.toDouble() ?: 0.0
                            
                            // Build description
                            val descriptionParts = mutableListOf<String>()
                            descriptionParts.add("$brand $model")
                            capacity?.let { descriptionParts.add("$it $capacityUnit") }
                            color?.let { descriptionParts.add(it) }
                            carrier?.let { descriptionParts.add(it) }
                            val description = descriptionParts.joinToString(", ")
                            
                            purchasedPhones.add(BillItem(
                                itemType = "phone",
                                description = description,
                                imei = imei,
                                unitCost = unitCost,
                                total = unitCost,
                                brand = brand,
                                model = model,
                                capacity = capacity,
                                capacityUnit = capacityUnit,
                                color = color,
                                carrier = carrier
                            ))
                        }
                    } catch (e: Exception) {
                        println("[FirestoreBillRepository] Error loading product $itemId: ${e.message}")
                    }
                }
            }
            
            // Parse services
            val servicesList = (data["services"] as? List<*>) ?: emptyList<Any>()
            val services = servicesList.mapNotNull { service ->
                if (service is Map<*, *>) {
                    val name = (service["serviceName"] as? String) ?: return@mapNotNull null
                    val price = (service["serviceAmount"] as? Number)?.toDouble() ?: 0.0
                    BillItem(
                        itemType = "service",
                        description = "$name (Service)",
                        imei = "-",
                        unitCost = price,
                        total = price
                    )
                } else null
            }
            
            // Parse payment methods
            val paymentMethodsMap = (data["paymentMethods"] as? Map<*, *>) ?: emptyMap<String, Any>()
            val paymentMethods = mapOf(
                "cash" to ((paymentMethodsMap["cash"] as? Number)?.toDouble() ?: 0.0),
                "bank" to ((paymentMethodsMap["bank"] as? Number)?.toDouble() ?: 0.0),
                "creditCard" to ((paymentMethodsMap["creditCard"] as? Number)?.toDouble() ?: 0.0),
                "totalPaid" to ((paymentMethodsMap["totalPaid"] as? Number)?.toDouble() ?: 0.0),
                "remainingCredit" to ((paymentMethodsMap["credit"] as? Number)?.toDouble() ?: 0.0)
            )
            
            // Parse supplier/customer info
            val entityId = (data["entityId"] as? String)
            var supplierName = (data["entityName"] as? String) ?: "N/A"
            var supplierPhone: String? = null
            var supplierAddress: String? = null
            
            // Try to fetch entity document for phone/address
            entityId?.let {
                try {
                    val entityDoc = firestore.collection("Entities").document(it).get().await()
                    if (entityDoc.exists()) {
                        val entityData = entityDoc.data
                        supplierName = (entityData?.get("name") as? String) ?: supplierName
                        supplierPhone = (entityData?.get("phone") as? String)
                        supplierAddress = (entityData?.get("address") as? String)
                    }
                } catch (e: Exception) {
                    println("[FirestoreBillRepository] Error loading entity $it: ${e.message}")
                }
            }
            
            // Parse middleman info
            val middlemanName = (data["middlemanName"] as? String)
            val middlemanPaymentMethods = (data["middlemanPaymentMethods"] as? Map<*, *>)
            val middlemanPayment = middlemanPaymentMethods?.let {
                mapOf(
                    "cash" to ((it["cash"] as? Number)?.toDouble() ?: 0.0),
                    "bank" to ((it["bank"] as? Number)?.toDouble() ?: 0.0),
                    "creditCard" to ((it["creditCard"] as? Number)?.toDouble() ?: 0.0),
                    "totalPaid" to ((it["totalPaid"] as? Number)?.toDouble() ?: 0.0)
                )
            }
            
            // Load company info (will be merged later)
            val companyInfoResult = loadCompanyInfo()
            val companyInfo = companyInfoResult.getOrElse { emptyMap() }
            
            val billData = PurchaseBillData(
                id = purchaseId,
                transactionDate = transactionDate,
                orderNumber = orderNumber,
                subtotal = subtotal,
                gstPercentage = gstPercentage,
                gstAmount = gstAmount,
                pstPercentage = pstPercentage,
                pstAmount = pstAmount,
                adjustmentAmount = adjustmentAmount,
                adjustmentUnit = adjustmentUnit,
                grandTotal = grandTotal,
                notes = notes,
                purchasedPhones = purchasedPhones,
                services = services,
                paymentMethods = paymentMethods,
                supplierName = supplierName,
                supplierPhone = supplierPhone,
                supplierAddress = supplierAddress,
                middlemanName = middlemanName,
                middlemanPayment = middlemanPayment,
                businessName = companyInfo["businessName"] ?: "AROMEX",
                companyAddress = companyInfo["address"],
                companyEmail = companyInfo["email"],
                companyPhone = companyInfo["phone"]
            )
            
            Result.success(billData)
        } catch (e: Exception) {
            println("[FirestoreBillRepository] ❌ Error loading purchase bill: ${e.message}")
            Result.failure(e)
        }
    }
    
    override suspend fun loadCompanyInfo(): Result<Map<String, String?>> = withContext(Dispatchers.IO) {
        try {
            val businessNameDoc = firestore.collection("Data").document("businessName").get().await()
            val addressDoc = firestore.collection("Data").document("address").get().await()
            val emailDoc = firestore.collection("Data").document("email").get().await()
            val phoneDoc = firestore.collection("Data").document("phone").get().await()
            
            val businessName = if (businessNameDoc.exists()) {
                (businessNameDoc.data?.get("businessName") as? String) ?: 
                (businessNameDoc.data?.get("value") as? String)
            } else null
            
            val address = if (addressDoc.exists()) {
                (addressDoc.data?.get("address") as? String) ?: 
                (addressDoc.data?.get("value") as? String)
            } else null
            
            val email = if (emailDoc.exists()) {
                (emailDoc.data?.get("email") as? String) ?: 
                (emailDoc.data?.get("value") as? String)
            } else null
            
            val phone = if (phoneDoc.exists()) {
                (phoneDoc.data?.get("phone") as? String) ?: 
                (phoneDoc.data?.get("value") as? String)
            } else null
            
            Result.success(mapOf(
                "businessName" to businessName,
                "address" to address,
                "email" to email,
                "phone" to phone
            ))
        } catch (e: Exception) {
            println("[FirestoreBillRepository] ❌ Error loading company info: ${e.message}")
            Result.failure(e)
        }
    }
}


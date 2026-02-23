package com.humblecoders.aromex_android_windows.presentation.bill

import android.content.Context
import com.humblecoders.aromex_android_windows.domain.model.BillItem
import com.humblecoders.aromex_android_windows.domain.model.PurchaseBillData
import java.text.SimpleDateFormat
import java.util.*

object BillGenerator {
    private const val MAX_ITEMS_SINGLE_PAGE = 8
    private const val MAX_ITEMS_SHORT_FIRST_PAGE = 13
    private const val MAX_ITEMS_LONG_FIRST_PAGE = 16
    private const val MAX_ITEMS_PER_CONTINUATION_PAGE = 18
    
    // Store context for resource loading
    private var context: Context? = null
    
    fun initialize(context: Context) {
        this.context = context.applicationContext
    }
    
    /**
     * Generates HTML pages for a purchase bill
     */
    fun generatePurchaseBill(billData: PurchaseBillData, showHeader: Boolean = true): List<String> {
        // Combine phones and services into one list
        val allItems = billData.purchasedPhones + billData.services
        val itemCount = allItems.size
        
        // Determine page structure
        return when {
            itemCount <= MAX_ITEMS_SINGLE_PAGE -> {
                // Single page
                listOf(generateSinglePage(billData, allItems, showHeader))
            }
            itemCount <= MAX_ITEMS_SHORT_FIRST_PAGE -> {
                // Two pages: first with all items, footer with totals
                listOf(
                    generateFirstPage(billData, allItems, showHeader),
                    generateFooterPage(billData, showHeader)
                )
            }
            else -> {
                // Multiple pages: first, middle(s), last/footer
                val pages = mutableListOf<String>()
                
                // First page (up to 16 items)
                val firstPageItems = allItems.take(MAX_ITEMS_LONG_FIRST_PAGE)
                pages.add(generateFirstPage(billData, firstPageItems, showHeader))
                
                // Middle pages (18 items each)
                var remainingItems = allItems.drop(MAX_ITEMS_LONG_FIRST_PAGE)
                while (remainingItems.size > MAX_ITEMS_PER_CONTINUATION_PAGE) {
                    val middlePageItems = remainingItems.take(MAX_ITEMS_PER_CONTINUATION_PAGE)
                    pages.add(generateMiddlePage(billData, middlePageItems, showHeader))
                    remainingItems = remainingItems.drop(MAX_ITEMS_PER_CONTINUATION_PAGE)
                }
                
                // Last page (remaining items + totals) or footer only
                if (remainingItems.isNotEmpty()) {
                    pages.add(generateLastPage(billData, remainingItems, showHeader))
                } else {
                    pages.add(generateFooterPage(billData, showHeader))
                }
                
                pages
            }
        }
    }
    
    private fun generateSinglePage(billData: PurchaseBillData, items: List<BillItem>, showHeader: Boolean): String {
        val template = loadTemplate("invoice_single_page.html")
        return replacePlaceholders(template, billData, items, showHeader)
    }
    
    private fun generateFirstPage(billData: PurchaseBillData, items: List<BillItem>, showHeader: Boolean): String {
        val template = loadTemplate("invoice_first_page.html")
        return replacePlaceholders(template, billData, items, showHeader)
    }
    
    private fun generateMiddlePage(billData: PurchaseBillData, items: List<BillItem>, showHeader: Boolean): String {
        val template = loadTemplate("invoice_middle_page.html")
        return replacePlaceholders(template, billData, items, showHeader)
    }
    
    private fun generateLastPage(billData: PurchaseBillData, items: List<BillItem>, showHeader: Boolean): String {
        val template = loadTemplate("invoice_last_page.html")
        return replacePlaceholders(template, billData, items, showHeader)
    }
    
    private fun generateFooterPage(billData: PurchaseBillData, showHeader: Boolean): String {
        val template = loadTemplate("invoice_footer_page.html")
        return replacePlaceholders(template, billData, emptyList(), showHeader)
    }
    
    private fun loadTemplate(filename: String): String {
        return try {
            val ctx = context ?: throw IllegalStateException("BillGenerator not initialized. Call BillGenerator.initialize(context) first.")
            
            // Load from assets/html/ directory
            // The HTML templates should be copied to androidMain/assets/html/ during build
            ctx.assets.open("html/$filename").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            println("[BillGenerator] ❌ Error loading template $filename: ${e.message}")
            println("[BillGenerator] 💡 Make sure HTML templates are in androidMain/assets/html/ directory")
            throw e
        }
    }
    
    private fun replacePlaceholders(
        template: String,
        billData: PurchaseBillData,
        items: List<BillItem>,
        showHeader: Boolean
    ): String {
        var html = template
        
        // Format date
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH)
        val formattedDate = dateFormat.format(billData.transactionDate)
        
        // Replace placeholders
        html = html.replace("{{supplier_name}}", billData.supplierName)
        html = html.replace("{{supplier_entity_type}}", billData.supplierPhone ?: "N/A")
        html = html.replace("{{order_number}}", "ORD-${billData.orderNumber}")
        html = html.replace("{{transaction_date}}", formattedDate)
        html = html.replace("{{subtotal}}", String.format(Locale.US, "%.2f", billData.subtotal))
        html = html.replace("{{gst_percentage}}", String.format(Locale.US, "%.1f", billData.gstPercentage))
        html = html.replace("{{gst_amount}}", String.format(Locale.US, "%.2f", billData.gstAmount))
        html = html.replace("{{pst_percentage}}", String.format(Locale.US, "%.1f", billData.pstPercentage))
        html = html.replace("{{pst_amount}}", String.format(Locale.US, "%.2f", billData.pstAmount))
        html = html.replace("{{adjustment_amount}}", String.format(Locale.US, "%.2f", billData.adjustmentAmount))
        html = html.replace("{{adjustment_unit}}", billData.adjustmentUnit)
        html = html.replace("{{grand_total}}", String.format(Locale.US, "%.2f", billData.grandTotal))
        html = html.replace("{{notes}}", billData.notes.ifEmpty { "No additional notes" })
        
        // Replace items
        html = html.replace("{{items}}", generateItemRows(items))
        
        // Replace payment methods
        html = html.replace("{{payment_cash}}", formatPaymentAmount(billData.paymentMethods["cash"] ?: 0.0))
        html = html.replace("{{payment_bank}}", formatPaymentAmount(billData.paymentMethods["bank"] ?: 0.0))
        html = html.replace("{{payment_credit_card}}", formatPaymentAmount(billData.paymentMethods["creditCard"] ?: 0.0))
        html = html.replace("{{payment_total_paid}}", formatPaymentAmount(billData.paymentMethods["totalPaid"] ?: 0.0))
        html = html.replace("{{payment_remaining_credit}}", formatPaymentAmount(billData.paymentMethods["remainingCredit"] ?: 0.0))
        
        // Replace company info
        html = html.replace("AROMEX", billData.businessName)
        if (billData.companyAddress != null) {
            html = html.replace("123 Business Avenue, Suite 100, City, State 12345", billData.companyAddress)
        }
        if (billData.companyEmail != null && billData.companyPhone != null) {
            html = html.replace(
                "Email: info@aromex.com | Phone: (123) 456-7890",
                "Email: ${billData.companyEmail} | Phone: ${billData.companyPhone}"
            )
        }
        
        // Hide header/footer if needed
        if (!showHeader) {
            html = html.replace("<div class=\"header\">", "<div class=\"header\" style=\"display: none;\">")
            html = html.replace("<div class=\"footer\">", "<div class=\"footer\" style=\"display: none;\">")
        }
        
        return html
    }
    
    private fun generateItemRows(items: List<BillItem>): String {
        return items.joinToString("\n") { item ->
            val description = if (item.itemType == "service") {
                "<div class=\"item-description\">${item.description}</div>"
            } else {
                "<div class=\"item-description\">${item.description}</div>"
            }
            
            "<tr>" +
                    "<td>$description</td>" +
                    "<td>${item.imei}</td>" +
                    "<td class=\"text-right\">$${String.format(Locale.US, "%.2f", item.unitCost)}</td>" +
                    "<td class=\"text-right\">$${String.format(Locale.US, "%.2f", item.total)}</td>" +
                    "</tr>"
        }
    }
    
    private fun formatPaymentAmount(amount: Double): String {
        val formatted = String.format(Locale.US, "$%.2f", amount)
        return if (amount < 0) {
            "<span class=\"amount-negative\">$formatted</span>"
        } else {
            formatted
        }
    }
}


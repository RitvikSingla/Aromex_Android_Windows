package com.humblecoders.aromex_android_windows.presentation.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintManager
import android.webkit.WebView
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humblecoders.aromex_android_windows.data.repository.BillRepository
import com.humblecoders.aromex_android_windows.presentation.bill.BillGenerator
import com.humblecoders.aromex_android_windows.presentation.ui.components.AndroidHTMLWebView
import kotlinx.coroutines.launch
import java.io.File
import java.nio.charset.StandardCharsets

@RequiresApi(Build.VERSION_CODES.KITKAT)
@SuppressLint("ContentDescription")
@Composable
fun AndroidBillScreen(
    purchaseId: String,
    isSale: Boolean = false,
    onClose: () -> Unit,
    billRepository: BillRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    // Initialize BillGenerator with context for resource loading
    LaunchedEffect(Unit) {
        BillGenerator.initialize(context)
    }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var htmlPages by remember { mutableStateOf<List<String>>(emptyList()) }
    var currentPageIndex by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    
    LaunchedEffect(purchaseId) {
        // Reset all state when a new purchaseId is provided
        isLoading = true
        errorMessage = null
        htmlPages = emptyList()  // Clear previous pages
        currentPageIndex = 0       // Reset to first page
        
        // Small delay to ensure old component is fully disposed before loading new content
        kotlinx.coroutines.delay(100)
        
        println("[AndroidBillScreen] 🔄 Loading new bill for purchaseId: $purchaseId")
        
        // Retry logic: try loading up to 3 times
        var success = false
        for (attempt in 1..3) {
            val result = billRepository.loadPurchaseBill(purchaseId, isSale)
            result.fold(
                onSuccess = { billData ->
                    try {
                        val newPages = BillGenerator.generatePurchaseBill(billData, showHeader = true)
                        // Small delay before setting pages to ensure smooth transition
                        kotlinx.coroutines.delay(50)
                        htmlPages = newPages
                        currentPageIndex = 0  // Ensure we start at first page
                        println("[AndroidBillScreen] ✅ Generated ${htmlPages.size} HTML page(s)")
                        if (htmlPages.isNotEmpty()) {
                            println("[AndroidBillScreen] ✅ First page length: ${htmlPages[0].length} characters")
                            println("[AndroidBillScreen] ✅ First 200 chars: ${htmlPages[0].take(200)}")
                        } else {
                            println("[AndroidBillScreen] ⚠️ Warning: No HTML pages generated!")
                        }
                        isLoading = false
                        success = true
                    } catch (e: Exception) {
                        println("[AndroidBillScreen] ❌ Error generating bill: ${e.message}")
                        e.printStackTrace()
                        if (attempt == 3) {
                            errorMessage = "Failed to generate bill: ${e.message}"
                            isLoading = false
                        } else {
                            kotlinx.coroutines.delay(1000)
                        }
                    }
                },
                onFailure = { error ->
                    println("[AndroidBillScreen] ❌ Error loading bill (attempt $attempt): ${error.message}")
                    if (attempt == 3) {
                        errorMessage = error.message ?: "Failed to load purchase"
                        isLoading = false
                    } else {
                        kotlinx.coroutines.delay(1000)
                    }
                }
            )
            if (success) break
        }
    }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isSale) "Sales Invoice" else "Purchase Invoice",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (htmlPages.isNotEmpty()) {
                    // Share PDF button
                    Button(
                        onClick = {
                            scope.launch {
                                shareAsPDF(context, htmlPages, purchaseId, isSale)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share PDF")
                    }
                }
                
                // Close button
                OutlinedButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Close")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Content
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Generating Invoice...",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
            errorMessage != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            Icons.Default.Error,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = errorMessage ?: "Unknown error",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    isLoading = true
                                    errorMessage = null
                                    // Retry loading
                                    scope.launch {
                                        val result = billRepository.loadPurchaseBill(purchaseId, isSale)
                                        result.fold(
                                            onSuccess = { billData ->
                                                htmlPages = BillGenerator.generatePurchaseBill(billData, showHeader = true)
                                                isLoading = false
                                            },
                                            onFailure = { error ->
                                                errorMessage = error.message ?: "Failed to load purchase"
                                                isLoading = false
                                            }
                                        )
                                    }
                                }
                            ) {
                                Text("Try Again")
                            }
                            OutlinedButton(onClick = onClose) {
                                Text("Go Back")
                            }
                        }
                    }
                }
            }
            htmlPages.isNotEmpty() -> {
                // Page navigation
                if (htmlPages.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (currentPageIndex > 0) currentPageIndex-- },
                            enabled = currentPageIndex > 0
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Previous")
                        }
                        Text(
                            text = "Page ${currentPageIndex + 1} of ${htmlPages.size}",
                            modifier = Modifier.padding(horizontal = 16.dp),
                            fontSize = 14.sp
                        )
                        IconButton(
                            onClick = { if (currentPageIndex < htmlPages.size - 1) currentPageIndex++ },
                            enabled = currentPageIndex < htmlPages.size - 1
                        ) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "Next")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                // HTML content display in WebView
                Card(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    // Use key with actual content hash to force complete WebView recreation when content changes
                    val currentPageContent = htmlPages[currentPageIndex]
                    val contentHash = currentPageContent.hashCode()
                    key(purchaseId, contentHash, currentPageIndex) {
                        AndroidHTMLWebView(
                            htmlContent = currentPageContent,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Converts HTML5 to XHTML format by fixing self-closing tags only
 * Preserves all original HTML structure, CSS, and formatting
 */
private fun convertToXHTML(html: String): String {
    var xhtml = html
    
    // List of self-closing tags that need to be closed in XHTML
    val selfClosingTags = listOf("meta", "img", "br", "hr", "input", "col", "link", "area", "base", "embed", "source", "track", "wbr")
    
    // Convert each self-closing tag to XHTML format
    // Match tags that end with > (not />) and are not closing tags (not starting with </)
    selfClosingTags.forEach { tag ->
        val pattern = Regex("<$tag([^>]*?)(?<!\\/)>", RegexOption.IGNORE_CASE)
        xhtml = pattern.replace(xhtml) { matchResult ->
            val attributes = matchResult.groupValues[1]
            // Trim trailing whitespace before adding />
            val trimmedAttrs = attributes.trimEnd()
            "<$tag$trimmedAttrs />"
        }
    }
    
    return xhtml
}

@RequiresApi(Build.VERSION_CODES.KITKAT)
private suspend fun shareAsPDF(context: Context, htmlPages: List<String>, purchaseId: String, isSale: Boolean) {
    try {
        val invoiceType = if (isSale) "Sales_Invoice" else "Purchase_Invoice"
        val fileName = "${invoiceType}_${purchaseId}.pdf"
        
        // Combine HTML pages - use original HTML exactly as generated (same logic as Windows)
        val combinedHTML = if (htmlPages.size == 1) {
            htmlPages[0]
        } else {
            // For multiple pages: combine body contents while preserving head/CSS from first page
            val firstPage = htmlPages[0]
            val headEndIndex = firstPage.indexOf("</head>")
            
            if (headEndIndex > 0) {
                // Get head section - keep it exactly as is, don't modify body CSS
                val headSection = firstPage.substring(0, headEndIndex + 7) // Include </head> tag
                
                // Add CSS for proper page breaks without interfering with layout
                val pageBreakCSS = """
                    <style>
                        .pdf-page-section {
                            page-break-before: always;
                            break-before: page;
                            -webkit-break-before: page;
                        }
                        .pdf-page-section:first-of-type {
                            page-break-before: auto;
                            break-before: auto;
                            -webkit-break-before: auto;
                        }
                    </style>
                """.trimIndent()
                
                // Insert page break CSS before closing </head> tag
                val modifiedHeadSection = headSection.replace("</head>", "$pageBreakCSS\n</head>")
                
                // Extract body content from each page (preserves all HTML structure)
                val bodyContents = htmlPages.mapIndexed { index, html ->
                    val bodyStart = html.indexOf("<body")
                    val bodyEnd = html.lastIndexOf("</body>")
                    if (bodyStart >= 0 && bodyEnd >= 0) {
                        val bodyTagEnd = html.indexOf(">", bodyStart) + 1
                        val bodyContent = html.substring(bodyTagEnd, bodyEnd).trim()
                        
                        // Add page break wrapper only to pages after the first
                        // Use minimal wrapper that doesn't interfere with layout
                        if (index > 0) {
                            "<div class='pdf-page-section' style='page-break-before: always;'>$bodyContent</div>"
                        } else {
                            bodyContent
                        }
                    } else null
                }.filterNotNull()
                
                // Combine all body contents - preserve original body tag structure
                // Get body tag from first page to preserve any attributes
                val firstBodyStart = firstPage.indexOf("<body")
                val firstBodyTagEnd = firstPage.indexOf(">", firstBodyStart)
                val bodyTag = if (firstBodyStart >= 0 && firstBodyTagEnd >= 0) {
                    firstPage.substring(firstBodyStart, firstBodyTagEnd + 1)
                } else {
                    "<body>"
                }
                
                val combinedBody = bodyContents.joinToString("\n\n")
                
                "$modifiedHeadSection\n$bodyTag\n$combinedBody\n</body>\n</html>"
            } else {
                // Fallback: join pages directly with page breaks
                htmlPages.mapIndexed { index, html ->
                    if (index > 0) {
                        "<div class='pdf-page-section'>$html</div>"
                    } else {
                        html
                    }
                }.joinToString("\n\n")
            }
        }
        
        // Create a WebView to render the HTML and generate PDF
        val webView = WebView(context)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        
        // Load HTML content
        webView.loadDataWithBaseURL(null, combinedHTML, "text/html", "UTF-8", null)
        
        // Wait for page to load
        webView.webViewClient = object : android.webkit.WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                
                // Generate PDF using Android PrintManager
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val printAdapter = webView.createPrintDocumentAdapter(fileName)
                
                // Configure for A4 size
                val printAttributes = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setResolution(PrintAttributes.Resolution("pdf", "pdf", 600, 600))
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                
                // Start print job (this will show system print dialog and allow saving as PDF)
                printManager.print(fileName, printAdapter, printAttributes)
                
                println("[AndroidBillScreen] ✅ PDF generation started")
            }
        }
        
    } catch (e: Exception) {
        println("[AndroidBillScreen] ❌ Error generating PDF: ${e.message}")
        e.printStackTrace()
    }
}


package com.humblecoders.aromex_android_windows.presentation.ui.components

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Composable that displays HTML content in an Android WebView
 * Provides browser-like rendering with full CSS support - matches browser formatting exactly
 * 
 * @param htmlContent The HTML content to display
 * @param modifier Modifier for the WebView container
 */
@Composable
fun AndroidHTMLWebView(
    htmlContent: String,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                webViewClient = WebViewClient()
                
                // Load HTML content
                if (htmlContent.isNotEmpty()) {
                    loadDataWithBaseURL(
                        null,
                        htmlContent,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            }
        },
        update = { webView ->
            // Update content when it changes
            if (htmlContent.isNotEmpty()) {
                webView.loadDataWithBaseURL(
                    null,
                    htmlContent,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        modifier = modifier
    )
}


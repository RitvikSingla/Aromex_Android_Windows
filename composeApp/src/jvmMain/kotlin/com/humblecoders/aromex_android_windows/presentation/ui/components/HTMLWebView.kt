package com.humblecoders.aromex_android_windows.presentation.ui.components

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import javafx.application.Platform
import javafx.embed.swing.JFXPanel
import javafx.scene.Scene
import javafx.scene.web.WebView
import javax.swing.SwingUtilities

/**
 * Composable that displays HTML content in a JavaFX WebView embedded in Compose Desktop
 * Provides browser-like rendering with full CSS support - matches browser formatting exactly
 * 
 * @param htmlContent The HTML content to display
 * @param modifier Modifier for the WebView container
 */
@Composable
fun HTMLWebView(
    htmlContent: String,
    modifier: Modifier = Modifier
) {
    // Use the htmlContent directly - since we're using key() in the parent, this will be recreated
    val contentHash = htmlContent.hashCode()
    
    // Track if WebView was successfully created
    var webViewCreated by remember { mutableStateOf(false) }
    
    if (htmlContent.isEmpty()) {
        println("[HTMLWebView] ⚠️ Warning: HTML content is empty!")
    } else {
        println("[HTMLWebView] ✅ HTML content length: ${htmlContent.length} characters, hash: $contentHash")
    }
    
    // Reset creation flag when content changes
    LaunchedEffect(contentHash) {
        webViewCreated = false
        println("[HTMLWebView] 🔄 Content hash changed to $contentHash, resetting creation flag")
    }
    
    SwingPanel(
        factory = {
            // Use htmlContent directly - this factory will be called fresh each time due to key() in parent
            val contentToUse = htmlContent
            val hashToUse = contentHash
            println("[HTMLWebView] 🔄 Factory called with HTML content length: ${contentToUse.length}, hash: $hashToUse")
            val jfxPanel = JFXPanel()
            
            // Store current content hash in the panel's client properties for comparison
            jfxPanel.putClientProperty("contentHash", hashToUse)
            jfxPanel.putClientProperty("content", contentToUse)
            
            // Ensure JavaFX Platform is running before scheduling tasks
            try {
                if (!Platform.isFxApplicationThread()) {
                    // Check if Platform is initialized by trying to access it
                    try {
                        // This will throw if Platform is not initialized
                        Platform.isFxApplicationThread()
                    } catch (e: Exception) {
                        // Platform not initialized, try to initialize it
                        println("[HTMLWebView] ⚠️ JavaFX Platform not initialized, attempting to initialize...")
                        try {
                            Platform.startup { }
                            Platform.setImplicitExit(false)
                            println("[HTMLWebView] ✅ JavaFX Platform initialized in factory")
                        } catch (e2: Exception) {
                            println("[HTMLWebView] ⚠️ Failed to initialize JavaFX: ${e2.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                println("[HTMLWebView] ⚠️ JavaFX check failed: ${e.message}")
            }
            
            // Use SwingUtilities to ensure we're on the right thread, then Platform.runLater
            SwingUtilities.invokeLater {
                println("[HTMLWebView] 🔄 Factory: On Swing/EDT thread, scheduling JavaFX thread...")
                
                // Verify JavaFX Platform is running
                if (!Platform.isFxApplicationThread()) {
                    // Schedule on JavaFX thread - this should work now that Platform is initialized
                    Platform.runLater {
                        try {
                            println("[HTMLWebView] 🔄 Factory: Now on JavaFX thread, creating WebView with content hash: $hashToUse...")
                            createWebView(jfxPanel, contentToUse)
                            println("[HTMLWebView] ✅ Factory: WebView created successfully")
                            webViewCreated = true
                        } catch (e: Exception) {
                            println("[HTMLWebView] ❌ Error creating WebView in factory: ${e.message}")
                            e.printStackTrace()
                        }
                    }
                } else {
                    // Already on JavaFX thread, create directly
                    try {
                        println("[HTMLWebView] 🔄 Factory: Already on JavaFX thread, creating WebView directly...")
                        createWebView(jfxPanel, contentToUse)
                        println("[HTMLWebView] ✅ Factory: WebView created successfully")
                        webViewCreated = true
                    } catch (e: Exception) {
                        println("[HTMLWebView] ❌ Error creating WebView: ${e.message}")
                        e.printStackTrace()
                    }
                }
            }
            
            jfxPanel
        },
        update = { component ->
            // Since we're using key() in the parent composable, the factory should be called fresh
            // But we'll still handle updates for page navigation within the same bill
            val jfxPanel = component as? JFXPanel ?: return@SwingPanel
            val currentHash = contentHash
            val previousHash = jfxPanel.getClientProperty("contentHash") as? Int
            
            println("[HTMLWebView] 🔄 Update block called - previous hash: $previousHash, current hash: $currentHash")
            
            // Only update if hash actually changed (e.g., page navigation)
            if (previousHash != currentHash) {
                println("[HTMLWebView] 🔄 Content hash changed, updating WebView...")
                jfxPanel.putClientProperty("contentHash", currentHash)
                jfxPanel.putClientProperty("content", htmlContent)
                
                // Update WebView on JavaFX thread via Swing thread
                SwingUtilities.invokeLater {
                    Platform.runLater {
                        try {
                            println("[HTMLWebView] 🔄 Update: Recreating WebView on JavaFX thread...")
                            createWebView(jfxPanel, htmlContent)
                            println("[HTMLWebView] ✅ WebView updated with new content (${htmlContent.length} chars, hash: $currentHash)")
                            webViewCreated = true
                        } catch (e: Exception) {
                            println("[HTMLWebView] ❌ Error updating WebView: ${e.message}")
                            e.printStackTrace()
                        }
                    }
                }
            } else {
                println("[HTMLWebView] ℹ️ Content hash unchanged, skipping update")
            }
        },
        modifier = modifier
    )
    
    // Add a DisposableEffect to ensure cleanup
    DisposableEffect(contentHash) {
        println("[HTMLWebView] 🔄 DisposableEffect: Content hash $contentHash - component created")
        onDispose {
            println("[HTMLWebView] 🔄 DisposableEffect: Content hash $contentHash - component disposed")
        }
    }
}

private fun createWebView(jfxPanel: JFXPanel, htmlContent: String) {
    try {
        // Clean up old scene if it exists
        val oldScene = jfxPanel.scene
        if (oldScene != null) {
            println("[HTMLWebView] 🔄 Cleaning up old scene before creating new WebView...")
            try {
                // Dispose of old WebView if it exists
                val oldRoot = oldScene.root
                if (oldRoot is WebView) {
                    oldRoot.engine.load(null) // Clear the engine
                }
            } catch (e: Exception) {
                println("[HTMLWebView] ⚠️ Error cleaning up old scene: ${e.message}")
            }
        }
        
        // Create new WebView
        val webView = WebView()
        val webEngine = webView.engine
        
        // Enable JavaScript and other features for better rendering
        webEngine.isJavaScriptEnabled = true
        // Set user agent to ensure proper CSS rendering
        webEngine.userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        
        // Load HTML content
        if (htmlContent.isNotEmpty()) {
            webEngine.loadContent(htmlContent, "text/html")
            println("[HTMLWebView] ✅ HTML content loaded into WebView (${htmlContent.length} chars)")
        } else {
            println("[HTMLWebView] ⚠️ HTML content is empty, loading placeholder")
            webEngine.loadContent("<html><body style='padding: 20px; font-family: Arial;'><h1>No content to display</h1><p>The HTML content is empty.</p></body></html>", "text/html")
        }
        
        // Create new scene and set it
        val scene = Scene(webView)
        jfxPanel.scene = scene
        println("[HTMLWebView] ✅ New scene created and set on JFXPanel")
    } catch (e: Exception) {
        println("[HTMLWebView] ❌ Error creating WebView: ${e.message}")
        e.printStackTrace()
    }
}


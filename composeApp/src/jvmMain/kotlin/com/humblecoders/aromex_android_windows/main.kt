package com.humblecoders.aromex_android_windows

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.humblecoders.aromex_android_windows.data.firebase.FirebaseInitializer
import com.humblecoders.aromex_android_windows.data.repository.FirestoreBillRepository
import com.humblecoders.aromex_android_windows.data.repository.FirestoreEntityRepository
import com.humblecoders.aromex_android_windows.data.repository.FirestoreExpenseRepository
import com.humblecoders.aromex_android_windows.data.repository.FirestoreFinancialRepository
import com.humblecoders.aromex_android_windows.data.repository.FirestorePurchaseRepository
import com.humblecoders.aromex_android_windows.data.repository.FirestoreSpecificationRepository
import com.humblecoders.aromex_android_windows.presentation.ui.WindowsHomeScreen
import com.humblecoders.aromex_android_windows.presentation.viewmodel.ExpenseViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.HomeViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.ProfilesViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.PurchaseViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SalesViewModel
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SpecificationViewModel
import com.humblecoders.aromex_android_windows.ui.theme.AromexTheme
import javafx.application.Platform

fun main() {
    // Initialize JavaFX Platform BEFORE starting the Compose Desktop application
    // This must be done on the main thread to ensure the JavaFX Application Thread starts
    // Note: Media-related errors may occur but won't prevent WebView from working
    try {
        if (!Platform.isFxApplicationThread()) {
            // Initialize JavaFX Platform synchronously on the main thread
            // This will start the JavaFX Application Thread
            Platform.startup { }
            println("[Main] ✅ JavaFX Platform initialized successfully")
            
            // Keep JavaFX running even when no windows are open
            Platform.setImplicitExit(false)
        } else {
            // Already on JavaFX thread, just set implicit exit
            Platform.setImplicitExit(false)
        }
    } catch (e: IllegalStateException) {
        // Platform already started, that's fine
        println("[Main] ℹ️ JavaFX Platform already initialized")
        Platform.setImplicitExit(false)
    } catch (e: Exception) {
        // Media-related errors are expected and can be ignored
        // WebView will still work without media support
        if (e.message?.contains("jfxmedia") == true || 
            e.message?.contains("PlayerStateListener") == true) {
            println("[Main] ℹ️ JavaFX media components not available (expected - WebView doesn't need them)")
            // Try to continue anyway - WebView might still work
            try {
                Platform.setImplicitExit(false)
            } catch (e2: Exception) {
                // Ignore
            }
        } else {
            println("[Main] ⚠️ JavaFX initialization warning: ${e.message}")
            e.printStackTrace()
        }
    }
    
    application {
    // Initialize Firebase
    val credentialsPath = "firebase-credentials.json"
    FirebaseInitializer.initialize(credentialsPath)
    
    val firestore = FirebaseInitializer.getFirestore()
    
    // Initialize singleton EntityRepository
    // Note: Listening will start when Purchase or Profiles screen is opened (whichever opens first)
    FirestoreEntityRepository.initialize(firestore)
    
    // Initialize singleton ExpenseRepository
    FirestoreExpenseRepository.initialize(firestore)
    
    // Initialize singleton SpecificationRepository
    FirestoreSpecificationRepository.initialize(firestore)
    
    // Create repositories and view models
    val financialRepository = FirestoreFinancialRepository(firestore)
    val purchaseRepository = FirestorePurchaseRepository(firestore)
    val billRepository = FirestoreBillRepository(firestore)
    val homeViewModel = HomeViewModel(financialRepository)
    
    // SpecificationViewModel uses the singleton SpecificationRepository and EntityRepository
    val specificationViewModel = SpecificationViewModel(
        FirestoreSpecificationRepository,
        FirestoreEntityRepository
    )
    
    // Both ViewModels use the same singleton EntityRepository
    val purchaseViewModel = PurchaseViewModel(FirestoreEntityRepository, purchaseRepository, specificationViewModel)
    val salesViewModel = SalesViewModel(FirestoreEntityRepository, purchaseRepository, specificationViewModel)
    val profilesViewModel = ProfilesViewModel(FirestoreEntityRepository)
    
    // ExpenseViewModel uses the singleton ExpenseRepository
    val expenseViewModel = ExpenseViewModel(FirestoreExpenseRepository)
    
    var isDarkTheme by mutableStateOf(false)
    
    Window(
        onCloseRequest = {
            // Stop listening when app closes
            FirestoreEntityRepository.stopListening()
            exitApplication()
        },
        title = "AROMEX",
    ) {
        AromexTheme(darkTheme = isDarkTheme) {
            WindowsHomeScreen(
                viewModel = homeViewModel,
                purchaseViewModel = purchaseViewModel,
                salesViewModel = salesViewModel,
                profilesViewModel = profilesViewModel,
                expenseViewModel = expenseViewModel,
                billRepository = billRepository,
                isDarkTheme = isDarkTheme,
                onThemeToggle = { isDarkTheme = !isDarkTheme }
            )
        }
    }
    } // Close application block
} // Close main function
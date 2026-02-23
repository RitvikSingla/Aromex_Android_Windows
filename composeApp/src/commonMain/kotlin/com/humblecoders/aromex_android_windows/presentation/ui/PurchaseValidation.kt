package com.humblecoders.aromex_android_windows.presentation.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.humblecoders.aromex_android_windows.domain.model.Entity

/**
 * Data class representing validation errors for purchase payment confirmation
 */
data class PurchaseValidationResult(
    val isValid: Boolean,
    val missingFields: List<String>
) {
    companion object {
        /**
         * Validates purchase payment fields
         * @param selectedSupplier The selected supplier entity (null if not selected)
         * @param gstPercent GST percentage string (empty if not entered)
         * @param pstPercent PST percentage string (empty if not entered)
         * @param isMiddlemanPaymentEnabled Whether middleman payment checkbox is enabled
         * @param selectedMiddleman The selected middleman entity (null if not selected)
         * @param middlemanAmount Middleman payment amount string (empty if not entered)
         * @return PurchaseValidationResult with validation status and missing fields list
         */
        fun validate(
            selectedSupplier: Entity?,
            gstPercent: String,
            pstPercent: String,
            isMiddlemanPaymentEnabled: Boolean,
            selectedMiddleman: Entity?,
            middlemanAmount: String
        ): PurchaseValidationResult {
            val missingFields = mutableListOf<String>()
            
            // Check supplier dropdown
            if (selectedSupplier == null) {
                missingFields.add("Select a supplier from the dropdown")
            }
            
            // Check GST percentage
            if (gstPercent.isBlank()) {
                missingFields.add("Enter the GST percentage")
            }
            
            // Check PST percentage
            if (pstPercent.isBlank()) {
                missingFields.add("Enter the PST percentage")
            }
            
            // Check middleman payment amount if middleman payment is enabled and middleman is selected
            if (isMiddlemanPaymentEnabled && selectedMiddleman != null && middlemanAmount.isBlank()) {
                missingFields.add("Enter the middleman payment amount")
            }
            
            return PurchaseValidationResult(
                isValid = missingFields.isEmpty(),
                missingFields = missingFields
            )
        }
    }
}

/**
 * Validation Required Dialog - Common composable for both Android and Windows
 * 
 * @param showDialog Whether to show the dialog
 * @param missingFields List of missing field messages to display
 * @param onDismiss Callback when dialog is dismissed
 * @param isDarkTheme Whether dark theme is active
 */
@Composable
fun ValidationRequiredDialog(
    showDialog: Boolean,
    missingFields: List<String>,
    onDismiss: () -> Unit,
    isDarkTheme: Boolean = false
) {
    if (showDialog) {
        Dialog(onDismissRequest = onDismiss) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkTheme) 
                        MaterialTheme.colorScheme.surfaceVariant 
                    else 
                        Color(0xFFF5F5F5)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Title
                    Text(
                        text = "Validation Required",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) Color.White else Color.Black
                    )
                    
                    // Instruction
                    Text(
                        text = "Please complete the following required fields:",
                        fontSize = 14.sp,
                        color = if (isDarkTheme) 
                            MaterialTheme.colorScheme.onSurfaceVariant 
                        else 
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // Missing fields list
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        missingFields.forEach { field ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "• ",
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else Color.Black
                                )
                                Text(
                                    text = field,
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else Color.Black,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // OK Button
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) 
                                MaterialTheme.colorScheme.primary 
                            else 
                                Color(0xFFE0E0E0)
                        )
                    ) {
                        Text(
                            text = "OK",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDarkTheme) Color.White else Color.Black
                        )
                    }
                }
            }
        }
    }
}


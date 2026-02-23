package com.humblecoders.aromex_android_windows.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.humblecoders.aromex_android_windows.domain.model.StorageLocation
import com.humblecoders.aromex_android_windows.presentation.viewmodel.SpecificationViewModel
import com.humblecoders.aromex_android_windows.ui.theme.AromexColors
import androidx.compose.runtime.collectAsState

// Simple data class for dropdown items
data class StorageLocationDropdownItem(
    val id: String,
    val name: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductToSaleSheet(
    onDismiss: () -> Unit,
    onNext: (StorageLocation) -> Unit,
    specificationViewModel: SpecificationViewModel
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    
    // Fetch storage locations when sheet opens
    LaunchedEffect(Unit) {
        specificationViewModel.fetchStorageLocations()
    }
    
    val storageLocationsState by specificationViewModel.storageLocations.collectAsState()
    val storageLocationsLoading by specificationViewModel.storageLocationsLoading.collectAsState()
    
    var selectedStorageLocation by remember { mutableStateOf<StorageLocationDropdownItem?>(null) }
    var storageLocationSearchQuery by remember { mutableStateOf("") }
    var storageLocationExpanded by remember { mutableStateOf(false) }
    
    // Convert to dropdown items
    val storageLocations = storageLocationsState.map { 
        StorageLocationDropdownItem(it.id, it.storageLocation) 
    }
    
    // Field position tracking
    var storageLocationFieldPosition by remember { mutableStateOf(Offset.Zero) }
    var storageLocationFieldHeight by remember { mutableStateOf(0.dp) }
    var storageLocationFieldWidth by remember { mutableStateOf(0.dp) }
    var rootPosition by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .onGloballyPositioned { coordinates ->
                    rootPosition = coordinates.positionInRoot()
                }
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add Product to Sale",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            // Storage Location Section
            SearchableDropdownField(
                items = storageLocations,
                selectedItem = selectedStorageLocation,
                onItemSelected = { item ->
                    selectedStorageLocation = item
                },
                onAddNew = null, // No add new for storage locations in this sheet
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        storageLocationFieldPosition = coordinates.positionInRoot()
                        storageLocationFieldHeight = with(density) { coordinates.size.height.toDp() }
                        storageLocationFieldWidth = with(density) { coordinates.size.width.toDp() }
                    },
                rootPosition = rootPosition,
                isDarkTheme = false,
                placeholder = "Choose storage location",
                label = "Storage Location",
                helperText = "Select storage location to view devices",
                required = false,
                getItemDisplayName = { it.name },
                getItemId = { it.id },
                getItemType = null,
                showRolePill = false,
                externalExpanded = storageLocationExpanded,
                onExpandedChange = { storageLocationExpanded = it },
                enabled = !storageLocationsLoading,
                isLoading = storageLocationsLoading
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(text = "Cancel")
                }
                
                Button(
                    onClick = {
                        val selected = storageLocationsState.find { it.id == selectedStorageLocation?.id }
                        if (selected != null) {
                            onNext(selected)
                        }
                    },
                    enabled = selectedStorageLocation != null,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1976D2),
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        text = "Next",
                        color = if (selectedStorageLocation != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}


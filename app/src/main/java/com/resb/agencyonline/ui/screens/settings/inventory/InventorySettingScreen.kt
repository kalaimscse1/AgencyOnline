package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.resb.agencyonline.model.InventorySettings
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventorySettingScreen(
    onBack: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager,
    drawerState: DrawerState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var inventorySettingsList by remember { mutableStateOf<List<InventorySettings>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    val tenantId = sessionManager.getCompanyCode() ?: ""

    val fetchData = suspend {
        isLoading = true
        try {
            val response = apiService.getInventorySettings(tenantId)
            if (response.isSuccessful) {
                inventorySettingsList = response.body() ?: emptyList()
            } else {
                Toast.makeText(context, "Failed to load settings", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        fetchData()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inventory Settings", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = {
                        scope.launch { drawerState.open() }
                    }) {
                        Icon(
                            Icons.Default.Menu, contentDescription = "Menu",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
            } else {
                if (inventorySettingsList.isEmpty()) {
                    Text("No settings found", modifier = Modifier.align(Alignment.Center))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        items(inventorySettingsList) { settings ->
                            InventorySettingCard(
                                settings = settings,
                                onUpdate = { updatedSettings ->
                                    scope.launch {
                                        try {
                                            val response = apiService.updateInventorySettings(updatedSettings.id, updatedSettings, tenantId)
                                            if (response.isSuccessful && response.body()!! > 0) {
                                                sessionManager.saveInventorySetting(updatedSettings)
                                                Toast.makeText(context, "Settings updated", Toast.LENGTH_SHORT).show()
                                                fetchData()
                                            } else {
                                                Toast.makeText(context, "Update failed", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InventorySettingCard(
    settings: InventorySettings,
    onUpdate: (InventorySettings) -> Unit
) {
    var currentSettings by remember(settings) { mutableStateOf(settings) }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Settings Configuration", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            
            SettingToggle("Batch Tracking", currentSettings.batch) { currentSettings = currentSettings.copy(batch = it) }
            SettingToggle("Billing Enabled", currentSettings.bill) { currentSettings = currentSettings.copy(bill = it) }
            SettingToggle("Coupon System", currentSettings.coupon) { currentSettings = currentSettings.copy(coupon = it) }
            SettingToggle("Customer Management", currentSettings.customer) { currentSettings = currentSettings.copy(customer = it) }
            SettingToggle("Finance Module", currentSettings.finance) { currentSettings = currentSettings.copy(finance = it) }
            SettingToggle("Free Items", currentSettings.free) { currentSettings = currentSettings.copy(free = it) }
            SettingToggle("Godown/Warehouse", currentSettings.godown) { currentSettings = currentSettings.copy(godown = it) }
            SettingToggle("Order Management", currentSettings.is_order) { currentSettings = currentSettings.copy(is_order = it) }
            SettingToggle("Price Offers", currentSettings.price_offer) { currentSettings = currentSettings.copy(price_offer = it) }
            SettingToggle("Product Management", currentSettings.product) { currentSettings = currentSettings.copy(product = it) }
            SettingToggle("Production Module", currentSettings.production) { currentSettings = currentSettings.copy(production = it) }
            SettingToggle("Quotation System", currentSettings.quotation) { currentSettings = currentSettings.copy(quotation = it) }
            SettingToggle("Scheme Management", currentSettings.scheme) { currentSettings = currentSettings.copy(scheme = it) }
            SettingToggle("Vehicle Tracking", currentSettings.vehicle) { currentSettings = currentSettings.copy(vehicle = it) }
            SettingToggle("Weight Scale", currentSettings.weight) { currentSettings = currentSettings.copy(weight = it) }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onUpdate(currentSettings) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Configuration")
            }
        }
    }
}

@Composable
fun SettingToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = checked, 
            onCheckedChange = onCheckedChange, 
            colors = SwitchDefaults.colors(
                checkedThumbColor = SurfaceLight,
                checkedTrackColor = PrimaryGreen,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

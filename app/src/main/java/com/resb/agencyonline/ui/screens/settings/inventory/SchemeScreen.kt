package com.resb.agencyonline.ui.screens.settings.inventory

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemeScreen(
    onBack: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager,
    drawerState: DrawerState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var schemes by remember { mutableStateOf<List<Scheme>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingScheme by remember { mutableStateOf<Scheme?>(null) }

    // Form states
    var schemeId by remember { mutableStateOf("") }
    var schemeName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var profit by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }

    val tenantId = sessionManager.getCompanyCode() ?: ""

    val fetchSchemes = suspend {
        isLoading = true
        try {
            val response = apiService.getAllSchemes(tenantId).body()
            schemes = response ?: emptyList()
        } catch (e: Exception) {
            Log.d("Error", e.message.toString())
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        fetchSchemes()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scheme", color = SurfaceLight) },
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
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    scope.launch {
                        try {
                            val codeRes = apiService.getNextSchemeCode(tenantId)
                            val nextCode = if (codeRes.isSuccessful) codeRes.body()?.get("nextCode") ?: "" else ""
                            
                            editingScheme = null
                            schemeId = nextCode
                            schemeName = ""
                            fullName = ""
                            profit = ""
                            tamilText = ""
                            displayOrder = ""
                            showAddDialog = true
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error fetching next code: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Scheme")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    items(schemes) { scheme ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${scheme.scheme_id} - ${scheme.scheme_name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text(scheme.full_name, style = MaterialTheme.typography.bodySmall)
                                    Text("Profit: ${scheme.profit}%", style = MaterialTheme.typography.bodyMedium, color = PrimaryGreen)
                                }
                                IconButton(onClick = {
                                    editingScheme = scheme
                                    schemeId = scheme.scheme_id
                                    schemeName = scheme.scheme_name
                                    fullName = scheme.full_name
                                    profit = scheme.profit.toString()
                                    tamilText = scheme.tamil_text
                                    displayOrder = scheme.display_order.toString()
                                    showAddDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        try {
                                            apiService.deleteScheme(scheme.scheme_id, tenantId)
                                            fetchSchemes()
                                            Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Delete failed", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (editingScheme == null) "Add Scheme" else "Edit Scheme") },
            text = {
                Column {
                    OutlinedTextField(value = schemeId, onValueChange = {}, label = { Text("Scheme ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = schemeName, onValueChange = { schemeName = it }, label = { Text("Scheme Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = profit, onValueChange = { profit = it }, label = { Text("Profit (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tamilText, onValueChange = { tamilText = it }, label = { Text("Tamil Text") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = displayOrder, onValueChange = { displayOrder = it }, label = { Text("Display Order") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val scheme = Scheme(
                                scheme_id = schemeId,
                                scheme_name = schemeName,
                                full_name = fullName,
                                profit = profit.toDoubleOrNull() ?: 0.0,
                                tamil_text = tamilText,
                                display_order = displayOrder.toIntOrNull() ?: 0
                            )
                            try {
                                val response = if (editingScheme == null) {
                                    apiService.addScheme(scheme, tenantId)
                                } else {
                                    apiService.updateScheme(scheme.scheme_id, scheme, tenantId)
                                }
                                if (response.isSuccessful) {
                                    fetchSchemes()
                                    showAddDialog = false
                                } else {
                                    Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

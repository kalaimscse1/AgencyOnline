package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.SchemeViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemeScreen(
    onBack: () -> Unit,
    drawerState: DrawerState,
    viewModel: SchemeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingScheme by remember { mutableStateOf<Scheme?>(null) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Form states
    var schemeId by remember { mutableStateOf("") }
    var schemeName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var profit by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.loadSchemes()
    }

    // Observe error message
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            showErrorDialog = true
        }
    }

    // Observe success message
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            showSuccessDialog = true
        }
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
                            val nextCode = viewModel.getNextSchemeCode()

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
            when (val state = uiState) {
                is SchemeViewModel.UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
                }
                is SchemeViewModel.UiState.Success -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        items(state.schemes) { scheme ->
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
                                            viewModel.deleteScheme(scheme.scheme_id)
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                }
                is SchemeViewModel.UiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = state.message)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingScheme = null
                schemeId = ""
                schemeName = ""
                fullName = ""
                profit = ""
                tamilText = ""
                displayOrder = ""
            },
            title = { Text(if (editingScheme == null) "Add Scheme" else "Edit Scheme") },
            text = {
                Column {
                    OutlinedTextField(value = schemeId, onValueChange = {}, label = { Text("Scheme ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = schemeName, onValueChange = { schemeName = it }, label = { Text("Scheme Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = profit, onValueChange = { profit = it }, label = { Text("Profit (%)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tamilText, onValueChange = { tamilText = it }, label = { Text("Tamil Text") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = displayOrder, onValueChange = { displayOrder = it }, label = { Text("Display Order") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val scheme = Scheme(
                            scheme_id = schemeId,
                            scheme_name = schemeName,
                            full_name = fullName,
                            profit = profit.toDoubleOrNull() ?: 0.0,
                            tamil_text = tamilText,
                            display_order = displayOrder.toIntOrNull() ?: 0
                        )
                        if (editingScheme == null) {
                            scope.launch { viewModel.addScheme(scheme) }
                        } else {
                            scope.launch { viewModel.updateScheme(scheme) }
                        }
                        showAddDialog = false
                        editingScheme = null
                        schemeId = ""
                        schemeName = ""
                        fullName = ""
                        profit = ""
                        tamilText = ""
                        displayOrder = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    editingScheme = null
                    schemeId = ""
                    schemeName = ""
                    fullName = ""
                    profit = ""
                    tamilText = ""
                    displayOrder = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Error dialog
    if (showErrorDialog) {
        SuccessDialogWithButton(
            paddingValues = PaddingValues(16.dp),
            title = "Error",
            description = errorMessage ?: "An error occurred",
            onClick = {
                showErrorDialog = false
                viewModel.clearMessages()
            }
        )
    }

    // Success dialog
    if (showSuccessDialog) {
        SuccessDialogWithButton(
            paddingValues = PaddingValues(16.dp),
            title = "Success",
            description = successMessage ?: "Operation completed successfully",
            onClick = {
                showSuccessDialog = false
                viewModel.clearMessages()
            }
        )
    }
}
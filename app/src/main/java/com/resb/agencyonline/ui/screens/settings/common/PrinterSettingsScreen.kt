package com.resb.agencyonline.ui.screens.settings.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.KitchenCategory
import com.resb.agencyonline.model.TblPrinterResponse
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.*
import com.resb.agencyonline.ui.viewModel.settings.common.PrinterSettingsViewModel
import com.resb.agencyonline.util.KitchenGroupDropdown
import com.resb.agencyonline.util.SuccessDialogWithButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrinterSettingsScreen(
    viewModel: PrinterSettingsViewModel = hiltViewModel(),
    onBackPressed: () -> Unit,
    navController: NavHostController
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val kitchenCategories by viewModel.kitchenCategories.collectAsStateWithLifecycle()
    val printerType by viewModel.printerType.collectAsStateWithLifecycle()
    val paperWidth by viewModel.paperWidth.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var printerToDelete by remember { mutableStateOf<TblPrinterResponse?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadPrinters()
    }
    BackHandler {
        navController.navigate("settings") {
            popUpTo("settings") { inclusive = true }
        }
    }

    LaunchedEffect(msg, errorMsg) {
        val m = msg
        val e = errorMsg
        if (m != null) {
            if (m.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        } else if (e != null) {
            failed = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Printer Settings",
                        color = SurfaceLight
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = SurfaceLight
                        )
                    }
                },
                actions = {

                    IconButton(onClick = { navController.navigate("bluetooth") }) {
                        Icon(
                            Icons.Default.Bluetooth,
                            contentDescription = "Bluetooth Printers",
                            tint = SurfaceLight
                        )
                    }

                    IconButton(onClick = { navController.navigate("printer_add_edit") }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Printer",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen
                ),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Printer Type Selection
            MobileOptimizedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Printer Connection Type",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = printerType == "BT",
                                onClick = { viewModel.savePrinterType("BT") }
                            )
                            Text(
                                text = "BT",
                                modifier = Modifier.clickable { viewModel.savePrinterType("BT") }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = printerType == "TCP",
                                onClick = { viewModel.savePrinterType("TCP") }
                            )
                            Text(
                                text = "TCP",
                                modifier = Modifier.clickable { viewModel.savePrinterType("TCP") }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = printerType == "POS",
                                onClick = { viewModel.savePrinterType("POS") }
                            )
                            Text(
                                text = "POS",
                                modifier = Modifier.clickable { viewModel.savePrinterType("POS") }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = printerType == "USB",
                                onClick = { viewModel.savePrinterType("USB") }
                            )
                            Text(
                                text = "USB",
                                modifier = Modifier.clickable { viewModel.savePrinterType("USB") }
                            )
                        }
                    }
                }
            }

            // Paper Width Selection
            MobileOptimizedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Paper Size",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = paperWidth == 58,
                                onClick = { viewModel.savePaperWidth(58) }
                            )
                            Text(
                                text = "2 inch (58mm)",
                                modifier = Modifier.clickable { viewModel.savePaperWidth(58) }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = paperWidth == 80,
                                onClick = { viewModel.savePaperWidth(80) }
                            )
                            Text(
                                text = "3 inch (80mm)",
                                modifier = Modifier.clickable { viewModel.savePaperWidth(80) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

            when (val state = uiState) {
                is PrinterSettingsViewModel.PrinterSettingsUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is PrinterSettingsViewModel.PrinterSettingsUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Error: ${state.message}")
                    }
                }

                is PrinterSettingsViewModel.PrinterSettingsUiState.Success -> {
                    if (state.printers.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No Printer available", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.printers) { printer ->
                                MobileOptimizedCard(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = printer.printer_name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = printer.kitchen_cat.kitchen_cat_name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = printer.ip_address,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Row {
                                            IconButton(onClick = { navController.navigate("printer_add_edit/${printer.printer_id}") }) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Edit",
                                                    tint = BluePrimary
                                                )
                                            }
                                            IconButton(onClick = { printerToDelete = printer }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    printerToDelete?.let { printer ->
        AlertDialog(
            onDismissRequest = { printerToDelete = null },
            title = { Text("Confirm Delete") },
            text = { Text("Are you sure you want to delete the printer '${printer.printer_name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePrinter(printer.printer_id)
                        printerToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { printerToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (success) {
        SuccessDialogWithButton(
            title = "Success",
            description = msg.toString(),
            onClick = {
                success = false
                viewModel.loadPrinters()
                viewModel.clearMessages()
            },
            onDismiss = { success = false },
            isError = false
        )
    }

    if (failed) {
        SuccessDialogWithButton(
            title = "Failure",
            description = errorMsg.toString(),
            onClick = {
                failed = false
                viewModel.loadPrinters()
                viewModel.clearMessages()
            },
            onDismiss = { failed = false },
            isError = true
        )
    }
}
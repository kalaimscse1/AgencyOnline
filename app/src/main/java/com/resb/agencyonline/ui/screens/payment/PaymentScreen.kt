package com.resb.agencyonline.ui.screens.payment

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.InvLedgerMaster
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.payment.PaymentViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerPaymentScreen(
    viewModel: PaymentViewModel = hiltViewModel(),
    drawerState: DrawerState,
    onBack: () -> Unit
) {
    val ledgerMasters by viewModel.ledgerMasters.collectAsState(initial = emptyList())
    val areas by viewModel.distinctPlaces.collectAsState(initial = emptyList())

    var selectedArea by remember { mutableStateOf<String?>(null) }
    var selectedLedger by remember { mutableStateOf<InvLedgerMaster?>(null) }
    var amount by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }

    val payModes = listOf("Cash", "Card", "UPI", "Others")
    var selectedPayMode by remember { mutableStateOf(payModes[0]) }

    var showAreaDialog by remember { mutableStateOf(false) }
    var showLedgerDialog by remember { mutableStateOf(false) }

    var ledgerSearch by remember { mutableStateOf("") }
    var areaSearch by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()

    val filteredLedgers = remember(ledgerMasters, selectedArea) {
        val customers = ledgerMasters
        if (selectedArea == null) customers else customers.filter { it.area == selectedArea }
    }

    val searchedFilteredLedgers = remember(filteredLedgers, ledgerSearch) {
        if (ledgerSearch.isBlank()) filteredLedgers
        else filteredLedgers.filter {
            (it.ledgerName?.contains(ledgerSearch, ignoreCase = true) == true) ||
            (it.place?.contains(ledgerSearch, ignoreCase = true) == true) ||
            (it.address1?.contains(ledgerSearch, ignoreCase = true) == true)
        }
    }

    val filteredAreas = remember(areas, areaSearch) {
        if (areaSearch.isBlank()) areas
        else areas.filter { it.contains(areaSearch, ignoreCase = true) }
    }

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Payment Receipt", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                drawerState.open()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = "Menu",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Area Selection
            OutlinedCard(
                onClick = { showAreaDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Area Filter", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            selectedArea ?: "All Areas",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Ledger Selection
            OutlinedCard(
                onClick = { showLedgerDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Party / Ledger *", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            selectedLedger?.ledgerName ?: "Tap to Select Party",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Amount *") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Payment Mode Selection
            Text("Payment Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                payModes.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .selectable(
                                selected = (mode == selectedPayMode),
                                onClick = { selectedPayMode = mode },
                                role = Role.RadioButton
                            )
                            .padding(horizontal = 4.dp)
                    ) {
                        RadioButton(
                            selected = (mode == selectedPayMode),
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryGreen)
                        )
                        Text(
                            text = mode,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            // Remarks Input
            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
                label = { Text("Remarks") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(12.dp)
            )

            // Outstanding Amount Display
            selectedLedger?.let { ledger ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Current Outstanding:",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "₹ ${ledger.outstanding ?: "0.00"}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Save Button
            Button(
                onClick = {
                    val amtValue = amount.toDoubleOrNull() ?: 0.0
                    selectedLedger?.let { ledger ->
                        viewModel.savePayment(ledger, amtValue, remarks, selectedPayMode)
                        onBack()
                    }
                },
                enabled = selectedLedger != null && amount.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                Text("SAVE PAYMENT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Area Selection Dialog
    if (showAreaDialog) {
        AlertDialog(
            onDismissRequest = { showAreaDialog = false; areaSearch = "" },
            title = { Text("Select Area") },
            text = {
                Column {
                    OutlinedTextField(
                        value = areaSearch,
                        onValueChange = { areaSearch = it },
                        placeholder = { Text("Search area...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (areaSearch.isNotEmpty()) {
                                IconButton(onClick = { areaSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 350.dp)) {
                        LazyColumn {
                            item {
                                ListItem(
                                    headlineContent = { Text("All Areas", fontWeight = FontWeight.Bold) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedArea = null
                                            showAreaDialog = false
                                            areaSearch = ""
                                        }
                                )
                                HorizontalDivider()
                            }
                            items(filteredAreas) { area ->
                                ListItem(
                                    headlineContent = { Text(area) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedArea = area
                                            showAreaDialog = false
                                            areaSearch = ""
                                            if (selectedLedger?.place != area) selectedLedger = null
                                        }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAreaDialog = false; areaSearch = "" }) { Text("Cancel") }
            }
        )
    }

    // Ledger Selection Dialog
    if (showLedgerDialog) {
        AlertDialog(
            onDismissRequest = { showLedgerDialog = false; ledgerSearch = "" },
            title = { Text("Select Party / Ledger") },
            text = {
                Column {
                    OutlinedTextField(
                        value = ledgerSearch,
                        onValueChange = { ledgerSearch = it },
                        placeholder = { Text("Search party or place...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (ledgerSearch.isNotEmpty()) {
                                IconButton(onClick = { ledgerSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 350.dp)) {
                        LazyColumn {
                            items(searchedFilteredLedgers) { ledger ->
                                ListItem(
                                    headlineContent = { Text(ledger.ledgerName ?: "", fontWeight = FontWeight.Bold) },
                                    supportingContent = { Text("${ledger.address1 ?: ""} | ${ledger.place ?: ""}", fontSize = 12.sp) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedLedger = ledger
                                            showLedgerDialog = false
                                            ledgerSearch = ""
                                        }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLedgerDialog = false; ledgerSearch = "" }) { Text("Cancel") }
            }
        )
    }
}

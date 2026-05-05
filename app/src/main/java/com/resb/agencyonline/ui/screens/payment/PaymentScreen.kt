package com.resb.agencyonline.ui.screens.payment


import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.InvLedgerMaster
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.payment.PaymentViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerPaymentScreen(viewModel: PaymentViewModel = hiltViewModel(), drawerState: DrawerState, onBack: () -> Unit) {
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
    val scope = rememberCoroutineScope()

    val filteredLedgers = remember(ledgerMasters, selectedArea) {
        val customers = ledgerMasters
        if (selectedArea == null) customers else customers.filter { it.place == selectedArea }
    }
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Payment Receipt", color = SurfaceLight) },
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
                            tint = SurfaceLight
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
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Select Area", style = MaterialTheme.typography.labelMedium)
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
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Select Party / Ledger", style = MaterialTheme.typography.labelMedium)
                        Text(
                            selectedLedger?.ledgerName ?: "Tap to Select",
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
                label = { Text("Amount") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )

            // Payment Mode Selection
            Text("Payment Mode", style = MaterialTheme.typography.titleSmall)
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
                            onClick = null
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
                minLines = 3
            )

            // Outstanding Amount Display
            selectedLedger?.let { ledger ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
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
                            style = MaterialTheme.typography.titleMedium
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

            Spacer(modifier = Modifier.weight(1f))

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
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text("SAVE PAYMENT", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    // Area Selection Dialog
    if (showAreaDialog) {
        AlertDialog(
            onDismissRequest = { showAreaDialog = false },
            title = { Text("Select Area") },
            text = {
                Box(modifier = Modifier.heightIn(max = 400.dp)) {
                    LazyColumn {
                        item {
                            ListItem(
                                headlineContent = { Text("All Areas") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedArea = null
                                        showAreaDialog = false
                                    }
                            )
                            HorizontalDivider()
                        }
                        items(areas) { area ->
                            ListItem(
                                headlineContent = { Text(area) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedArea = area
                                        showAreaDialog = false
                                        if (selectedLedger?.place != area) selectedLedger = null
                                    }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAreaDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Ledger Selection Dialog
    if (showLedgerDialog) {
        AlertDialog(
            onDismissRequest = { showLedgerDialog = false },
            title = { Text("Select Party") },
            text = {
                Box(modifier = Modifier.heightIn(max = 400.dp)) {
                    LazyColumn {
                        items(filteredLedgers) { ledger ->
                            ListItem(
                                headlineContent = { Text(ledger.ledgerName ?: "") },
                                supportingContent = { Text("${ledger.address1 ?: ""} | ${ledger.place ?: ""}") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedLedger = ledger
                                        showLedgerDialog = false
                                    }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLedgerDialog = false }) { Text("Cancel") }
            }
        )
    }
}

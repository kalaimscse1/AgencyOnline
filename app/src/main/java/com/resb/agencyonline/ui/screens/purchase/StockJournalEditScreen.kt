package com.resb.agencyonline.ui.screens.purchase

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.TblItemDetailsResponse
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.purchase.StockJournalViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockJournalEditScreen(
    billNo: String,
    viewModel: StockJournalViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val journalList by viewModel.journalList.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val journalItems by viewModel.editingJournalItems.collectAsState()
    
    var journalHeader by remember { mutableStateOf<com.resb.agencyonline.model.TblVoucherDetailsResponse?>(null) }
    var remarks by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadJournalList()
        viewModel.loadJournalDetails(billNo)
    }

    LaunchedEffect(journalList) {
        val found = journalList.find { it.member_id == billNo }
        if (found != null) {
            journalHeader = found
            remarks = found.narration
        }
    }

    LaunchedEffect(saveState) {
        if (saveState is StockJournalViewModel.SaveState.Success) {
            Toast.makeText(context, "Success", Toast.LENGTH_SHORT).show()
            onBack()
            viewModel.resetSaveState()
        } else if (saveState is StockJournalViewModel.SaveState.Error) {
            Toast.makeText(context, (saveState as StockJournalViewModel.SaveState.Error).message, Toast.LENGTH_LONG).show()
            viewModel.resetSaveState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Stock Journal", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen, titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Bill No: $billNo", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Date: ${journalHeader?.voucher_date ?: ""}", fontSize = 14.sp)
                    Text("Total Amount: ₹${journalHeader?.debit ?: 0.0}", fontSize = 14.sp, color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
                label = { Text("Remarks/Narration") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Items",
                        fontWeight = FontWeight.Bold,
                        color = PrimaryGreen
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (journalItems.isEmpty()) {
                        Text(
                            "No item details found for this bill.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        journalItems.forEach { detail ->
                            StockJournalItemDetailRow(detail)
                            if (detail != journalItems.last()) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Button(
                onClick = { 
                    // Update logic would go here if specialized API exists
                    // For now, providing the flow.
                    onBack()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                Text("Update Journal")
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Journal") },
            text = { Text("Are you sure you want to delete this stock journal entry ($billNo)? This will revert the stock changes.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteStockJournal(billNo)
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StockJournalItemDetailRow(detail: TblItemDetailsResponse) {
    val itemName = detail.item.menu_item_name
        .takeIf { it.isNotBlank() }
        ?: "Item #${detail.item.menu_item_id}"
    val quantityText = when {
        detail.bag_in > 0.0 -> "In: ${detail.bag_in}"
        detail.bag_out > 0.0 -> "Out: ${detail.bag_out}"
        else -> "Qty: 0"
    }
    val amount = if (detail.amount_in > 0.0) detail.amount_in else detail.amount_out

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(itemName, fontWeight = FontWeight.SemiBold)
        Text("Godown: ${detail.godown_id}", fontSize = 13.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(quantityText, fontSize = 13.sp)
            Text(
                "₹${String.format("%.2f", amount)}",
                fontSize = 13.sp,
                color = PrimaryGreen
            )
        }
    }
}

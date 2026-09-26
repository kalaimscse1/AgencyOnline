package com.resb.agencyonline.ui.screens.settings.common

import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.theme.GradientStart
import com.resb.agencyonline.ui.viewModel.settings.common.VoucherSettingsViewModel
import com.resb.agencyonline.util.CounterDropdown
import com.resb.agencyonline.util.VoucherTypeDropdown
import com.resb.agencyonline.model.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherSettingsScreen(
    viewModel: VoucherSettingsViewModel = hiltViewModel(),
    onBackPressed: () -> Unit,
    navController: NavHostController
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddSheet by remember { mutableStateOf(false) }
    var editingVoucher by remember { mutableStateOf<TblVoucherResponse?>(null) }
    var voucherToDelete by remember { mutableStateOf<TblVoucherResponse?>(null) }
    val counters by viewModel.counters.collectAsStateWithLifecycle()
    val voucherTypes by viewModel.voucherTypes.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.loadVouchers()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Voucher Settings", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen
                ), actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val nextCode = viewModel.getNextVoucherCode()
                            editingVoucher = TblVoucherResponse(
                                voucher_id = nextCode,
                                voucher_name = "",
                                voucher_type = "",
                                voucher_prefix = "",
                                voucher_suffix = "",
                                starting_no = "1",
                                is_active = true,
                                counter = TblCounter("", "", "", true),
                                barcode_prefix = "",
                                barcode_starting_no = "",
                                barcode_size = 0L
                            )
                            showAddSheet = true
                        }
                    }) {
                        Icon(
                            Icons.Default.Add, contentDescription = "Add Voucher",
                            tint = SurfaceLight
                        )
                    }
                },
                windowInsets = WindowInsets(0.dp)

            )
        }
    ) { paddingValues ->

        when (val state = uiState) {
            is VoucherSettingsViewModel.VoucherSettingsUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GradientStart)
                }
            }

            is VoucherSettingsViewModel.VoucherSettingsUiState.Success -> {
                if (state.vouchers.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No Voucher Available")
                    }
                } else {
                    // Display list of vouchers
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.vouchers) { voucher ->
                            VoucherCard(
                                voucher = voucher,
                                onEdit = {
                                    editingVoucher = voucher
                                    showAddSheet = true
                                },
                                onDelete = {
                                    voucherToDelete = voucher
                                }
                            )
                        }
                    }
                }
            }

            is VoucherSettingsViewModel.VoucherSettingsUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(state.message)
                }
            }
        }
        if (showAddSheet && editingVoucher != null) {
            val isEdit = uiState.let { if (it is VoucherSettingsViewModel.VoucherSettingsUiState.Success) it.vouchers.any { v -> v.voucher_id == editingVoucher?.voucher_id } else false }
            VoucherBottomSheet(
                title = if (isEdit) "Edit Voucher" else "Add Voucher",
                initialVoucher = editingVoucher,
                confirmText = if (isEdit) "Update" else "Add",
                onDismiss = { showAddSheet = false; editingVoucher = null },
                onConfirm = { updatedVoucher ->
                    if (!isEdit) {
                        viewModel.addVoucher(updatedVoucher)
                    } else {
                        viewModel.updateVoucher(updatedVoucher)
                    }
                    showAddSheet = false
                    editingVoucher = null
                },
                counters = counters,
                voucherTypes = voucherTypes
            )
        }

        voucherToDelete?.let { voucher ->
            AlertDialog(
                onDismissRequest = { voucherToDelete = null },
                title = { Text("Confirm Delete") },
                text = { Text("Are you sure you want to delete the voucher '${voucher.voucher_name}'?") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteVoucher(voucher.voucher_id)
                            voucherToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Confirm")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { voucherToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun VoucherCard(
    voucher: TblVoucherResponse,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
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
                    text = "${voucher.voucher_id} - ${voucher.voucher_name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Voucher Type: " + voucher.voucher_type,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Prefix: " + voucher.voucher_prefix,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Suffix: " + voucher.voucher_suffix,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Starting: " + voucher.starting_no,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = BluePrimary
                    )
                }
                IconButton(onClick = onDelete) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherBottomSheet(
    title: String,
    initialVoucher: TblVoucherResponse? = null,
    counters: List<TblCounter>,
    voucherTypes: List<TblVoucherType>,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (TblVoucherRequest) -> Unit
) {
    // Prefill state if editing, otherwise empty values
    var voucherName by remember { mutableStateOf(initialVoucher?.voucher_name ?: "") }
    var voucherPrefix by remember { mutableStateOf(initialVoucher?.voucher_prefix ?: "") }
    var voucherSuffix by remember { mutableStateOf(initialVoucher?.voucher_suffix ?: "") }
    var startingNo by remember { mutableStateOf(initialVoucher?.starting_no ?: "1") }
    var isActive by remember { mutableStateOf(initialVoucher?.is_active ?: true) }
    var counterId by remember { mutableStateOf(initialVoucher?.counter?.counter_id ?: "0") }
    var voucherTypeId by remember {
        mutableStateOf(
            initialVoucher?.voucher_type ?: ""
        )
    }
    var barcodePrefix by remember { mutableStateOf(initialVoucher?.barcode_prefix ?: "") }
    var barcodeStartingNo by remember { mutableStateOf(initialVoucher?.barcode_starting_no ?: "") }
    var barcodeSize by remember { mutableStateOf(initialVoucher?.barcode_size ?: 0L) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(50)
                        )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth().heightIn(max = 450.dp)
                .verticalScroll(scrollState)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Title
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Fields
            OutlinedTextField(
                value = initialVoucher?.voucher_id ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text("Voucher ID") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = voucherName,
                onValueChange = { voucherName = it },
                label = { Text("Voucher Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = voucherPrefix,
                onValueChange = { voucherPrefix = it },
                label = { Text("Prefix") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = voucherSuffix,
                onValueChange = { voucherSuffix = it },
                label = { Text("Suffix") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = startingNo,
                onValueChange = { input ->
                    startingNo = input
                },
                label = { Text("Starting No") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = barcodePrefix,
                onValueChange = { input ->
                    barcodePrefix = input
                },
                label = { Text("Barcode Prefix") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = barcodeStartingNo,
                onValueChange = { input ->
                    barcodeStartingNo = input
                },
                label = { Text("Barcode Starting No") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = barcodeSize.toString(),
                onValueChange = { input ->
                    barcodeSize = input.toLongOrNull() ?: 1L
                },
                label = { Text("Barcode Size") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            CounterDropdown(
                modifier = Modifier.fillMaxWidth(),
                label = "Select Counter",
                counters = counters,
                selectedCounter = counters.find { it.counter_id == counterId },
                onCounterSelected = { counterId = it.counter_id },
            )
            VoucherTypeDropdown(
                modifier = Modifier.fillMaxWidth(),
                label = "Select Voucher Type",
                voucherTypes = voucherTypes,
                selectedVoucherType = voucherTypes.find { it.voucher_type_name == voucherTypeId },
                onVoucherTypeSelected = { voucherTypeId = it.voucher_type_name },
            )

            // Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                }) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val updatedVoucher = TblVoucherRequest(
                            voucher_name = voucherName,
                            voucher_prefix = voucherPrefix,
                            voucher_suffix = voucherSuffix,
                            starting_no = startingNo,
                            voucher_id = initialVoucher?.voucher_id ?: "0",
                            counter_id = counterId,
                            is_active = isActive,
                            voucher_type = voucherTypeId,
                            barcode_prefix = barcodePrefix,
                            barcode_starting_no = barcodeStartingNo,
                            barcode_size = barcodeSize
                        )
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            onConfirm(updatedVoucher)
                        }
                    },
                    enabled = voucherName.isNotBlank(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(confirmText)
                }
            }
        }
    }
}

package com.resb.agencyonline.ui.screens.settings.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.TblCustomer
import com.resb.agencyonline.model.TblCustomerInfoRequest
import com.resb.agencyonline.ui.components.ModernDivider
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.CustomerSettingsViewModel
import com.resb.agencyonline.util.ReusableBottomSheet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerSettingsScreen(
    viewModel: CustomerSettingsViewModel = hiltViewModel(),
    onBackPressed: () -> Unit,
    navController: NavHostController
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsState()
    val customerGroups by viewModel.customerGroups.collectAsState()
    val additionalInfos by viewModel.additionalInfos.collectAsState()
    
    var showDialog by remember { mutableStateOf(false) }
    var selectedCustomer by remember { mutableStateOf<TblCustomer?>(null) }
    val scope = rememberCoroutineScope()
    
    // Form States
    var customerId by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var gstNo by remember { mutableStateOf("") }
    var isIgst by remember { mutableStateOf(false) }
    var isActive by remember { mutableStateOf(false) }
    var place by remember { mutableStateOf("") }
    var order by remember { mutableStateOf("") }
    var tamiltext by remember { mutableStateOf("") }
    var customerGroupId by remember { mutableStateOf("") }
    var customerGroupExpanded by remember { mutableStateOf(false) }
    
    // Multiple Additional Info States
    var additionalInfoList by remember { mutableStateOf(listOf<TblCustomerInfoRequest>()) }

    fun resetCustomerForm() {
        customerId = ""
        name = ""
        contact = ""
        email = ""
        address = ""
        gstNo = ""
        isIgst = false
        isActive = true
        place = ""
        order = ""
        tamiltext = ""
        customerGroupId = ""
        additionalInfoList = emptyList()
        customerGroupExpanded = false
    }

    LaunchedEffect(selectedCustomer, additionalInfos) {
        if (selectedCustomer != null) {
            val it = selectedCustomer!!
            customerId = it.customer_id
            name = it.customer_name
            contact = it.contact_no
            email = it.email_address
            address = it.address
            gstNo = it.gst_no
            isIgst = it.igst_status
            isActive = it.is_active
            place = it.place
            order = it.order.toString()
            tamiltext = it.tamiltext
            customerGroupId = it.customer_group_id
            
            additionalInfoList = additionalInfos.map { info ->
                TblCustomerInfoRequest(
                    customer_info_id = info.customer_info_id,
                    customer_id = info.customer.customer_id,
                    address = info.address, 
                    contact_no = info.contact_no,
                    is_active = info.is_active
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Customer Settings", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            Icons.Default.ArrowBack, contentDescription = "Back",
                            tint = SurfaceLight
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val nextCode = viewModel.getNextCustomerCode()
                            selectedCustomer = null
                            viewModel.clearAdditionalInfos()
                            resetCustomerForm()
                            customerId = nextCode
                            showDialog = true
                        }
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Customer", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->
        when (val state = uiState){
            is CustomerSettingsViewModel.UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is CustomerSettingsViewModel.UiState.Success -> {
                if (state.customers.isEmpty()){
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No Customers available", style = MaterialTheme.typography.bodyLarge)
                    }
                }else{
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                                           .padding(paddingValues),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(customers) { customer ->
                            CustomerItem(
                                customer = customer,
                                onClick = {
                                    viewModel.selectCustomer(customer)
                                    selectedCustomer = customer
                                    showDialog = true
                                },
                                onDelete = { viewModel.deleteCustomer(customer.customer_id) }
                            )
                        }
                    }
                }
            }
            is CustomerSettingsViewModel.UiState.Error -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Error: ${state.message}",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        if (showDialog) {
            AlertDialog(
                onDismissRequest = { showDialog = false },
                title = { Text(if (selectedCustomer == null) "Add Customer" else "Edit Customer") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customerId,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Customer Code") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact No") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = gstNo, onValueChange = { gstNo = it }, label = { Text("GST No") }, modifier = Modifier.fillMaxWidth())
                        ExposedDropdownMenuBox(
                            expanded = customerGroupExpanded,
                            onExpandedChange = {
                                if (customerGroups.isNotEmpty()) {
                                    customerGroupExpanded = it
                                }
                            }
                        ) {
                            val selectedGroup = customerGroups.firstOrNull {
                                it.customer_group_id == customerGroupId
                            }
                            OutlinedTextField(
                                value = selectedGroup?.let {
                                    "${it.group_name} (${it.customer_group_id})"
                                } ?: customerGroupId.ifBlank {
                                    "Select Customer Group"
                                },
                                onValueChange = {},
                                readOnly = true,
                                enabled = customerGroups.isNotEmpty(),
                                label = { Text("Customer Group") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(customerGroupExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = customerGroupExpanded,
                                onDismissRequest = { customerGroupExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("No Customer Group") },
                                    onClick = {
                                        customerGroupId = ""
                                        customerGroupExpanded = false
                                    }
                                )
                                customerGroups.forEach { group ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${group.group_name} (${group.customer_group_id})")
                                        },
                                        onClick = {
                                            customerGroupId = group.customer_group_id
                                            customerGroupExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(value = place, onValueChange = { place = it }, label = { Text("Place") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = order,
                            onValueChange = { order = it.filter(Char::isDigit) },
                            label = { Text("Order") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(value = tamiltext, onValueChange = { tamiltext = it }, label = { Text("Tamil Text") }, modifier = Modifier.fillMaxWidth())
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("IGST Status")
                            Switch(checked = isIgst, onCheckedChange = { isIgst = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Active")
                            Switch(checked = isActive, onCheckedChange = {
                                isActive = it
                            })
                        }

                        ModernDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Additional Information", style = MaterialTheme.typography.labelMedium, color = PrimaryGreen)
                            IconButton(onClick = {
                                additionalInfoList = additionalInfoList + TblCustomerInfoRequest(customer_id = customerId, address="", contact_no="")
                            }) {
                                Icon(Icons.Default.Add, contentDescription = "Add More Info", tint = PrimaryGreen)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val customer = TblCustomer(
                                customer_id = customerId,
                                customer_name = name,
                                contact_no = contact,
                                email_address = email,
                                address = address,
                                gst_no = gstNo,
                                is_active = isActive,
                                igst_status = isIgst,
                                place = place,
                                tamiltext = tamiltext,
                                order = order.toIntOrNull() ?: 0,
                                customer_group_id = customerGroupId
                            )
                            if (selectedCustomer == null) viewModel.saveCustomer(customer, additionalInfoList)
                            else viewModel.updateCustomer(customer)

                            showDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { showDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun CustomerItem(
    customer: TblCustomer,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "${customer.customer_id} - ${customer.customer_name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = customer.contact_no, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
            }
        }
    }
}

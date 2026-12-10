package com.resb.agencyonline.ui.screens.settings.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.GeneralSettings
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.GeneralSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralSettingsAddEditScreen(
    viewModel: GeneralSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    settingId: Int = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = settingId != 0

    var settingData by remember { mutableStateOf<GeneralSettings?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "companyNameFont" to FocusRequester(),
            "addressFont" to FocusRequester(),
            "discBy" to FocusRequester(),
            "discAmt" to FocusRequester(),
            "logoPath" to FocusRequester(),
            "logoSize" to FocusRequester(),
            "billFooter" to FocusRequester(),
            "remark1" to FocusRequester(),
            "remark2" to FocusRequester(),
            "businessDate" to FocusRequester(),
            "secretKey" to FocusRequester(),
            "accountKey" to FocusRequester(),
            "recipientNo" to FocusRequester()
        )
    }

    // Text fields
    var companyNameFont by remember { mutableStateOf(settingData?.company_name_font.toString() ?: "0") }
    var addressFont by remember { mutableStateOf(settingData?.address_font.toString() ?: "0") }
    var discBy by remember { mutableStateOf(settingData?.disc_by.toString() ?: "0") }
    var discAmt by remember { mutableStateOf(settingData?.disc_amt.toString() ?: "0.0") }
    var logoPath by remember { mutableStateOf(settingData?.logo_path ?: "") }
    var logoSize by remember { mutableStateOf(settingData?.logo_size.toString() ?: "0") }
    var billFooter by remember { mutableStateOf(settingData?.bill_footer ?: "") }
    var remark1 by remember { mutableStateOf(settingData?.remark1 ?: "") }
    var remark2 by remember { mutableStateOf(settingData?.remark2 ?: "") }
    var businessDate by remember { mutableStateOf(settingData?.business_date ?: "") }
    var secretKey by remember { mutableStateOf(settingData?.secret_key ?: "") }
    var accountKey by remember { mutableStateOf(settingData?.account_key ?: "") }
    var recipientNo by remember { mutableStateOf(settingData?.recipient_no ?: "") }

    // Switch fields
    var isTax by remember { mutableStateOf(settingData?.is_tax ?: false) }
    var isTaxIncluded by remember { mutableStateOf(settingData?.is_tax_included ?: false) }
    var isRoundOff by remember { mutableStateOf(settingData?.is_round_off ?: false) }
    var isAllowedDisc by remember { mutableStateOf(settingData?.is_allowed_disc ?: false) }
    var isTendered by remember { mutableStateOf(settingData?.is_tendered ?: false) }
    var isGstSummary by remember { mutableStateOf(settingData?.is_gst_summary ?: false) }
    var isReceipt by remember { mutableStateOf(settingData?.is_receipt ?: false) }
    var isKot by remember { mutableStateOf(settingData?.is_kot ?: false) }
    var isLogo by remember { mutableStateOf(settingData?.is_logo ?: false) }
    var isCess by remember { mutableStateOf(settingData?.is_cess ?: false) }
    var isDeliveryCharge by remember { mutableStateOf(settingData?.is_delivery_charge ?: false) }
    var isTableAllowed by remember { mutableStateOf(settingData?.is_table_allowed ?: true) }
    var isWaiterAllowed by remember { mutableStateOf(settingData?.is_waiter_allowed ?: true) }
    var menuShowInTime by remember { mutableStateOf(settingData?.menu_show_in_time ?: true) }
    var tamilReceiptPrint by remember { mutableStateOf(settingData?.tamil_receipt_print ?: false) }
    var isSplitGst by remember { mutableStateOf(settingData?.is_split_gst ?: false) }
    var isCompanyShow by remember { mutableStateOf(settingData?.is_company_show ?: false) }
    var isQrShow by remember { mutableStateOf(settingData?.is_qr_show ?: false) }
    var isAccounts by remember { mutableStateOf(settingData?.is_accounts ?: false) }
    var isInventory by remember { mutableStateOf(settingData?.is_inventory ?: false) }
    var isDraftBill by remember { mutableStateOf(settingData?.is_draft_bill ?: false) }
    var isOnline by remember { mutableStateOf(settingData?.is_online ?: false) }
    var isYearly by remember { mutableStateOf(settingData?.is_yearly ?: false) }
    var isOtp by remember { mutableStateOf(settingData?.is_otp ?: false) }

    // Load setting data if editing
    LaunchedEffect(settingId, uiState) {
        if (isEdit && settingId != 0) {
            val state = uiState
            if (state is GeneralSettingsViewModel.UiState.Success) {
                val foundSetting = state.generalSettings.find { it.id == settingId }
                if (foundSetting != null) {
                    settingData = foundSetting
                    companyNameFont = foundSetting.company_name_font.toString()
                    addressFont = foundSetting.address_font.toString()
                    isTax = foundSetting.is_tax
                    isTaxIncluded = foundSetting.is_tax_included
                    isRoundOff = foundSetting.is_round_off
                    isAllowedDisc = foundSetting.is_allowed_disc
                    discBy = foundSetting.disc_by.toString()
                    discAmt = foundSetting.disc_amt.toString()
                    isTendered = foundSetting.is_tendered
                    isGstSummary = foundSetting.is_gst_summary
                    isReceipt = foundSetting.is_receipt
                    isKot = foundSetting.is_kot
                    isLogo = foundSetting.is_logo
                    logoPath = foundSetting.logo_path
                    isCess = foundSetting.is_cess
                    isDeliveryCharge = foundSetting.is_delivery_charge
                    isTableAllowed = foundSetting.is_table_allowed
                    isWaiterAllowed = foundSetting.is_waiter_allowed
                    menuShowInTime = foundSetting.menu_show_in_time
                    tamilReceiptPrint = foundSetting.tamil_receipt_print
                    logoSize = foundSetting.logo_size.toString()
                    isSplitGst = foundSetting.is_split_gst
                    billFooter = foundSetting.bill_footer
                    isCompanyShow = foundSetting.is_company_show
                    isQrShow = foundSetting.is_qr_show
                    remark1 = foundSetting.remark1
                    remark2 = foundSetting.remark2
                    businessDate = foundSetting.business_date
                    isAccounts = foundSetting.is_accounts
                    isInventory = foundSetting.is_inventory
                    isDraftBill = foundSetting.is_draft_bill
                    isOnline = foundSetting.is_online
                    isYearly = foundSetting.is_yearly
                    isOtp = foundSetting.is_otp
                    secretKey = foundSetting.secret_key
                    accountKey = foundSetting.account_key
                    recipientNo = foundSetting.recipient_no
                }
            }
        }
    }

    // Focus on first field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["companyNameFont"]?.requestFocus()
    }

    BackHandler {
        navController.popBackStack()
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
                title = { Text(if (isEdit) "Edit General Settings" else "Add General Settings", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(scrollState)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FormTextField(
                value = companyNameFont,
                onValueChange = { companyNameFont = it.filter { it.isDigit() } },
                label = "Company Name Font",
                focusRequester = focusRequesters["companyNameFont"]!!,
                nextFocusRequester = focusRequesters["addressFont"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    keyboardType = KeyboardType.Number
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = addressFont,
                onValueChange = { addressFont = it.filter { it.isDigit() } },
                label = "Address Font",
                focusRequester = focusRequesters["addressFont"]!!,
                nextFocusRequester = focusRequesters["discBy"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    keyboardType = KeyboardType.Number
                ),
                scrollState = scrollState,
                scope = scope
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isTax,
                    onCheckedChange = { isTax = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Tax Applicable")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isTaxIncluded,
                    onCheckedChange = { isTaxIncluded = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Tax Included")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isRoundOff,
                    onCheckedChange = { isRoundOff = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("IS Round Off")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isAllowedDisc,
                    onCheckedChange = { isAllowedDisc = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Discount Allowed")
            }

            FormTextField(
                value = discBy,
                onValueChange = { discBy = it.filter { it.isDigit() } },
                label = "Discount By % OR Amount",
                focusRequester = focusRequesters["discBy"]!!,
                nextFocusRequester = focusRequesters["discAmt"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    keyboardType = KeyboardType.Number
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = discAmt,
                onValueChange = { discAmt = it },
                label = "Discount Amount",
                focusRequester = focusRequesters["discAmt"]!!,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    keyboardType = KeyboardType.Number
                ),
                scrollState = scrollState,
                scope = scope
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isTendered,
                    onCheckedChange = { isTendered = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("IS Tendered")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isGstSummary,
                    onCheckedChange = { isGstSummary = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Tax Summary in Bill")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isReceipt,
                    onCheckedChange = { isReceipt = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Print Bill")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isKot,
                    onCheckedChange = { isKot = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("KOT")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isLogo,
                    onCheckedChange = { isLogo = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Logo In Bill")
            }

            FormTextField(
                value = logoPath,
                onValueChange = { logoPath = it },
                label = "LOGO PATH",
                focusRequester = focusRequesters["logoPath"]!!,
                nextFocusRequester = focusRequesters["logoSize"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isCess,
                    onCheckedChange = { isCess = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Cess Applicable")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isDeliveryCharge,
                    onCheckedChange = { isDeliveryCharge = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Delivery Charge Applicable")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isWaiterAllowed,
                    onCheckedChange = { isWaiterAllowed = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Waiter Validation")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isTableAllowed,
                    onCheckedChange = { isTableAllowed = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Table Validation")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = menuShowInTime,
                    onCheckedChange = { menuShowInTime = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Menu Show In Time")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = tamilReceiptPrint,
                    onCheckedChange = { tamilReceiptPrint = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Receipt Print In Tamil")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isCompanyShow,
                    onCheckedChange = { isCompanyShow = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Show Company Details in Bill")
            }

            FormTextField(
                value = billFooter,
                onValueChange = { billFooter = it },
                label = "Bill Footer",
                focusRequester = focusRequesters["billFooter"]!!,
                nextFocusRequester = focusRequesters["logoSize"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = logoSize,
                onValueChange = { logoSize = it.filter { it.isDigit() } },
                label = "Logo Size",
                focusRequester = focusRequesters["logoSize"]!!,
                nextFocusRequester = focusRequesters["remark1"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    keyboardType = KeyboardType.Number
                ),
                scrollState = scrollState,
                scope = scope
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isSplitGst,
                    onCheckedChange = { isSplitGst = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Split GST")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isQrShow,
                    onCheckedChange = { isQrShow = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Show QR Code in Bill")
            }

            FormTextField(
                value = remark1,
                onValueChange = { remark1 = it },
                label = "Remark 1",
                focusRequester = focusRequesters["remark1"]!!,
                nextFocusRequester = focusRequesters["remark2"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = remark2,
                onValueChange = { remark2 = it },
                label = "Remark 2",
                focusRequester = focusRequesters["remark2"]!!,
                nextFocusRequester = focusRequesters["businessDate"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = businessDate,
                onValueChange = { businessDate = it },
                label = "Business Date",
                focusRequester = focusRequesters["businessDate"]!!,
                nextFocusRequester = focusRequesters["secretKey"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isAccounts,
                    onCheckedChange = { isAccounts = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Accounts Module Enabled")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isInventory,
                    onCheckedChange = { isInventory = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Inventory Module Enabled")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isDraftBill,
                    onCheckedChange = { isDraftBill = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Draft Bill")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isOnline,
                    onCheckedChange = { isOnline = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Online")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isYearly,
                    onCheckedChange = { isYearly = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("Yearly")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isOtp,
                    onCheckedChange = { isOtp = it }
                )
                Spacer(Modifier.width(16.dp))
                Text("OTP")
            }

            FormTextField(
                value = secretKey,
                onValueChange = { secretKey = it },
                label = "Secret Key",
                focusRequester = focusRequesters["secretKey"]!!,
                nextFocusRequester = focusRequesters["accountKey"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = accountKey,
                onValueChange = { accountKey = it },
                label = "Account Key",
                focusRequester = focusRequesters["accountKey"]!!,
                nextFocusRequester = focusRequesters["recipientNo"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = recipientNo,
                onValueChange = { recipientNo = it },
                label = "Recipient No",
                focusRequester = focusRequesters["recipientNo"]!!,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                scrollState = scrollState,
                scope = scope
            )

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val newSetting = GeneralSettings(
                            id = if (isEdit) settingId else 0,
                            company_name_font = companyNameFont.toIntOrNull() ?: 0,
                            address_font = addressFont.toIntOrNull() ?: 0,
                            is_tax = isTax,
                            is_tax_included = isTaxIncluded,
                            is_round_off = isRoundOff,
                            is_allowed_disc = isAllowedDisc,
                            disc_by = discBy.toIntOrNull() ?: 0,
                            disc_amt = discAmt.toDoubleOrNull() ?: 0.0,
                            is_tendered = isTendered,
                            is_gst_summary = isGstSummary,
                            is_receipt = isReceipt,
                            is_kot = isKot,
                            is_logo = isLogo,
                            logo_path = logoPath,
                            is_cess = isCess,
                            is_delivery_charge = isDeliveryCharge,
                            is_table_allowed = isTableAllowed,
                            is_waiter_allowed = isWaiterAllowed,
                            menu_show_in_time = menuShowInTime,
                            tamil_receipt_print = tamilReceiptPrint,
                            logo_size = logoSize.toLongOrNull() ?: 0L,
                            is_split_gst = isSplitGst,
                            bill_footer = billFooter,
                            is_company_show = isCompanyShow,
                            is_qr_show = isQrShow,
                            remark1 = remark1,
                            remark2 = remark2,
                            business_date = businessDate,
                            is_accounts = isAccounts,
                            is_inventory = isInventory,
                            is_draft_bill = isDraftBill,
                            is_online = isOnline,
                            is_yearly = isYearly,
                            is_otp = isOtp,
                            secret_key = secretKey,
                            account_key = accountKey,
                            recipient_no = recipientNo,
                            staff_incentive_production = false,
                            is_resb = false
                        )
                        viewModel.updateSettings(newSetting)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text(if (isEdit) "Update" else "Save")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = msg.toString(),
                    onClick = {
                        success = false
                        viewModel.loadSettings()
                        viewModel.clearMessages()
                        navController.popBackStack()
                    }
                )
            }

            if (failed) {
                SuccessDialogWithButton(
                    title = "Failure",
                    description = errorMsg.toString(),
                    onClick = {
                        failed = false
                        viewModel.loadSettings()
                        viewModel.clearMessages()
                    }
                )
            }
        }
    }
}
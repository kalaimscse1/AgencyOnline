package com.resb.agencyonline.ui.viewModel.payment

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.InvLedgerMaster
import com.resb.agencyonline.model.TblInvLedgerBalance
import com.resb.agencyonline.model.TblLedgerDetailIdRequest
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.repository.accounts.LedgerDetailsRepository
import com.resb.agencyonline.util.getCurrentDateModern
import com.resb.agencyonline.util.getCurrentTimeModern
import com.resb.agencyonline.util.toSafeDouble
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager,
    val ledgerDetailsRepository: LedgerDetailsRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    sealed class UiState {
        object Loading : UiState()
        data class Success(
            val ledgers: List<InvLedgerMaster>
        ) : UiState()
        data class Error(val message: String) : UiState()
    }

    val ledgerMasters = _uiState.map { state ->
        if (state is UiState.Success) state.ledgers else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val distinctPlaces = ledgerMasters.map { ledgers ->
        ledgers.mapNotNull { it.area }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadDetails()
    }

    fun loadDetails() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val companyCode = sessionManager.getCompanyCode() ?: ""

                val ledgers = apiService.findAllLedgerWithScheme(companyCode).body() ?: emptyList()


                _uiState.value = UiState.Success( ledgers)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }
    fun savePayment(ledger: InvLedgerMaster, amount: Double, remarks: String, payMode: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val date = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
                val voucher = apiService.getVoucherByCounterId(
                    sessionManager.getUser()?.counter_id!!,
                    sessionManager.getCompanyCode()?:"",
                    "ACCOUNTS"
                ).body()
                val entryNo = ledgerDetailsRepository.getEntryNo()
                val partyId = when (payMode) {
                    "Cash" -> 1
                    "Card" -> 2
                    "UPI" -> 3
                    else -> 26
                }
                val ledgerRequest= TblLedgerDetailIdRequest(
                    id = ledger.ledgerId?.toString() ?: "0",
                    bill_no = voucher?.voucher_id.toString(),
                    date = getCurrentDateModern(),
                    time = getCurrentTimeModern(),
                    party_member = voucher?.voucher_name ?: "",
                    member = voucher?.voucher_id.toString(),
                    member_id = entryNo["entry_no"]?:"",
                    purpose = remarks,
                    amount_in = amount,
                    amount_out = 0.0,
                    party_id = partyId.toString()
                )
                apiService.addLedgerDetails(ledgerRequest,
                    sessionManager.getCompanyCode()?:"")



                val balance = ledger.outstanding.toSafeDouble() ?: (0.0 - amount)
                apiService.updateLedgerBalance(
                    id = ledger.ledgerId?.toLong() ?: 0L,
                    request = TblInvLedgerBalance(
                        ledger_id = ledger.ledgerId?.toString() ?: "0",
                        balance = balance
                    ),
                    tenantId = sessionManager.getCompanyCode()?:""
                )
            }

        }
    }
}
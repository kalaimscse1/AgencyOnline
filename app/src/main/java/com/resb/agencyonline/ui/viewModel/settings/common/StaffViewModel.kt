package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.Role
import com.resb.agencyonline.model.TblCounter
import com.resb.agencyonline.model.TblStaff
import com.resb.agencyonline.model.TblStaffRequest
import com.resb.agencyonline.ui.repository.settings.CounterRepository
import com.resb.agencyonline.ui.repository.settings.RoleRepository
import com.resb.agencyonline.ui.repository.settings.StaffRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.resb.agencyonline.model.Area
import com.resb.agencyonline.model.TblGodown
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.repository.settings.TableRepository



@HiltViewModel
class StaffViewModel @Inject constructor(
    private val staffRepository: StaffRepository,
    private val areaRepository: TableRepository,
    private val roleRepository: RoleRepository,
    private val counterRepository: CounterRepository,
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) : ViewModel() {

    sealed class StaffUiState {
        object Loading : StaffUiState()
        data class Success(val staff: List<TblStaff>) : StaffUiState()
        data class Error(val message: String) : StaffUiState()
    }
    private val _uiState = MutableStateFlow<StaffUiState>(StaffUiState.Loading)
    val uiState: StateFlow<StaffUiState> = _uiState.asStateFlow()

    // Separate state for all items and filtered items
    private val _staff = MutableStateFlow<List<TblStaff>>(emptyList())
    val staff: StateFlow<List<TblStaff>> = _staff.asStateFlow()

    private val _filteredStaff = MutableStateFlow<List<TblStaff>>(emptyList())
    val filteredStaff: StateFlow<List<TblStaff>> = _filteredStaff.asStateFlow()

    private val _area = MutableStateFlow<List<Area>>(emptyList())
    val areas: StateFlow<List<Area>> = _area

    private val _counter = MutableStateFlow<List<TblCounter>>(emptyList())
    val counters: StateFlow<List<TblCounter>> = _counter

    private val _godown = MutableStateFlow<List<TblGodown>>(emptyList())
    val godowns: StateFlow<List<TblGodown>> = _godown

    private val _role = MutableStateFlow<List<Role>>(emptyList())
    val roles: StateFlow<List<Role>> = _role

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    init {
        loadStaff()
    }

    fun loadStaff() {
        viewModelScope.launch {
            _uiState.value = StaffUiState.Loading
            try {
                val staff = staffRepository.getAllStaff().sortedBy { it.staff_name }
                val areas = areaRepository.getAllAreas()
                val roles = roleRepository.getAllRoles()
                val godowns = apiService.getAllGodowns(sessionManager.getCompanyCode()?:"").body().orEmpty()
                val counters = counterRepository.getAllCounters()
                _area.value = areas
                _role.value = roles
                _counter.value = counters
                _godown.value = godowns
                _staff.value = staff
                _filteredStaff.value = staff
                _uiState.value = StaffUiState.Success(staff)
            } catch (e: Exception) {
                _uiState.value = StaffUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // Search functionality
    fun searchStaff(query: String) {
        val allItems = _staff.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.staff_name.contains(query, ignoreCase = true)
                        || it.staff_id.contains(query, ignoreCase = true)
                        || it.contact_no.contains(query, ignoreCase = true)
            }
        }
        _filteredStaff.value = filtered
    }

    suspend fun getNextStaffCode(): String {
        return staffRepository.getNextStaffCode()
    }

    fun addStaff(staff: TblStaffRequest) {
        viewModelScope.launch {
            try {
                // Check if staff already exists
                val checkResponse: ApiResponse<Boolean> = staffRepository.checkStaffExists(staff.staff_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = staffRepository.getNextStaffCode()
                    staffRepository.insertStaff(staff.copy(staff_id = nextCode))
                    loadStaff()
                    _successMessage.value = "Staff added successfully"
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Staff already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message
            }
        }
    }

    fun updateStaff(staff: TblStaffRequest) {
        viewModelScope.launch {
            try {
                // Check if staff already exists (excluding current)
                val checkResponse: ApiResponse<Boolean> = staffRepository.checkStaffExists(staff.staff_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with update
                    staffRepository.updateStaff(staff)
                    loadStaff()
                    _successMessage.value = "Staff updated successfully"
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Staff already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message
            }
        }
    }

    fun deleteStaff(staffId: String) {
        viewModelScope.launch {
            try {
                staffRepository.deleteStaff(staffId)
                loadStaff()
                _successMessage.value = "Staff deleted successfully"
            } catch (e: Exception) {
                _errorMessage.value = e.message
            }
        }
    }

    // Real-time check if staff name exists
    suspend fun checkStaffNameExists(name: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = staffRepository.checkStaffExists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}

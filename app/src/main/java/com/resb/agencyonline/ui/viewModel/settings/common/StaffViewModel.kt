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

data class StaffUiState(
    val staff: List<TblStaff> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class StaffViewModel @Inject constructor(
    private val staffRepository: StaffRepository,
    private val areaRepository: TableRepository,
    private val roleRepository: RoleRepository,
    private val counterRepository: CounterRepository,
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(StaffUiState())
    val uiState: StateFlow<StaffUiState> = _uiState.asStateFlow()

    private val _area = MutableStateFlow<List<Area>>(emptyList())
    val areas: StateFlow<List<Area>> = _area

    private val _counter = MutableStateFlow<List<TblCounter>>(emptyList())
    val counters: StateFlow<List<TblCounter>> = _counter

    private val _godown = MutableStateFlow<List<TblGodown>>(emptyList())
    val godowns: StateFlow<List<TblGodown>> = _godown

    private val _role = MutableStateFlow<List<Role>>(emptyList())
    val roles: StateFlow<List<Role>> = _role

    init {
        loadStaff()
    }

    private fun loadStaff() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val staff = staffRepository.getAllStaff()
                val areas = areaRepository.getAllAreas()
                val roles = roleRepository.getAllRoles()
                val godowns = apiService.getAllGodowns(sessionManager.getCompanyCode()?:"").body().orEmpty()
                val counters = counterRepository.getAllCounters()
                _area.value = areas
                _role.value = roles
                _counter.value = counters
                _godown.value = godowns
                _uiState.value = _uiState.value.copy(
                    staff = staff,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = e.message,
                    isLoading = false
                )
            }
        }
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
                    staffRepository.insertStaff(staff)
                    loadStaff()
                    _uiState.value = _uiState.value.copy(successMessage = "Staff added successfully")
                } else {
                    // Already exists
                    _uiState.value = _uiState.value.copy(errorMessage = checkResponse.message ?: "Staff already exists")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = e.message)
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
                    _uiState.value = _uiState.value.copy(successMessage = "Staff updated successfully")
                } else {
                    // Already exists
                    _uiState.value = _uiState.value.copy(errorMessage = checkResponse.message ?: "Staff already exists")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = e.message)
            }
        }
    }

    fun deleteStaff(staffId: String) {
        viewModelScope.launch {
            try {
                staffRepository.deleteStaff(staffId)
                loadStaff()
                _uiState.value = _uiState.value.copy(successMessage = "Staff deleted successfully")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = e.message)
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(
            errorMessage = null,
            successMessage = null
        )
    }
}

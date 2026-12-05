package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.TblGroupDetails
import com.resb.agencyonline.model.TblGroupNature
import com.resb.agencyonline.ui.repository.master.GroupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.resb.agencyonline.model.TblGroupRequest

@HiltViewModel
class GroupDetailsViewModel @Inject constructor(
    private val groupRepository: GroupRepository
) : ViewModel() {

    sealed class GroupUiState {
        object Loading : GroupUiState()
        data class Success(val groups: List<TblGroupDetails>) : GroupUiState()
        data class Error(val message: String) : GroupUiState()
    }

    private val _msg = MutableStateFlow<String>("")
    val msg: StateFlow<String> = _msg.asStateFlow()


    private val _groupState = MutableStateFlow<GroupUiState>(GroupUiState.Loading)
    val groupState: StateFlow<GroupUiState> = _groupState.asStateFlow()
    private val _groups = MutableStateFlow<List<TblGroupDetails>>(emptyList())
    val groups = _groups.asStateFlow()

    // ✅ Separate state for all items and filtered items
    private val _filteredGroups = MutableStateFlow<List<TblGroupDetails>>(emptyList())
    val filteredGroups: StateFlow<List<TblGroupDetails>> = _filteredGroups.asStateFlow()

    private val _groupNatures = MutableStateFlow<List<TblGroupNature>>(emptyList())
    val groupNatures = _groupNatures.asStateFlow()

    private val _orderBy = MutableStateFlow<String>("")
    val orderBy: StateFlow<String> = _orderBy.asStateFlow()
    fun loadGroups() {
        viewModelScope.launch {
            groupRepository.getGroups().let {
                val groupsList = it ?: emptyList()

                _groups.value = groupsList.sortedBy { group->group.group_name }
                _filteredGroups.value = groupsList.sortedBy { group->group.group_name } // Default view = all items
                _groupState.value = GroupUiState.Success(groupsList.sortedBy { group->group.group_name })
            }
        }
    }

    // ✅ Improved search using full list reference
    fun searchGroups(query: String) {
        val allItems = _groups.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.group_name.contains(query, ignoreCase = true)
            }
        }
        _filteredGroups.value = filtered
    }

    fun getOrderBy() {
        viewModelScope.launch {
            try {
                val response = groupRepository.getOrderBy()
                _orderBy.value = response["order_by"].toString()
            } catch (e: Exception) {
                _groupState.value = GroupUiState.Error(e.message ?: "Failed to getOrderBy")
            }
        }
    }

    fun loadGroupNature() {
        viewModelScope.launch {
            groupRepository.getGroupNatures().let {
                _groupNatures.value = it ?: emptyList()
            }
        }
    }

    fun addGroup(group: TblGroupRequest) {
        viewModelScope.launch {
            val res = groupRepository.checkExists(group.group_name)
            if (res.data==true){
                val nextCode = groupRepository.getNextGroupCode()
                val res = groupRepository.createGroup(group.copy(group_id = nextCode))
                if (res != null)
                    _msg.value = "Group added successfully"
            }
            else{
                val msg = res.message
                _msg.value = msg
            }
        }
    }

    fun updateGroup(group_id: String, group: TblGroupRequest) {
        viewModelScope.launch {
            val res = groupRepository.updateGroup(group_id, group)
            if (res != null)
                _msg.value = "Group modified successfully"
        }
    }
    fun clearMsg(){
        _msg.value = ""
    }
    fun deleteGroup(group_id: String) {
        viewModelScope.launch {
            val res = groupRepository.deleteGroup(group_id)
            if (res != null)
                _msg.value = "Group deleted successfully"
        }
    }

    fun checkExists(group_name: String) {
        viewModelScope.launch {
            try {
                val res = groupRepository.checkExists(group_name)
                if (res.data == false) {
                    val msg = res.message
                    _msg.value = msg
                }
            } catch (e: Exception) {

            }
        }
    }

    // Real-time check if group name exists (synchronous for real-time validation)
    suspend fun checkGroupExists(name: String): Boolean {
        try {
            val checkResponse = groupRepository.checkExists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }

}

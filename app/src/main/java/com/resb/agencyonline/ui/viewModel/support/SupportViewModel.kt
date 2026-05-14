package com.resb.agencyonline.ui.viewModel.support

import android.annotation.SuppressLint
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatMessage(
    val message: String,
    val isUser: Boolean
)

data class SupportUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage("Hello! I'm your Agency Online assistant. How can I help you manage your business today?", false)
    ),
    val inputText: String = "",
    val isLoading: Boolean = false
)

@HiltViewModel
class SupportViewModel @Inject constructor() : ViewModel() {
    private val _uiState = MutableStateFlow(SupportUiState())
    val uiState: StateFlow<SupportUiState> = _uiState.asStateFlow()

    // Gemini Model Setup
    // Removed explicit v1beta requestOptions as gemini-1.5-flash is stable in v1
    @SuppressLint("SecretInSource")
    private val generativeModel = GenerativeModel(
        modelName = "gemini-2.5-flash",
        apiKey = "AIzaSyAVTT6Ui_XWjDofBH6JQZd0plo7RJuG6P4"
    )

    fun onInputTextChanged(text: String) {
        _uiState.value = _uiState.value.copy(inputText = text)
    }

    fun sendMessage() {
        val userMessage = _uiState.value.inputText
        if (userMessage.isBlank()) return

        val currentMessages = _uiState.value.messages.toMutableList()
        currentMessages.add(ChatMessage(userMessage, true))

        _uiState.value = _uiState.value.copy(
            messages = currentMessages,
            inputText = "",
            isLoading = true
        )

        viewModelScope.launch {
            try {
                // Add context about the app to make the AI more helpful
                val prompt = "You are a support assistant for 'Agency Online', a business management app. " +
                            "User query: $userMessage"
                
                val response = generativeModel.generateContent(prompt)
                val aiResponse = response.text ?: "I'm sorry, I encountered an issue processing your request."
                
                val updatedMessages = _uiState.value.messages.toMutableList()
                updatedMessages.add(ChatMessage(aiResponse, false))
                
                _uiState.value = _uiState.value.copy(
                    messages = updatedMessages,
                    isLoading = false
                )
            } catch (e: Exception) {
                Log.e("SupportViewModel", "Error sending message", e)
                val updatedMessages = _uiState.value.messages.toMutableList()
                updatedMessages.add(ChatMessage("Sorry, I'm having trouble connecting right now. Please try again later.", false))
                _uiState.value = _uiState.value.copy(
                    messages = updatedMessages,
                    isLoading = false
                )
            }
        }
    }
}

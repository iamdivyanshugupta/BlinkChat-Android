package com.divyanshu.blinkchat.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.divyanshu.blinkchat.data.AuthApi
import com.divyanshu.blinkchat.data.AuthResult
import com.divyanshu.blinkchat.data.ChatMessage
import com.divyanshu.blinkchat.data.ChatSocketManager
import com.divyanshu.blinkchat.data.ConnectionStatus
import com.divyanshu.blinkchat.data.SessionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BlinkChatUiState(
    val isLoggedIn: Boolean = false,
    val username: String = "",
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val onlineUsers: List<String> = emptyList(),
    val unreadCounts: Map<String, Int> = emptyMap(),
    val selectedRecipient: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val isRecipientTyping: Boolean = false
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionManager = SessionManager(application)
    private val authApi = AuthApi()

    private val _uiState = MutableStateFlow(BlinkChatUiState())
    val uiState: StateFlow<BlinkChatUiState> = _uiState.asStateFlow()

    private var typingStopJob: Job? = null
    private var isTypingEmitted = false

    private val socketManager: ChatSocketManager = ChatSocketManager(
        onConnectionChanged = { status ->
            _uiState.update { it.copy(connectionStatus = status) }
        },
        onAuthError = {
            forceLogout("Session expired. Please log in again.")
        },
        onOnlineUsers = { users ->
            val currentUsername = _uiState.value.username
            val filtered = users.filter { it != currentUsername }.distinct()
            _uiState.update { it.copy(onlineUsers = filtered) }
        },
        onChatHistory = { history ->
            val state = _uiState.value
            val recipient = state.selectedRecipient ?: return@ChatSocketManager
            val filtered = history.filter {
                (it.sender == state.username && it.recipient == recipient) ||
                    (it.sender == recipient && it.recipient == state.username)
            }
            _uiState.update { it.copy(messages = filtered) }
        },
        onPrivateMessage = { message ->
            val state = _uiState.value
            val activeRecipient = state.selectedRecipient
            val isMe = message.sender == state.username && message.recipient == activeRecipient
            val isOther = message.sender == activeRecipient && message.recipient == state.username

            if (isMe || isOther) {
                _uiState.update { current ->
                    current.copy(messages = current.messages + message)
                }
                if (isOther) {
                    socketManager.markRead(message.sender)
                }
            } else if (message.recipient == state.username && message.sender != activeRecipient) {
                _uiState.update { current ->
                    val updated = current.unreadCounts.toMutableMap()
                    updated[message.sender] = (updated[message.sender] ?: 0) + 1
                    current.copy(unreadCounts = updated)
                }
            }
        },
        onMessagesRead = { by ->
            _uiState.update { state ->
                if (by != state.selectedRecipient) return@update state
                val updatedMessages = state.messages.map { msg ->
                    if (msg.sender == state.username && !msg.read) msg.copy(read = true) else msg
                }
                state.copy(messages = updatedMessages)
            }
        },
        onTyping = { sender, recipient ->
            val state = _uiState.value
            if (sender == state.selectedRecipient && recipient == state.username) {
                _uiState.update { it.copy(isRecipientTyping = true) }
            }
        },
        onStopTyping = { sender, recipient ->
            val state = _uiState.value
            if (sender == state.selectedRecipient && recipient == state.username) {
                _uiState.update { it.copy(isRecipientTyping = false) }
            }
        }
    )

    init {
        val savedUser = sessionManager.username
        val savedToken = sessionManager.token
        if (!savedUser.isNullOrBlank() && !savedToken.isNullOrBlank()) {
            startChat(savedUser, savedToken)
        }
    }

    fun login(username: String, password: String) {
        authenticate(isSignup = false, username = username, password = password)
    }

    fun signup(username: String, password: String) {
        authenticate(isSignup = true, username = username, password = password)
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    private fun authenticate(isSignup: Boolean, username: String, password: String) {
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        if (cleanUser.isEmpty() || cleanPass.isEmpty()) {
            _uiState.update { it.copy(authError = "Username and password are required") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, authError = null) }
            val result = if (isSignup) {
                authApi.signup(cleanUser, cleanPass)
            } else {
                authApi.login(cleanUser, cleanPass)
            }

            when (result) {
                is AuthResult.Success -> {
                    sessionManager.saveSession(result.username, result.token)
                    _uiState.update { it.copy(isAuthLoading = false, authError = null) }
                    startChat(result.username, result.token)
                }

                is AuthResult.Error -> {
                    _uiState.update { it.copy(isAuthLoading = false, authError = result.message) }
                }
            }
        }
    }

    private fun startChat(username: String, token: String) {
        _uiState.update {
            it.copy(
                isLoggedIn = true,
                username = username,
                authError = null
            )
        }
        socketManager.connect(token)
    }

    fun selectRecipient(recipient: String) {
        stopTypingImmediately()
        _uiState.update { state ->
            val updatedUnread = state.unreadCounts.toMutableMap().apply { remove(recipient) }
            state.copy(
                selectedRecipient = recipient,
                messages = emptyList(),
                isRecipientTyping = false,
                unreadCounts = updatedUnread
            )
        }
        socketManager.requestChatHistory(recipient)
    }

    fun closeChat() {
        stopTypingImmediately()
        _uiState.update {
            it.copy(
                selectedRecipient = null,
                messages = emptyList(),
                isRecipientTyping = false
            )
        }
    }

    fun sendMessage(text: String) {
        val clean = text.trim()
        val recipient = _uiState.value.selectedRecipient ?: return
        if (clean.isEmpty()) return

        stopTypingImmediately()
        socketManager.sendMessage(recipient, clean)
    }

    fun onInputChanged(text: String) {
        val recipient = _uiState.value.selectedRecipient ?: return
        if (text.isEmpty()) {
            stopTypingImmediately()
            return
        }
        if (!isTypingEmitted) {
            isTypingEmitted = true
            socketManager.sendTyping(recipient)
        }
        typingStopJob?.cancel()
        typingStopJob = viewModelScope.launch {
            delay(1000L)
            if (isTypingEmitted && _uiState.value.selectedRecipient == recipient) {
                isTypingEmitted = false
                socketManager.sendStopTyping(recipient)
            }
        }
    }

    private fun stopTypingImmediately() {
        typingStopJob?.cancel()
        typingStopJob = null
        val recipient = _uiState.value.selectedRecipient
        if (isTypingEmitted && recipient != null) {
            socketManager.sendStopTyping(recipient)
        }
        isTypingEmitted = false
    }

    fun logout() {
        stopTypingImmediately()
        socketManager.logoutAndDisconnect()
        sessionManager.clearSession()
        _uiState.value = BlinkChatUiState()
    }

    private fun forceLogout(message: String) {
        stopTypingImmediately()
        socketManager.disconnect()
        sessionManager.clearSession()
        _uiState.value = BlinkChatUiState(authError = message)
    }

    override fun onCleared() {
        super.onCleared()
        socketManager.disconnect()
    }
}

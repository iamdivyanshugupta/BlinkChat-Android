package com.divyanshu.blinkchat

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.divyanshu.blinkchat.ui.AuthScreen
import com.divyanshu.blinkchat.ui.ChatScreen
import com.divyanshu.blinkchat.ui.ChatViewModel
import com.divyanshu.blinkchat.ui.UsersScreen
import com.divyanshu.blinkchat.ui.theme.BlinkChatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            BlinkChatTheme {
                val vm: ChatViewModel = viewModel()
                val state by vm.uiState.collectAsState()

                if (!state.isLoggedIn) {
                    AuthScreen(
                        isLoading = state.isAuthLoading,
                        errorMessage = state.authError,
                        onLogin = vm::login,
                        onSignup = vm::signup,
                        onClearError = vm::clearAuthError
                    )
                } else if (state.selectedRecipient == null) {
                    UsersScreen(
                        currentUsername = state.username,
                        connectionStatus = state.connectionStatus,
                        onlineUsers = state.onlineUsers,
                        unreadCounts = state.unreadCounts,
                        onSelectUser = vm::selectRecipient,
                        onLogout = vm::logout
                    )
                } else {
                    BackHandler { vm.closeChat() }
                    val recipient = state.selectedRecipient!!
                    ChatScreen(
                        currentUsername = state.username,
                        recipient = recipient,
                        isRecipientOnline = state.onlineUsers.contains(recipient),
                        messages = state.messages,
                        isRecipientTyping = state.isRecipientTyping,
                        onBack = vm::closeChat,
                        onInputChanged = vm::onInputChanged,
                        onSendMessage = vm::sendMessage
                    )
                }
            }
        }
    }
}

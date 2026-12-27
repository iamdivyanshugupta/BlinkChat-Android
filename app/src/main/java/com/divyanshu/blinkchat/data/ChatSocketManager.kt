package com.divyanshu.blinkchat.data

import com.divyanshu.blinkchat.BuildConfig
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONArray
import org.json.JSONObject

class ChatSocketManager(
    private val onConnectionChanged: (ConnectionStatus) -> Unit,
    private val onAuthError: () -> Unit,
    private val onOnlineUsers: (List<String>) -> Unit,
    private val onChatHistory: (List<ChatMessage>) -> Unit,
    private val onPrivateMessage: (ChatMessage) -> Unit,
    private val onMessagesRead: (String) -> Unit,
    private val onTyping: (String, String) -> Unit,
    private val onStopTyping: (String, String) -> Unit
) {
    private var socket: Socket? = null

    fun connect(token: String) {
        disconnect()
        onConnectionChanged(ConnectionStatus.CONNECTING)

        val options = IO.Options().apply {
            auth = mapOf("token" to token)
            reconnection = true
            reconnectionAttempts = Int.MAX_VALUE
            reconnectionDelay = 1500L
            reconnectionDelayMax = 5000L
            timeout = 60_000L
            forceNew = true
        }

        val s = IO.socket(BuildConfig.BASE_URL, options)

        s.on(Socket.EVENT_CONNECT) {
            onConnectionChanged(ConnectionStatus.CONNECTED)
        }

        s.on(Socket.EVENT_DISCONNECT) {
            onConnectionChanged(ConnectionStatus.DISCONNECTED)
        }

        s.on(Socket.EVENT_CONNECT_ERROR) { args ->
            val first = args.firstOrNull()
            val message = when (first) {
                is JSONObject -> first.optString("message")
                is Throwable -> first.message.orEmpty()
                else -> first?.toString().orEmpty()
            }
            if (message.contains("Authentication error", ignoreCase = true)) {
                onAuthError()
            } else {
                onConnectionChanged(ConnectionStatus.CONNECTING)
            }
        }

        s.on("online users") { args ->
            val arr = args.firstOrNull() as? JSONArray ?: return@on
            val users = buildList {
                for (i in 0 until arr.length()) {
                    val user = arr.optString(i)
                    if (user.isNotBlank()) add(user)
                }
            }
            onOnlineUsers(users)
        }

        s.on("chat history") { args ->
            val arr = args.firstOrNull() as? JSONArray ?: return@on
            val history = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(parseMessage(obj))
                }
            }
            onChatHistory(history)
        }

        s.on("private message") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            onPrivateMessage(parseMessage(obj))
        }

        s.on("messages read") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            val by = obj.optString("by")
            if (by.isNotBlank()) onMessagesRead(by)
        }

        s.on("typing") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            onTyping(obj.optString("sender"), obj.optString("recipient"))
        }

        s.on("stop typing") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            onStopTyping(obj.optString("sender"), obj.optString("recipient"))
        }

        socket = s
        s.connect()
    }

    fun requestChatHistory(recipient: String) {
        socket?.emit("request chat history", JSONObject().put("recipient", recipient))
    }

    fun sendMessage(recipient: String, msg: String) {
        socket?.emit(
            "private message",
            JSONObject()
                .put("recipient", recipient)
                .put("msg", msg)
        )
    }

    fun markRead(from: String) {
        socket?.emit("mark read", JSONObject().put("from", from))
    }

    fun sendTyping(recipient: String) {
        socket?.emit("typing", JSONObject().put("recipient", recipient))
    }

    fun sendStopTyping(recipient: String) {
        socket?.emit("stop typing", JSONObject().put("recipient", recipient))
    }

    fun logoutAndDisconnect() {
        socket?.emit("manual logout")
        disconnect()
    }

    fun disconnect() {
        socket?.off()
        socket?.disconnect()
        socket = null
        onConnectionChanged(ConnectionStatus.DISCONNECTED)
    }

    private fun parseMessage(obj: JSONObject): ChatMessage {
        return ChatMessage(
            id = obj.optLong("id", 0L),
            sender = obj.optString("sender"),
            recipient = obj.optString("recipient"),
            msg = obj.optString("msg"),
            timestamp = obj.optString("timestamp"),
            read = obj.optInt("read", 0) == 1
        )
    }
}

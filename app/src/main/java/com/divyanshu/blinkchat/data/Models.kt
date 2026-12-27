package com.divyanshu.blinkchat.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ChatMessage(
    val id: Long = 0L,
    val sender: String,
    val recipient: String,
    val msg: String,
    val timestamp: String,
    val read: Boolean = false
)

sealed interface AuthResult {
    data class Success(val username: String, val token: String) : AuthResult
    data class Error(val message: String) : AuthResult
}

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

object TimestampFormatter {
    private val istZone: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")

    private fun parseTimestamp(timestamp: String): Date? {
        val trimmed = timestamp.trim()
        val formats = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (pattern in formats) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = utcZone
                    isLenient = false
                }
                return parser.parse(trimmed)
            } catch (_: Exception) {
                // Try next format
            }
        }
        return null
    }

    fun formatDateSeparator(timestamp: String): String {
        val date = parseTimestamp(timestamp) ?: return ""
        val msgCal = Calendar.getInstance(istZone).apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayCal = Calendar.getInstance(istZone).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffDays = ((todayCal.timeInMillis - msgCal.timeInMillis) / (1000L * 60 * 60 * 24)).toInt()
        return when (diffDays) {
            0 -> "Today"
            1 -> "Yesterday"
            else -> SimpleDateFormat("d MMMM yyyy", Locale("en", "IN")).apply {
                timeZone = istZone
            }.format(date)
        }
    }

    fun formatTime(timestamp: String): String {
        val date = parseTimestamp(timestamp) ?: return ""
        return SimpleDateFormat("hh:mm a", Locale("en", "IN")).apply {
            timeZone = istZone
        }.format(date)
    }
}

package com.divyanshu.blinkchat.data

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("blinkchat_session", Context.MODE_PRIVATE)

    var username: String?
        get() = prefs.getString(KEY_USERNAME, null)
        private set(value) {
            prefs.edit().putString(KEY_USERNAME, value).apply()
        }

    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        private set(value) {
            prefs.edit().putString(KEY_TOKEN, value).apply()
        }

    fun saveSession(username: String, token: String) {
        prefs.edit()
            .putString(KEY_USERNAME, username)
            .putString(KEY_TOKEN, token)
            .apply()
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_USERNAME = "username"
        private const val KEY_TOKEN = "token"
    }
}

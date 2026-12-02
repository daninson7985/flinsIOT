package com.example.myappeva

import android.content.Context
import android.content.SharedPreferences

class UserSession(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "UserSessionPrefs"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_ROLE = "user_role"

        const val ROLE_ADMIN = "ADMIN"
        const val ROLE_OPERATOR = "OPERADOR"
    }

    fun saveSession(email: String, name: String, role: String) {
        prefs.edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_USER_EMAIL, email)
            putString(KEY_USER_NAME, name)
            putString(KEY_USER_ROLE, role.uppercase())
            apply()
        }
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    fun getRole(): String {
        return prefs.getString(KEY_USER_ROLE, ROLE_OPERATOR) ?: ROLE_OPERATOR
    }

    fun isAdmin(): Boolean {
        return getRole() == ROLE_ADMIN
    }

    fun getUserEmail(): String {
        return prefs.getString(KEY_USER_EMAIL, "") ?: ""
    }

    fun getUserName(): String {
        return prefs.getString(KEY_USER_NAME, "Usuario") ?: "Usuario"
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}

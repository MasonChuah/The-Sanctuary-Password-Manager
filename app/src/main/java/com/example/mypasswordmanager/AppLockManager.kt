package com.example.mypasswordmanager

import android.util.Log

/**
 * Unlocked state exists only in memory for this process. After the app process is killed or
 * removed from recents, the user must authenticate again — no persistent "stay logged in".
 */
object AppLockManager {

    private const val TAG = "AppLockManager"

    @Volatile
    private var sessionUnlocked: Boolean = false

    fun markAuthenticated() {
        sessionUnlocked = true
        Log.d(TAG, "Session marked authenticated for current process.")
    }

    fun clearAuthentication() {
        sessionUnlocked = false
        Log.d(TAG, "Session cleared; authentication required.")
    }

    fun shouldRequireAuth(): Boolean {
        return !sessionUnlocked
    }
}

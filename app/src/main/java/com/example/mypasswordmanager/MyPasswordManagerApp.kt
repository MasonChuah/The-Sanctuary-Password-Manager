package com.example.mypasswordmanager

import android.app.Application

class MyPasswordManagerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PinManager.ensureInitialized(this)
    }
}

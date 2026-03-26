package com.example.mypasswordmanager

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class LoginActivity : AppCompatActivity() {

    private val pinBuffer = StringBuilder()
    private lateinit var pinDots: List<View>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login_root)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        pinDots = listOf(
            findViewById(R.id.pin_dot_1),
            findViewById(R.id.pin_dot_2),
            findViewById(R.id.pin_dot_3),
            findViewById(R.id.pin_dot_4),
        )
        bindPinPad()
        val biometricButton = findViewById<View>(R.id.btn_biometric)
        val biometricPulseRing = findViewById<View>(R.id.biometric_pulse_ring)
        biometricButton.setOnClickListener { maybeShowBiometricPrompt() }
        val biometricEnabled = SecurityPreferences.isBiometricEnabled(this) && canUseBiometric()
        biometricButton.visibility = if (biometricEnabled) View.VISIBLE else View.GONE
        biometricPulseRing.visibility = if (biometricEnabled) View.VISIBLE else View.GONE
        if (biometricEnabled) {
            startPulseAnimation(biometricPulseRing)
        }
        updatePinDots()
        if (biometricEnabled) {
            maybeShowBiometricPrompt()
        }
    }

    private fun bindPinPad() {
        val keyIds = listOf(
            R.id.key_0, R.id.key_1, R.id.key_2, R.id.key_3, R.id.key_4,
            R.id.key_5, R.id.key_6, R.id.key_7, R.id.key_8, R.id.key_9,
        )
        keyIds.forEach { id ->
            findViewById<TextView>(id).apply {
                applyPressScale(this)
                setOnClickListener {
                    if (pinBuffer.length >= PinManager.PIN_LENGTH) return@setOnClickListener
                    pinBuffer.append((it as TextView).text)
                    updatePinDots()
                    if (pinBuffer.length == PinManager.PIN_LENGTH) validatePin()
                }
            }
        }
        applyPressScale(findViewById(R.id.btn_backspace))
        applyPressScale(findViewById(R.id.btn_clear_pin))
        applyPressScale(findViewById(R.id.btn_biometric))
        findViewById<View>(R.id.btn_backspace).setOnClickListener {
            if (pinBuffer.isNotEmpty()) {
                pinBuffer.deleteCharAt(pinBuffer.lastIndex)
                updatePinDots()
            }
        }
        findViewById<View>(R.id.btn_clear_pin).setOnClickListener {
            pinBuffer.clear()
            updatePinDots()
        }
    }

    private fun startPulseAnimation(view: View) {
        view.animate()
            .scaleX(1.08f)
            .scaleY(1.08f)
            .alpha(0.2f)
            .setDuration(900)
            .withEndAction {
                view.scaleX = 1f
                view.scaleY = 1f
                view.alpha = 1f
                startPulseAnimation(view)
            }
            .start()
    }

    private fun applyPressScale(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90).start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
                }
            }
            false
        }
    }

    private fun validatePin() {
        if (PinManager.verifyPin(this, pinBuffer.toString())) {
            onAuthSuccess()
        } else {
            Toast.makeText(this, R.string.pin_error_wrong, Toast.LENGTH_SHORT).show()
            pinBuffer.clear()
            updatePinDots()
        }
    }

    private fun updatePinDots() {
        pinDots.forEachIndexed { index, view ->
            val resId = if (index < pinBuffer.length) R.drawable.bg_pin_dot_active else R.drawable.bg_pin_dot_inactive
            view.setBackgroundResource(resId)
        }
    }

    private fun maybeShowBiometricPrompt() {
        if (!SecurityPreferences.isBiometricEnabled(this) || !canUseBiometric()) return
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_title))
            .setSubtitle(getString(R.string.biometric_subtitle))
            .setNegativeButtonText(getString(R.string.use_pin_instead))
            .build()
        val biometricPrompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onAuthSuccess()
                }
            },
        )
        biometricPrompt.authenticate(promptInfo)
    }

    private fun canUseBiometric(): Boolean {
        val canAuth = BiometricManager.from(this).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK,
        )
        return canAuth == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun onAuthSuccess() {
        Log.d(TAG, "Authentication succeeded; unlocking session and opening vault.")
        AppLockManager.markAuthenticated()
        goToMain()
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private companion object {
        const val TAG = "LoginActivity"
    }
}

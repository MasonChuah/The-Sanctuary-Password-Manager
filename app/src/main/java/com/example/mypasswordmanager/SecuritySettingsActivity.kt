package com.example.mypasswordmanager

import android.os.Bundle
import android.content.Intent
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText

class SecuritySettingsActivity : AppCompatActivity() {

    private lateinit var editCurrentPin: TextInputEditText
    private lateinit var editNewPin: TextInputEditText
    private lateinit var editConfirmPin: TextInputEditText
    private lateinit var biometricSwitch: MaterialSwitch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_security_settings)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.security_settings_root)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar_security)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        editCurrentPin = findViewById(R.id.edit_current_pin)
        editNewPin = findViewById(R.id.edit_new_pin)
        editConfirmPin = findViewById(R.id.edit_confirm_pin)
        biometricSwitch = findViewById(R.id.switch_biometric)

        val biometricAvailable = canUseBiometric()
        biometricSwitch.isChecked = biometricAvailable && SecurityPreferences.isBiometricEnabled(this)
        biometricSwitch.isEnabled = biometricAvailable
        findViewById<View>(R.id.text_biometric_unavailable).visibility =
            if (biometricAvailable) View.GONE else View.VISIBLE
        biometricSwitch.setOnCheckedChangeListener { _, isChecked ->
            SecurityPreferences.setBiometricEnabled(this, isChecked)
        }

        findViewById<Button>(R.id.btn_save_pin).setOnClickListener { savePin() }
    }

    private fun savePin() {
        val currentPin = editCurrentPin.text?.toString().orEmpty()
        val newPin = editNewPin.text?.toString().orEmpty()
        val confirmPin = editConfirmPin.text?.toString().orEmpty()

        when {
            !PinManager.verifyPin(this, currentPin) -> {
                Toast.makeText(this, R.string.pin_change_current_wrong, Toast.LENGTH_SHORT).show()
            }
            !PinManager.isValidPinFormat(newPin) -> {
                Toast.makeText(this, R.string.pin_change_invalid_format, Toast.LENGTH_SHORT).show()
            }
            newPin != confirmPin -> {
                Toast.makeText(this, R.string.pin_change_mismatch, Toast.LENGTH_SHORT).show()
            }
            currentPin == newPin -> {
                Toast.makeText(this, R.string.pin_change_same_as_old, Toast.LENGTH_SHORT).show()
            }
            else -> {
                PinManager.savePin(this, newPin)
                Toast.makeText(this, R.string.pin_change_success, Toast.LENGTH_SHORT).show()
                AppLockManager.clearAuthentication()
                startActivity(
                    Intent(this, LoginActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    },
                )
                finish()
            }
        }
    }

    private fun canUseBiometric(): Boolean {
        val canAuth = BiometricManager.from(this).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK,
        )
        return canAuth == BiometricManager.BIOMETRIC_SUCCESS
    }
}

package com.example.mypasswordmanager

import android.app.Activity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class AddEntryActivity : AppCompatActivity() {

    companion object {
        const val TAG = "AddEntryActivity"
        const val EXTRA_ENTRY_ID = "extra_entry_id"
        private const val INVALID_ENTRY_ID = -1L
    }

    private var suppressSiteUrlFromWatcher = false
    /** Set after a successful save so finishing this screen reports RESULT_OK to Main. */
    private var savedSuccessfullyForResult = false
    private var loadedEntry: PasswordEntry? = null

    private lateinit var editSite: TextInputEditText
    private lateinit var editUrl: TextInputEditText
    private lateinit var editUser: TextInputEditText
    private lateinit var editPass: TextInputEditText
    private lateinit var strengthBar: LinearProgressIndicator
    private lateinit var securityScoreIndicator: LinearProgressIndicator
    private lateinit var textSecurityStrength: TextView
    private lateinit var textLastModified: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate(entryId=${intent.getLongExtra(EXTRA_ENTRY_ID, INVALID_ENTRY_ID)}, savedState=${savedInstanceState != null}, authRequired=${AppLockManager.shouldRequireAuth()})")
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_entry)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.add_entry_root)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar_add)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        editSite = findViewById(R.id.edit_site)
        editUrl = findViewById(R.id.edit_url)
        editUser = findViewById(R.id.edit_username)
        editPass = findViewById(R.id.edit_password)
        val btnSave = findViewById<Button>(R.id.btn_save)
        val btnUpdate = findViewById<Button>(R.id.btn_update)
        val btnDelete = findViewById<Button>(R.id.btn_delete)
        val btnGenerateFull = findViewById<Button>(R.id.btn_generate_full)
        strengthBar = findViewById(R.id.password_strength_bar)
        securityScoreIndicator = findViewById(R.id.security_score_indicator)
        textSecurityStrength = findViewById(R.id.text_security_strength)
        textLastModified = findViewById(R.id.text_last_modified)

        val entryId = intent.getLongExtra(EXTRA_ENTRY_ID, INVALID_ENTRY_ID)
        val isEditMode = entryId != INVALID_ENTRY_ID
        btnUpdate.isEnabled = !isEditMode
        btnDelete.isEnabled = !isEditMode

        supportActionBar?.title = if (isEditMode) {
            getString(R.string.update_entry)
        } else {
            getString(R.string.add_entry_title)
        }
        findViewById<TextView>(R.id.text_screen_headline).text = if (isEditMode) {
            getString(R.string.edit_credential_title)
        } else {
            getString(R.string.add_credential_headline)
        }

        editPass.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                updateStrengthIndicator(s?.toString().orEmpty())
            }
        })

        editSite.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (suppressSiteUrlFromWatcher) return
                val site = s?.toString().orEmpty()
                editUrl.setText(SiteUrlResolver.guessUrl(site))
            }
        })

        btnGenerateFull.setOnClickListener {
            val generated = generateStrongPassword(12)
            editPass.setText(generated)
            editPass.setSelection(generated.length)
        }
        applyPressScale(btnGenerateFull)
        applyPressScale(btnSave)
        applyPressScale(btnUpdate)
        applyPressScale(btnDelete)

        if (isEditMode) {
            btnSave.visibility = View.GONE
            btnUpdate.visibility = View.VISIBLE
            btnDelete.visibility = View.VISIBLE
            lifecycleScope.launch {
                val dao = AppDatabase.getInstance(applicationContext).passwordDao()
                val entry = withContext(Dispatchers.IO) { dao.getById(entryId) }
                if (entry == null) {
                    Log.w(TAG, "Edit entry not found for entryId=$entryId; closing screen.")
                    finish()
                    return@launch
                }
                loadedEntry = entry
                suppressSiteUrlFromWatcher = true
                try {
                    editSite.setText(entry.siteName)
                    editUser.setText(entry.username)
                    editPass.setText(CryptoUtils.decryptSafely(entry.password))
                    val url = entry.websiteUrl.ifBlank { SiteUrlResolver.guessUrl(entry.siteName) }
                    editUrl.setText(url)
                } finally {
                    suppressSiteUrlFromWatcher = false
                }
                textLastModified.text = formatTime(entry.lastModifiedAt)
                updateStrengthIndicator(editPass.text?.toString().orEmpty())
                btnUpdate.isEnabled = true
                btnDelete.isEnabled = true
            }
        } else {
            textLastModified.text = getString(R.string.last_modified_never)
            updateStrengthIndicator("")
        }

        btnSave.setOnClickListener {
            saveOrUpdate(isEdit = false, entryId = INVALID_ENTRY_ID)
        }

        btnUpdate.setOnClickListener {
            saveOrUpdate(isEdit = true, entryId = entryId)
        }

        btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm) { _, _ ->
                    lifecycleScope.launch {
                        val dao = AppDatabase.getInstance(applicationContext).passwordDao()
                        val targetId = loadedEntry?.id ?: entryId
                        withContext(Dispatchers.IO) {
                            dao.deleteById(targetId)
                        }
                        finish()
                    }
                }
                .show()
        }
    }

    private fun saveOrUpdate(isEdit: Boolean, entryId: Long) {
        val site = editSite.text?.toString()?.trim().orEmpty()
        val user = editUser.text?.toString()?.trim().orEmpty()
        val pass = editPass.text?.toString().orEmpty()
        val url = editUrl.text?.toString()?.trim().orEmpty().ifBlank { SiteUrlResolver.guessUrl(site) }
        if (site.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, R.string.error_fields_required, Toast.LENGTH_SHORT).show()
            return
        }
        val now = System.currentTimeMillis()
        lifecycleScope.launch {
            try {
                Log.d(TAG, "saveOrUpdate started(isEdit=$isEdit, entryId=$entryId)")
                val dao = AppDatabase.getInstance(applicationContext).passwordDao()
                val ok = withContext(Dispatchers.IO) {
                    if (isEdit) {
                        val targetId = loadedEntry?.id ?: entryId
                        if (targetId <= 0L) return@withContext false
                        val encryptedPassword = CryptoUtils.encrypt(pass)
                        val rows = dao.updateById(
                            id = targetId,
                            siteName = site,
                            username = user,
                            password = encryptedPassword,
                            websiteUrl = url,
                            lastModifiedAt = now,
                        )
                        if (rows > 0) {
                            loadedEntry = PasswordEntry(
                                id = targetId,
                                siteName = site,
                                username = user,
                                password = encryptedPassword,
                                websiteUrl = url,
                                lastModifiedAt = now,
                            )
                            true
                        } else if (dao.existsById(targetId)) {
                            Log.w(TAG, "Update returned 0 rows but entryId=$targetId still exists; treating as unchanged save.")
                            loadedEntry = PasswordEntry(
                                id = targetId,
                                siteName = site,
                                username = user,
                                password = encryptedPassword,
                                websiteUrl = url,
                                lastModifiedAt = now,
                            )
                            true
                        } else {
                            Log.w(TAG, "Update affected 0 rows and entryId=$targetId no longer exists.")
                            false
                        }
                    } else {
                        dao.insert(
                            PasswordEntry(
                                siteName = site,
                                username = user,
                                password = CryptoUtils.encrypt(pass),
                                websiteUrl = url,
                                lastModifiedAt = now,
                            ),
                        ) > 0L
                    }
                }
                Log.d(TAG, "saveOrUpdate completed(ok=$ok, isEdit=$isEdit, entryId=$entryId)")
                if (!ok) {
                    val err = if (isEdit) {
                        getString(R.string.error_update_failed)
                    } else {
                        getString(R.string.error_save_failed)
                    }
                    Toast.makeText(this@AddEntryActivity, err, Toast.LENGTH_LONG).show()
                    return@launch
                }
                val msg = if (isEdit) {
                    getString(R.string.toast_updated_success)
                } else {
                    getString(R.string.toast_saved_success)
                }
                Toast.makeText(this@AddEntryActivity, msg, Toast.LENGTH_SHORT).show()
                savedSuccessfullyForResult = true
                if (isEdit) {
                    textLastModified.text = formatTime(now)
                } else {
                    clearFormForNextNewEntry()
                }
            } catch (t: Throwable) {
                Log.e(TAG, "saveOrUpdate failed unexpectedly.", t)
                val err = if (isEdit) {
                    getString(R.string.error_update_failed)
                } else {
                    getString(R.string.error_save_failed)
                }
                Toast.makeText(this@AddEntryActivity, err, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun clearFormForNextNewEntry() {
        suppressSiteUrlFromWatcher = true
        try {
            editSite.text?.clear()
            editUser.text?.clear()
            editPass.text?.clear()
            editUrl.text?.clear()
        } finally {
            suppressSiteUrlFromWatcher = false
        }
        textLastModified.text = getString(R.string.last_modified_never)
        updateStrengthIndicator("")
    }

    override fun finish() {
        if (savedSuccessfullyForResult) {
            setResult(Activity.RESULT_OK)
        }
        super.finish()
    }

    private fun updateStrengthIndicator(password: String) {
        val s = PasswordStrengthEvaluator.evaluate(password)
        strengthBar.progress = s.progress
        strengthBar.setIndicatorColor(s.color)
        securityScoreIndicator.progress = s.progress
        securityScoreIndicator.setIndicatorColor(s.color)
        textSecurityStrength.text = s.label
    }

    private fun formatTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return getString(R.string.last_modified_not_recorded)
        val fmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.US)
        return fmt.format(Date(epochMillis))
    }

    private fun generateStrongPassword(length: Int): String {
        val upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val lower = "abcdefghijklmnopqrstuvwxyz"
        val digits = "0123456789"
        val symbols = "!@#$%^&*()-_=+[]{}?"
        val all = upper + lower + digits + symbols
        val random = SecureRandom()
        val chars = mutableListOf(
            randomChar(upper, random),
            randomChar(lower, random),
            randomChar(digits, random),
            randomChar(symbols, random),
        )
        repeat(length - chars.size) { chars += randomChar(all, random) }
        chars.shuffle()
        return chars.joinToString("")
    }

    private fun randomChar(pool: String, random: SecureRandom): Char {
        return pool[random.nextInt(pool.length)]
    }

    private fun applyPressScale(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
            }
            false
        }
    }

}

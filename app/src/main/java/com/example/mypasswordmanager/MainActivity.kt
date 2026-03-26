package com.example.mypasswordmanager

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: PasswordEntryAdapter
    private var allEntries: List<PasswordEntry> = emptyList()

    private val openAddEntry = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            findViewById<SearchView>(R.id.search_site).setQuery("", false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (AppLockManager.shouldRequireAuth()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        findViewById<MaterialToolbar>(R.id.toolbar).apply {
            inflateMenu(R.menu.main_menu)
            setOnMenuItemClickListener(::onToolbarMenuItemSelected)
        }

        adapter = PasswordEntryAdapter(
            onItemClick = { entry ->
                openAddEntry.launch(
                    Intent(this, AddEntryActivity::class.java).apply {
                        putExtra(AddEntryActivity.EXTRA_ENTRY_ID, entry.id)
                    },
                )
            },
            onCopyUsername = { entry ->
                copyToClipboard(entry.username, getString(R.string.copy_username_success))
            },
            onCopyPassword = { entry ->
                val plainPassword = CryptoUtils.decryptSafely(entry.password)
                copyToClipboard(plainPassword, getString(R.string.copy_password_success))
            },
        )
        findViewById<RecyclerView>(R.id.recycler_passwords).adapter = adapter

        findViewById<SearchView>(R.id.search_site).setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                filterAndShow(query.orEmpty())
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                filterAndShow(newText.orEmpty())
                return true
            }
        })

        findViewById<FloatingActionButton>(R.id.fab_add).setOnClickListener {
            openAddEntry.launch(Intent(this, AddEntryActivity::class.java))
        }
        findViewById<View>(R.id.btn_security_settings).setOnClickListener {
            startActivity(Intent(this, SecuritySettingsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadPasswords()
    }

    private fun loadPasswords() {
        lifecycleScope.launch {
            val list = withContext(Dispatchers.IO) {
                val dao = AppDatabase.getInstance(applicationContext).passwordDao()
                val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                if (!prefs.getBoolean(KEY_SEED_INSERTED, false)) {
                    if (dao.getAll().isEmpty()) {
                        dao.insertAll(PasswordSeedData.entries)
                    }
                    prefs.edit().putBoolean(KEY_SEED_INSERTED, true).apply()
                }
                dao.getAll()
            }
            allEntries = list
            filterAndShow(findViewById<SearchView>(R.id.search_site).query?.toString().orEmpty())
        }
    }

    private fun filterAndShow(query: String) {
        val filtered = if (query.isBlank()) {
            allEntries
        } else {
            allEntries.filter { it.siteName.contains(query, ignoreCase = true) }
        }
        adapter.submitList(filtered)
    }

    private fun copyToClipboard(value: String, message: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("password_manager_value", value))
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun onToolbarMenuItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_security_settings -> {
                startActivity(Intent(this, SecuritySettingsActivity::class.java))
                true
            }
            else -> false
        }
    }

    private companion object {
        const val PREFS_NAME = "mypasswordmanager_prefs"
        const val KEY_SEED_INSERTED = "password_seed_inserted"
    }
}

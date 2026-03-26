package com.example.mypasswordmanager

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PasswordEntryAdapter(
    private val onItemClick: (PasswordEntry) -> Unit,
    private val onCopyUsername: (PasswordEntry) -> Unit,
    private val onCopyPassword: (PasswordEntry) -> Unit,
) : RecyclerView.Adapter<PasswordEntryAdapter.VH>() {

    private var items: List<PasswordEntry> = emptyList()

    fun submitList(list: List<PasswordEntry>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_password_entry, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position], onItemClick, onCopyUsername, onCopyPassword)
    }

    override fun getItemCount(): Int = items.size

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val siteName: TextView = itemView.findViewById(R.id.text_site_name)
        private val username: TextView = itemView.findViewById(R.id.text_username)
        private val copyUsername: View = itemView.findViewById(R.id.btn_copy_username)
        private val copyPassword: View = itemView.findViewById(R.id.btn_copy_password)

        fun bind(
            entry: PasswordEntry,
            onItemClick: (PasswordEntry) -> Unit,
            onCopyUsername: (PasswordEntry) -> Unit,
            onCopyPassword: (PasswordEntry) -> Unit,
        ) {
            siteName.text = entry.siteName
            username.text = entry.username
            itemView.setOnClickListener { onItemClick(entry) }
            copyUsername.setOnClickListener { onCopyUsername(entry) }
            copyPassword.setOnClickListener { onCopyPassword(entry) }
        }
    }
}

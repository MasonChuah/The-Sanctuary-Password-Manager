package com.example.mypasswordmanager

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "password_entries")
data class PasswordEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val siteName: String,
    val username: String,
    val password: String,
    val websiteUrl: String = "",
    val lastModifiedAt: Long = 0L,
)

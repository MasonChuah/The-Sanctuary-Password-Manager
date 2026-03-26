package com.example.mypasswordmanager

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query

@Dao
interface PasswordDao {

    @Insert
    suspend fun insert(entry: PasswordEntry): Long

    @Insert
    suspend fun insertAll(entries: List<PasswordEntry>)

    @Delete
    suspend fun delete(entry: PasswordEntry)

    @Query(
        """
        UPDATE password_entries
        SET siteName = :siteName,
            username = :username,
            password = :password,
            websiteUrl = :websiteUrl,
            lastModifiedAt = :lastModifiedAt
        WHERE id = :id
        """,
    )
    suspend fun updateById(
        id: Long,
        siteName: String,
        username: String,
        password: String,
        websiteUrl: String,
        lastModifiedAt: Long,
    ): Int

    @Query("SELECT EXISTS(SELECT 1 FROM password_entries WHERE id = :id)")
    suspend fun existsById(id: Long): Boolean

    @Query("SELECT * FROM password_entries ORDER BY siteName COLLATE NOCASE ASC")
    suspend fun getAll(): List<PasswordEntry>

    @Query("SELECT * FROM password_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PasswordEntry?

    @Query("DELETE FROM password_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

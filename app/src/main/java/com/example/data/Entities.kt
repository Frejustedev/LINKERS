package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val colorHex: String
)

@Entity(tableName = "links")
data class Link(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val url: String,
    val title: String,
    val description: String? = null,
    val categoryId: Int? = null,
    val isFavorite: Boolean = false,
    val hasReminder: Boolean = false,
    val dueDate: Long? = null,
    val isPeriodic: Boolean = false,
    val periodicIntervalDays: Int? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val imageUrl: String? = null,
    val clickCount: Int = 0,
    val lastOpenedTimestamp: Long? = null,
    val lastEditedTimestamp: Long = System.currentTimeMillis(),
    val fullTextContent: String? = null
)

@Entity(tableName = "local_users")
data class LocalUser(
    @PrimaryKey val email: String,
    val name: String,
    val passwordHash: String,
    val isBackupOnlineEnabled: Boolean = false
)

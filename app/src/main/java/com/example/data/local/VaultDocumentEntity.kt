package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_documents")
data class VaultDocumentEntity(
    @PrimaryKey val id: String,
    val categoryKey: String,
    val encryptedPayload: String,
    val isPinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val lastAccessedAt: Long,
)

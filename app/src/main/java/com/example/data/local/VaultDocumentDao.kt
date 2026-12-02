package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDocumentDao {
    @Query("SELECT * FROM vault_documents ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<VaultDocumentEntity>>

    @Query("SELECT * FROM vault_documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VaultDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VaultDocumentEntity)

    @Query("UPDATE vault_documents SET lastAccessedAt = :timestamp WHERE id = :id")
    suspend fun updateLastAccessed(id: String, timestamp: Long)

    @Query("UPDATE vault_documents SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePinned(id: String, isPinned: Boolean, updatedAt: Long)

    @Query("DELETE FROM vault_documents WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM vault_documents")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM vault_documents")
    suspend fun count(): Int
}

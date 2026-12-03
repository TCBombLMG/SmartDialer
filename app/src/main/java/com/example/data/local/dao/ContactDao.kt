package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ContactEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {
  @Query(
    "SELECT * FROM contacts ORDER BY LOWER(CASE WHEN firstName != '' THEN firstName WHEN lastName != '' THEN lastName ELSE phoneNumber END) ASC, LOWER(lastName) ASC"
  )
  fun observeAllContacts(): Flow<List<ContactEntity>>

  @Query(
    "SELECT * FROM contacts WHERE isFavorite = 1 ORDER BY CASE WHEN speedDialOrder > 0 THEN 0 ELSE 1 END, speedDialOrder ASC, LOWER(CASE WHEN firstName != '' THEN firstName WHEN lastName != '' THEN lastName ELSE phoneNumber END) ASC"
  )
  fun observeFavorites(): Flow<List<ContactEntity>>

  @Query(
    "SELECT * FROM contacts WHERE isFavorite = 1 ORDER BY CASE WHEN speedDialOrder > 0 THEN 0 ELSE 1 END, speedDialOrder ASC, LOWER(CASE WHEN firstName != '' THEN firstName WHEN lastName != '' THEN lastName ELSE phoneNumber END) ASC"
  )
  suspend fun getFavoritesSnapshot(): List<ContactEntity>

  @Query("SELECT COALESCE(MAX(speedDialOrder), 0) FROM contacts WHERE isFavorite = 1")
  suspend fun getMaxSpeedDialOrder(): Int

  @Query("SELECT * FROM contacts WHERE id = :id")
  fun observeContactById(id: Long): Flow<ContactEntity?>

  @Query("SELECT * FROM contacts WHERE id = :id")
  suspend fun getContactById(id: Long): ContactEntity?

  @Query("SELECT * FROM contacts WHERE normalizedPhone = :normalizedPhone AND normalizedPhone != '' LIMIT 1")
  suspend fun findByNormalizedPhone(normalizedPhone: String): ContactEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(contact: ContactEntity): Long

  @Update
  suspend fun update(contact: ContactEntity)

  @Query(
    "UPDATE contacts SET isFavorite = :isFavorite, speedDialOrder = :speedDialOrder, updatedAt = :updatedAt WHERE id = :id"
  )
  suspend fun updateFavoriteAndOrder(
    id: Long,
    isFavorite: Boolean,
    speedDialOrder: Int,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query("UPDATE contacts SET speedDialOrder = :speedDialOrder, updatedAt = :updatedAt WHERE id = :id")
  suspend fun updateSpeedDialOrder(
    id: Long,
    speedDialOrder: Int,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query("DELETE FROM contacts WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM contacts")
  suspend fun deleteAll()
}

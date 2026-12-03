package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class ContactEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val firstName: String = "",
  val lastName: String = "",
  val company: String = "",
  val phoneNumber: String = "",
  val normalizedPhone: String = "",
  val phoneLabel: String = "mobile",
  val email: String = "",
  val notes: String = "",
  val photoPath: String? = null,
  val avatarColorIndex: Int = 0,
  val isFavorite: Boolean = false,
  val speedDialOrder: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
) {
  val fullName: String
    get() =
      listOf(firstName.trim(), lastName.trim())
        .filter { it.isNotEmpty() }
        .joinToString(" ")
        .ifBlank { company.trim().ifBlank { phoneNumber.ifBlank { "Unnamed" } } }

  val initials: String
    get() {
      val f = firstName.trim().firstOrNull()?.uppercaseChar()
      val l = lastName.trim().firstOrNull()?.uppercaseChar()
      return when {
        f != null && l != null -> "$f$l"
        f != null -> "$f"
        l != null -> "$l"
        company.trim().isNotEmpty() -> company.trim().first().uppercaseChar().toString()
        else -> "#"
      }
    }

  val sortSectionLetter: String
    get() {
      val firstChar = fullName.trim().firstOrNull()?.uppercaseChar() ?: '#'
      return if (firstChar in 'A'..'Z') firstChar.toString() else "#"
    }
}

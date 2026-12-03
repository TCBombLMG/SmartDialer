package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CallDirection {
  OUTGOING,
  INCOMING,
  MISSED,
}

@Entity(tableName = "call_records")
data class CallRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val phoneNumber: String,
  val normalizedPhone: String,
  val contactId: Long? = null,
  val displayName: String,
  val callType: String = CallDirection.OUTGOING.name,
  val timestamp: Long = System.currentTimeMillis(),
  val durationSeconds: Long = 0L,
  val systemCallId: Long? = null,
  val isWifiCall: Boolean = false,
)

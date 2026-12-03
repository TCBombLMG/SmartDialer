package com.example.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CallLog
import androidx.core.content.ContextCompat
import com.example.data.local.dao.CallRecordDao
import com.example.data.local.dao.ContactDao
import com.example.data.local.entity.CallDirection
import com.example.data.local.entity.CallRecordEntity
import com.example.data.local.entity.ContactEntity
import com.example.util.PhoneFormatUtils
import com.example.util.PhotoStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class DialerRepository(
  private val context: Context,
  private val contactDao: ContactDao,
  private val callRecordDao: CallRecordDao,
) {
  val allContacts: Flow<List<ContactEntity>> = contactDao.observeAllContacts()
  val favoriteContacts: Flow<List<ContactEntity>> = contactDao.observeFavorites()
  val allRecents: Flow<List<CallRecordEntity>> = callRecordDao.observeAllRecents()
  val missedRecents: Flow<List<CallRecordEntity>> = callRecordDao.observeMissedRecents()

  fun observeContact(id: Long): Flow<ContactEntity?> = contactDao.observeContactById(id)

  suspend fun getContact(id: Long): ContactEntity? = contactDao.getContactById(id)

  suspend fun saveContact(
    existingId: Long?,
    firstName: String,
    lastName: String,
    company: String,
    phoneNumber: String,
    phoneLabel: String,
    email: String,
    notes: String,
    photoPath: String?,
    avatarColorIndex: Int,
    isFavorite: Boolean,
  ): Long {
    val now = System.currentTimeMillis()
    val normalized = PhoneFormatUtils.normalizePhoneNumber(phoneNumber)
    if (existingId != null && existingId > 0L) {
      val existing = contactDao.getContactById(existingId)
      if (existing != null && existing.photoPath != photoPath) {
        PhotoStorageHelper.deletePhotoIfOwned(context, existing.photoPath)
      }
      val speedDialOrder =
        when {
          !isFavorite -> 0
          existing != null && existing.speedDialOrder > 0 -> existing.speedDialOrder
          else -> contactDao.getMaxSpeedDialOrder() + 1
        }
      val updated =
        ContactEntity(
          id = existingId,
          firstName = firstName.trim(),
          lastName = lastName.trim(),
          company = company.trim(),
          phoneNumber = phoneNumber.trim(),
          normalizedPhone = normalized,
          phoneLabel = phoneLabel.ifBlank { "mobile" },
          email = email.trim(),
          notes = notes.trim(),
          photoPath = photoPath,
          avatarColorIndex = avatarColorIndex,
          isFavorite = isFavorite,
          speedDialOrder = speedDialOrder,
          createdAt = existing?.createdAt ?: now,
          updatedAt = now,
        )
      contactDao.update(updated)
      return existingId
    } else {
      val speedDialOrder =
        if (isFavorite) contactDao.getMaxSpeedDialOrder() + 1 else 0
      val inserted =
        ContactEntity(
          firstName = firstName.trim(),
          lastName = lastName.trim(),
          company = company.trim(),
          phoneNumber = phoneNumber.trim(),
          normalizedPhone = normalized,
          phoneLabel = phoneLabel.ifBlank { "mobile" },
          email = email.trim(),
          notes = notes.trim(),
          photoPath = photoPath,
          avatarColorIndex = avatarColorIndex,
          isFavorite = isFavorite,
          speedDialOrder = speedDialOrder,
          createdAt = now,
          updatedAt = now,
        )
      return contactDao.insert(inserted)
    }
  }

  suspend fun toggleFavorite(contactId: Long, isFavorite: Boolean) {
    val newOrder = if (isFavorite) contactDao.getMaxSpeedDialOrder() + 1 else 0
    contactDao.updateFavoriteAndOrder(
      id = contactId,
      isFavorite = isFavorite,
      speedDialOrder = newOrder,
    )
  }

  suspend fun moveFavorite(contactId: Long, delta: Int) {
    val current = contactDao.getFavoritesSnapshot().toMutableList()
    val index = current.indexOfFirst { it.id == contactId }
    val targetIndex = index + delta
    if (index < 0 || targetIndex !in current.indices) return
    val item = current.removeAt(index)
    current.add(targetIndex, item)
    current.forEachIndexed { idx, contact ->
      val desiredOrder = idx + 1
      if (contact.speedDialOrder != desiredOrder) {
        contactDao.updateSpeedDialOrder(contact.id, desiredOrder)
      }
    }
  }

  suspend fun deleteContact(contactId: Long) {
    val existing = contactDao.getContactById(contactId)
    PhotoStorageHelper.deletePhotoIfOwned(context, existing?.photoPath)
    contactDao.deleteById(contactId)
  }

  suspend fun importPickedPhoto(uri: Uri): String? {
    return PhotoStorageHelper.savePickedPhoto(context, uri)
  }

  suspend fun deleteTempPhoto(path: String?) {
    PhotoStorageHelper.deletePhotoIfOwned(context, path)
  }

  suspend fun logOutgoingCall(
    rawPhone: String,
    matchedContact: ContactEntity? = null,
    durationSeconds: Long = 0L,
    isWifiCall: Boolean = false,
  ): Long {
    val normalized = PhoneFormatUtils.normalizePhoneNumber(rawPhone)
    val resolvedContact =
      matchedContact ?: if (normalized.isNotEmpty()) contactDao.findByNormalizedPhone(normalized) else null
    val display =
      resolvedContact?.fullName ?: PhoneFormatUtils.formatForDisplay(rawPhone).ifBlank { rawPhone }
    return callRecordDao.insert(
      CallRecordEntity(
        phoneNumber = rawPhone.trim(),
        normalizedPhone = normalized,
        contactId = resolvedContact?.id,
        displayName = display,
        callType = CallDirection.OUTGOING.name,
        timestamp = System.currentTimeMillis(),
        durationSeconds = durationSeconds.coerceAtLeast(0L),
        isWifiCall = isWifiCall,
      )
    )
  }

  suspend fun syncSystemCallLog(): Boolean =
    withContext(Dispatchers.IO) {
      val hasPermission =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
          PackageManager.PERMISSION_GRANTED
      if (!hasPermission) return@withContext false

      runCatching {
        val projection =
          arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
          )
        context.contentResolver
          .query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC",
          )
          ?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
            val numberIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
            val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
            val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
            val durationIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)

            var count = 0
            while (cursor.moveToNext() && count < 100) {
              count++
              val sysId = cursor.getLong(idIdx)
              val rawNumber = cursor.getString(numberIdx).orEmpty().trim()
              if (rawNumber.isEmpty()) continue
              val cachedName = cursor.getString(nameIdx)?.trim().orEmpty()
              val sysType = cursor.getInt(typeIdx)
              val timestamp = cursor.getLong(dateIdx)
              val durationSec = cursor.getLong(durationIdx).coerceAtLeast(0L)

              val direction =
                when (sysType) {
                  CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                  CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                  CallLog.Calls.MISSED_TYPE,
                  CallLog.Calls.REJECTED_TYPE -> CallDirection.MISSED
                  else -> continue
                }

              val normalized = PhoneFormatUtils.normalizePhoneNumber(rawNumber)
              val existingBySysId = callRecordDao.findBySystemCallId(sysId)
              if (existingBySysId != null) {
                if (
                  existingBySysId.durationSeconds != durationSec ||
                    existingBySysId.callType != direction.name
                ) {
                  callRecordDao.updateDurationAndSystemId(
                    id = existingBySysId.id,
                    durationSeconds = durationSec,
                    callType = direction.name,
                    systemCallId = sysId,
                  )
                }
                continue
              }

              val matchedAppLogged =
                if (normalized.isNotEmpty()) {
                  callRecordDao.findRecentAppLoggedMatch(
                    normalizedPhone = normalized,
                    timestamp = timestamp,
                  )
                } else null

              if (matchedAppLogged != null) {
                callRecordDao.updateDurationAndSystemId(
                  id = matchedAppLogged.id,
                  durationSeconds = durationSec,
                  callType = direction.name,
                  systemCallId = sysId,
                )
              } else {
                val matchedContact =
                  if (normalized.isNotEmpty()) contactDao.findByNormalizedPhone(normalized) else null
                val display =
                  matchedContact?.fullName
                    ?: cachedName.ifBlank {
                      PhoneFormatUtils.formatForDisplay(rawNumber).ifBlank { rawNumber }
                    }
                callRecordDao.insert(
                  CallRecordEntity(
                    phoneNumber = rawNumber,
                    normalizedPhone = normalized,
                    contactId = matchedContact?.id,
                    displayName = display,
                    callType = direction.name,
                    timestamp = timestamp,
                    durationSeconds = durationSec,
                    systemCallId = sysId,
                  )
                )
              }
            }
          }
        true
      }.getOrDefault(false)
    }

  suspend fun deleteRecent(id: Long) {
    callRecordDao.deleteById(id)
  }

  suspend fun clearAllRecents() {
    callRecordDao.clearAll()
  }

  suspend fun eraseAllLocalData() {
    withContext(Dispatchers.IO) {
      val photosDir = java.io.File(context.filesDir, "contact_photos")
      if (photosDir.exists()) {
        photosDir.deleteRecursively()
      }
    }
    contactDao.deleteAll()
    callRecordDao.clearAll()
  }
}

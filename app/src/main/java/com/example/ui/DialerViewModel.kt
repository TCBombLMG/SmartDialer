package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CallRecordEntity
import com.example.data.local.entity.ContactEntity
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DialerRepository
import com.example.util.PhoneFormatUtils
import com.example.util.WifiStatusObserver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RecentsFilter {
  ALL,
  MISSED,
}

data class FrequentContactSuggestion(
  val contact: ContactEntity,
  val callCount: Int,
)

class DialerViewModel(
  appContext: Context,
  private val repository: DialerRepository,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  val isWifiConnected: StateFlow<Boolean> =
    WifiStatusObserver.observeWifiConnected(appContext)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false,
      )

  val userPreferences: StateFlow<UserPreferences> =
    preferencesRepository.userPreferences.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = UserPreferences(),
    )

  val allContacts: StateFlow<List<ContactEntity>> =
    repository.allContacts.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val favoriteContacts: StateFlow<List<ContactEntity>> =
    repository.favoriteContacts.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val frequentUnpinnedContacts: StateFlow<List<FrequentContactSuggestion>> =
    combine(allContacts, repository.allRecents) { contacts, records ->
        val contactsById = contacts.associateBy { it.id }
        val contactsByPhone =
          contacts.filter { it.normalizedPhone.isNotEmpty() }.associateBy { it.normalizedPhone }
        val counts = LinkedHashMap<Long, Int>()
        records.forEach { rec ->
          val contact =
            rec.contactId?.let { contactsById[it] } ?: contactsByPhone[rec.normalizedPhone]
          if (contact != null && !contact.isFavorite && contact.phoneNumber.isNotBlank()) {
            counts[contact.id] = (counts[contact.id] ?: 0) + 1
          }
        }
        counts.entries
          .sortedByDescending { it.value }
          .take(6)
          .mapNotNull { (id, count) ->
            contactsById[id]?.let { FrequentContactSuggestion(contact = it, callCount = count) }
          }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  private val _recentsFilter = MutableStateFlow(RecentsFilter.ALL)
  val recentsFilter: StateFlow<RecentsFilter> = _recentsFilter

  val recents: StateFlow<List<CallRecordEntity>> =
    combine(repository.allRecents, _recentsFilter) { list, filter ->
        when (filter) {
          RecentsFilter.ALL -> list
          RecentsFilter.MISSED -> list.filter { it.callType == "MISSED" }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery

  val filteredContacts: StateFlow<List<ContactEntity>> =
    combine(allContacts, _searchQuery) { contacts, query ->
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) {
          contacts
        } else {
          val queryDigits = PhoneFormatUtils.digitsOnly(trimmed)
          contacts.filter { contact ->
            contact.fullName.lowercase().contains(trimmed) ||
              contact.company.lowercase().contains(trimmed) ||
              contact.email.lowercase().contains(trimmed) ||
              (queryDigits.isNotEmpty() &&
                PhoneFormatUtils.digitsOnly(contact.phoneNumber).contains(queryDigits))
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  private val _dialedDigits = MutableStateFlow("")
  val dialedDigits: StateFlow<String> = _dialedDigits

  val matchedKeypadContact: StateFlow<ContactEntity?> =
    combine(allContacts, _dialedDigits) { contacts, digits ->
        val typedDigits = PhoneFormatUtils.digitsOnly(digits)
        if (typedDigits.length < 3) {
          null
        } else {
          contacts.firstOrNull { contact ->
            val contactDigits = PhoneFormatUtils.digitsOnly(contact.phoneNumber)
            contactDigits.isNotEmpty() &&
              (contactDigits == typedDigits ||
                (typedDigits.length >= 7 && contactDigits.endsWith(typedDigits)) ||
                contactDigits.startsWith(typedDigits))
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
      )

  fun observeContact(contactId: Long): Flow<ContactEntity?> =
    repository.observeContact(contactId)

  suspend fun getContact(contactId: Long): ContactEntity? = repository.getContact(contactId)

  fun appendDigit(digit: Char) {
    if (_dialedDigits.value.length < 22) {
      _dialedDigits.value += digit
    }
  }

  fun replaceLastZeroWithPlus() {
    val current = _dialedDigits.value
    if (current.endsWith("0")) {
      _dialedDigits.value = current.dropLast(1) + "+"
    } else if (current.isEmpty()) {
      _dialedDigits.value = "+"
    }
  }

  fun backspaceDigit() {
    val current = _dialedDigits.value
    if (current.isNotEmpty()) {
      _dialedDigits.value = current.dropLast(1)
    }
  }

  fun clearDialedDigits() {
    _dialedDigits.value = ""
  }

  fun setDialedDigits(raw: String) {
    val sanitized = raw.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }.take(22)
    _dialedDigits.value = sanitized
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setRecentsFilter(filter: RecentsFilter) {
    _recentsFilter.value = filter
  }

  private val _isSyncingCallLog = MutableStateFlow(false)
  val isSyncingCallLog: StateFlow<Boolean> = _isSyncingCallLog

  fun syncDeviceCallLog() {
    if (_isSyncingCallLog.value) return
    viewModelScope.launch {
      _isSyncingCallLog.value = true
      try {
        repository.syncSystemCallLog()
      } finally {
        _isSyncingCallLog.value = false
      }
    }
  }

  fun recordOutgoingCall(
    rawPhone: String,
    matchedContact: ContactEntity? = null,
    isWifiCall: Boolean = false,
  ) {
    viewModelScope.launch {
      repository.logOutgoingCall(
        rawPhone = rawPhone,
        matchedContact = matchedContact,
        isWifiCall = isWifiCall,
      )
    }
  }

  fun deleteRecent(id: Long) {
    viewModelScope.launch { repository.deleteRecent(id) }
  }

  fun clearAllRecents() {
    viewModelScope.launch { repository.clearAllRecents() }
  }

  fun toggleFavorite(contactId: Long, isFavorite: Boolean) {
    viewModelScope.launch { repository.toggleFavorite(contactId, isFavorite) }
  }

  fun moveFavorite(contactId: Long, delta: Int) {
    viewModelScope.launch { repository.moveFavorite(contactId, delta) }
  }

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
    return repository.saveContact(
      existingId = existingId,
      firstName = firstName,
      lastName = lastName,
      company = company,
      phoneNumber = phoneNumber,
      phoneLabel = phoneLabel,
      email = email,
      notes = notes,
      photoPath = photoPath,
      avatarColorIndex = avatarColorIndex,
      isFavorite = isFavorite,
    )
  }

  fun deleteContact(contactId: Long, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      repository.deleteContact(contactId)
      onDeleted()
    }
  }

  suspend fun importPickedPhoto(uri: Uri): String? = repository.importPickedPhoto(uri)

  fun discardUnusedPhoto(path: String?) {
    viewModelScope.launch { repository.deleteTempPhoto(path) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
  }

  fun setKeypadTones(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setKeypadTones(enabled) }
  }

  fun setHapticFeedback(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setHapticFeedback(enabled) }
  }

  fun setWifiCallingEnabled(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setWifiCallingEnabled(enabled) }
  }

  fun eraseAllLocalData(onComplete: () -> Unit = {}) {
    viewModelScope.launch {
      repository.eraseAllLocalData()
      _dialedDigits.value = ""
      _searchQuery.value = ""
      onComplete()
    }
  }
}

class DialerViewModelFactory(
  private val appContext: Context,
  private val repository: DialerRepository,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(DialerViewModel::class.java)) {
      return DialerViewModel(appContext.applicationContext, repository, preferencesRepository) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}

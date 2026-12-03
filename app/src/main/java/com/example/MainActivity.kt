package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.DialerDatabase
import com.example.data.local.entity.ContactEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DialerRepository
import com.example.ui.DialerViewModel
import com.example.ui.DialerViewModelFactory
import com.example.ui.components.AppearanceSettingsSheet
import com.example.ui.screens.ContactDetailScreen
import com.example.ui.screens.ContactEditorScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.KeypadScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.theme.DialerTheme
import com.example.util.CallLaunchResult
import com.example.util.DialpadTonePlayer
import com.example.util.SystemPhoneLauncher
import kotlinx.coroutines.launch

private const val ROUTE_FAVORITES = "favorites"
private const val ROUTE_RECENTS = "recents"
private const val ROUTE_CONTACTS = "contacts"
private const val ROUTE_KEYPAD = "keypad"
private const val ROUTE_CONTACT_DETAIL = "contact_detail/{contactId}"
private const val ROUTE_CONTACT_EDITOR =
  "contact_editor?contactId={contactId}&prefillPhone={prefillPhone}&prefillFavorite={prefillFavorite}"

private data class DialerTab(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val dialerTabs = listOf(
  DialerTab(
    route = ROUTE_FAVORITES,
    labelRes = R.string.tab_favorites,
    selectedIcon = Icons.Rounded.Star,
    unselectedIcon = Icons.Outlined.StarOutline,
    testTag = "tab_favorites",
  ),
  DialerTab(
    route = ROUTE_RECENTS,
    labelRes = R.string.tab_recents,
    selectedIcon = Icons.Rounded.Schedule,
    unselectedIcon = Icons.Outlined.Schedule,
    testTag = "tab_recents",
  ),
  DialerTab(
    route = ROUTE_CONTACTS,
    labelRes = R.string.tab_contacts,
    selectedIcon = Icons.Rounded.Contacts,
    unselectedIcon = Icons.Outlined.Contacts,
    testTag = "tab_contacts",
  ),
  DialerTab(
    route = ROUTE_KEYPAD,
    labelRes = R.string.tab_keypad,
    selectedIcon = Icons.Rounded.Dialpad,
    unselectedIcon = Icons.Outlined.Dialpad,
    testTag = "tab_keypad",
  ),
)

class MainActivity : ComponentActivity() {
  private var incomingDialNumber by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    extractDialIntent(intent)

    val database = DialerDatabase.getInstance(applicationContext)
    val repository =
      DialerRepository(
        context = applicationContext,
        contactDao = database.contactDao(),
        callRecordDao = database.callRecordDao(),
      )
    val preferencesRepository = UserPreferencesRepository(applicationContext)
    val factory = DialerViewModelFactory(applicationContext, repository, preferencesRepository)

    setContent {
      val viewModel: DialerViewModel = viewModel(factory = factory)
      val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()

      DialerTheme(themeMode = preferences.themeMode) {
        DialerApp(
          viewModel = viewModel,
          incomingDialNumber = incomingDialNumber,
          onIncomingDialConsumed = { incomingDialNumber = null },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractDialIntent(intent)
  }

  private fun extractDialIntent(intent: Intent?) {
    if (intent?.action == Intent.ACTION_DIAL || intent?.action == Intent.ACTION_VIEW) {
      val data = intent.data
      if (data?.scheme == "tel") {
        val number = data.schemeSpecificPart.orEmpty()
        if (number.isNotBlank()) {
          incomingDialNumber = number
        }
      }
    }
  }
}

@Composable
private fun DialerApp(
  viewModel: DialerViewModel,
  incomingDialNumber: String?,
  onIncomingDialConsumed: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()
  val isWifiConnected by viewModel.isWifiConnected.collectAsStateWithLifecycle()
  val allContacts by viewModel.allContacts.collectAsStateWithLifecycle()
  val filteredContacts by viewModel.filteredContacts.collectAsStateWithLifecycle()
  val favoriteContacts by viewModel.favoriteContacts.collectAsStateWithLifecycle()
  val frequentSuggestions by viewModel.frequentUnpinnedContacts.collectAsStateWithLifecycle()
  val recents by viewModel.recents.collectAsStateWithLifecycle()
  val recentsFilter by viewModel.recentsFilter.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val dialedDigits by viewModel.dialedDigits.collectAsStateWithLifecycle()
  val matchedKeypadContact by viewModel.matchedKeypadContact.collectAsStateWithLifecycle()
  val isSyncingCallLog by viewModel.isSyncingCallLog.collectAsStateWithLifecycle()

  var showSettingsSheet by remember { mutableStateOf(false) }
  var pendingCall by remember { mutableStateOf<Pair<String, ContactEntity?>?>(null) }
  var hasCallLogPermission by remember {
    mutableStateOf(SystemPhoneLauncher.hasReadCallLogPermission(context))
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val granted = SystemPhoneLauncher.hasReadCallLogPermission(context)
        hasCallLogPermission = granted
        if (granted) {
          viewModel.syncDeviceCallLog()
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val callLogPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
      hasCallLogPermission = granted
      if (granted) {
        viewModel.syncDeviceCallLog()
      }
    }

  val tonePlayer = remember { DialpadTonePlayer() }
  DisposableEffect(Unit) {
    onDispose { tonePlayer.release() }
  }

  val usingWifiCall = preferences.wifiCallingEnabled && isWifiConnected
  val executeCall: (String, ContactEntity?, Boolean) -> Unit = { number, contact, preferDirect ->
    viewModel.recordOutgoingCall(number, contact, isWifiCall = usingWifiCall)
    when (SystemPhoneLauncher.launchCall(context, number, preferDirect)) {
      CallLaunchResult.PlacedDirectCall -> Unit
      CallLaunchResult.OpenedSystemDialer -> {
        scope.launch {
          snackbarHostState.showSnackbar(context.getString(R.string.msg_dialer_fallback))
        }
      }
      CallLaunchResult.NoDialerAvailable -> {
        scope.launch {
          snackbarHostState.showSnackbar(context.getString(R.string.msg_no_dialer_app))
        }
      }
    }
  }

  val callPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
      val pending = pendingCall
      pendingCall = null
      if (pending != null) {
        executeCall(pending.first, pending.second, granted)
      }
    }

  val initiateCall: (String, ContactEntity?) -> Unit = { number, contact ->
    if (number.isNotBlank()) {
      if (SystemPhoneLauncher.hasCallPhonePermission(context)) {
        executeCall(number, contact, true)
      } else {
        pendingCall = number to contact
        callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
      }
    }
  }

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val isTopLevelTab =
    currentRoute in setOf(ROUTE_FAVORITES, ROUTE_RECENTS, ROUTE_CONTACTS, ROUTE_KEYPAD)

  val navigateToTab: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  LaunchedEffect(incomingDialNumber) {
    if (!incomingDialNumber.isNullOrBlank()) {
      viewModel.setDialedDigits(incomingDialNumber)
      navigateToTab(ROUTE_KEYPAD)
      onIncomingDialConsumed()
    }
  }

  val openEditor: (Long?, String, Boolean) -> Unit = { contactId, prefillPhone, prefillFav ->
    val encodedPhone = Uri.encode(prefillPhone)
    val idParam = contactId ?: -1L
    navController.navigate(
      "contact_editor?contactId=$idParam&prefillPhone=$encodedPhone&prefillFavorite=$prefillFav"
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 840.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (isTopLevelTab && !useNavigationRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            tonalElevation = 0.dp,
          ) {
            dialerTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              val label = stringResource(tab.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isTopLevelTab && useNavigationRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.statusBarsPadding().navigationBarsPadding(),
          ) {
            dialerTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              val label = stringResource(tab.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        val tabInsetsModifier =
          if (useNavigationRail) Modifier.statusBarsPadding().navigationBarsPadding()
          else Modifier.statusBarsPadding()

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_KEYPAD,
          ) {
            composable(ROUTE_KEYPAD) {
              KeypadScreen(
                dialedDigits = dialedDigits,
                matchedContact = matchedKeypadContact,
                hapticsEnabled = preferences.hapticFeedbackEnabled,
                wifiCallingEnabled = preferences.wifiCallingEnabled,
                isWifiConnected = isWifiConnected,
                onDigitPress = { digit ->
                  if (preferences.keypadTonesEnabled) {
                    tonePlayer.playTone(digit)
                  }
                  viewModel.appendDigit(digit)
                },
                onZeroLongPress = { viewModel.replaceLastZeroWithPlus() },
                onBackspace = { viewModel.backspaceDigit() },
                onClearAll = { viewModel.clearDialedDigits() },
                onPasteDigits = { pasted -> viewModel.setDialedDigits(pasted) },
                onPlaceCall = { number, contact -> initiateCall(number, contact) },
                onAddNumberToContact = { number -> openEditor(null, number, false) },
                onOpenContact = { contactId -> navController.navigate("contact_detail/$contactId") },
                onOpenSettings = { showSettingsSheet = true },
                modifier = tabInsetsModifier,
              )
            }

            composable(ROUTE_CONTACTS) {
              ContactsScreen(
                contacts = filteredContacts,
                searchQuery = searchQuery,
                onSearchQueryChange = viewModel::setSearchQuery,
                onContactClick = { contactId -> navController.navigate("contact_detail/$contactId") },
                onCallContact = { contact -> initiateCall(contact.phoneNumber, contact) },
                onAddContactClick = { openEditor(null, "", false) },
                onOpenSettings = { showSettingsSheet = true },
                modifier = tabInsetsModifier,
              )
            }

            composable(ROUTE_FAVORITES) {
              FavoritesScreen(
                favorites = favoriteContacts,
                frequentSuggestions = frequentSuggestions,
                allContacts = allContacts,
                hapticsEnabled = preferences.hapticFeedbackEnabled,
                onCallContact = { contact -> initiateCall(contact.phoneNumber, contact) },
                onOpenContactDetail = { contactId ->
                  navController.navigate("contact_detail/$contactId")
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onMoveFavorite = viewModel::moveFavorite,
                onCreateFavoriteContact = { openEditor(null, "", true) },
                onOpenSettings = { showSettingsSheet = true },
                modifier = tabInsetsModifier,
              )
            }

            composable(ROUTE_RECENTS) {
              RecentsScreen(
                recents = recents,
                contacts = allContacts,
                filter = recentsFilter,
                hasCallLogPermission = hasCallLogPermission,
                isSyncingCallLog = isSyncingCallLog,
                onFilterChange = viewModel::setRecentsFilter,
                onRequestSyncCallLog = {
                  if (SystemPhoneLauncher.hasReadCallLogPermission(context)) {
                    hasCallLogPermission = true
                    viewModel.syncDeviceCallLog()
                  } else {
                    callLogPermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                  }
                },
                onCallNumber = { number, contact -> initiateCall(number, contact) },
                onOpenContactDetail = { contactId ->
                  navController.navigate("contact_detail/$contactId")
                },
                onCreateContactFromNumber = { number -> openEditor(null, number, false) },
                onDeleteRecent = viewModel::deleteRecent,
                onClearAllRecents = viewModel::clearAllRecents,
                onOpenSettings = { showSettingsSheet = true },
                modifier = tabInsetsModifier,
              )
            }

            composable(
              route = ROUTE_CONTACT_DETAIL,
              arguments = listOf(navArgument("contactId") { type = NavType.LongType }),
            ) { entry ->
              val contactId = entry.arguments?.getLong("contactId") ?: -1L
              val contactFlow =
                remember(contactId) { viewModel.observeContact(contactId) }
              val contact by contactFlow.collectAsStateWithLifecycle(initialValue = null)

              ContactDetailScreen(
                contact = contact,
                hapticsEnabled = preferences.hapticFeedbackEnabled,
                onBack = { navController.popBackStack() },
                onEdit = { id -> openEditor(id, "", false) },
                onCall = { item -> initiateCall(item.phoneNumber, item) },
                onMessage = { item ->
                  if (!SystemPhoneLauncher.launchSms(context, item.phoneNumber)) {
                    scope.launch {
                      snackbarHostState.showSnackbar(context.getString(R.string.msg_no_sms_app))
                    }
                  }
                },
                onShare = { item ->
                  SystemPhoneLauncher.shareContact(
                    context = context,
                    name = item.fullName,
                    phone = item.phoneNumber,
                    email = item.email,
                  )
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onDelete = { id ->
                  viewModel.deleteContact(id) {
                    navController.popBackStack()
                  }
                },
                onCopiedToClipboard = {
                  scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_copied))
                  }
                },
              )
            }

            composable(
              route = ROUTE_CONTACT_EDITOR,
              arguments =
                listOf(
                  navArgument("contactId") {
                    type = NavType.LongType
                    defaultValue = -1L
                  },
                  navArgument("prefillPhone") {
                    type = NavType.StringType
                    defaultValue = ""
                  },
                  navArgument("prefillFavorite") {
                    type = NavType.BoolType
                    defaultValue = false
                  },
                ),
            ) { entry ->
              val contactId = entry.arguments?.getLong("contactId")?.takeIf { it > 0L }
              val prefillPhone = entry.arguments?.getString("prefillPhone").orEmpty()
              val prefillFavorite = entry.arguments?.getBoolean("prefillFavorite") ?: false
              val existingContactFlow =
                remember(contactId) {
                  if (contactId != null) viewModel.observeContact(contactId) else null
                }
              val existingContact =
                existingContactFlow?.collectAsStateWithLifecycle(initialValue = null)?.value

              ContactEditorScreen(
                existingContact = existingContact,
                prefillPhone = prefillPhone,
                prefillFavorite = prefillFavorite,
                onImportPhoto = viewModel::importPickedPhoto,
                onDiscardTempPhoto = viewModel::discardUnusedPhoto,
                onSave = {
                  id,
                  firstName,
                  lastName,
                  company,
                  phoneNumber,
                  phoneLabel,
                  email,
                  notes,
                  photoPath,
                  avatarColorIndex,
                  isFavorite ->
                  val savedId =
                    viewModel.saveContact(
                      existingId = id,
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
                  navController.popBackStack()
                  if (id == null && savedId > 0L) {
                    // Navigate smoothly to newly created contact or stay on previous screen
                    viewModel.clearDialedDigits()
                  }
                },
                onCancel = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }
  }

  if (showSettingsSheet) {
    AppearanceSettingsSheet(
      preferences = preferences,
      isWifiConnected = isWifiConnected,
      onSelectTheme = viewModel::setThemeMode,
      onToggleTones = viewModel::setKeypadTones,
      onToggleHaptics = viewModel::setHapticFeedback,
      onToggleWifiCalling = viewModel::setWifiCallingEnabled,
      onOpenWifiCallingSettings = {
        if (!SystemPhoneLauncher.openWifiCallingSettings(context)) {
          scope.launch {
            snackbarHostState.showSnackbar(context.getString(R.string.msg_no_settings_screen))
          }
        }
      },
      onOpenCallingAccounts = {
        if (!SystemPhoneLauncher.openCallingAccounts(context)) {
          scope.launch {
            snackbarHostState.showSnackbar(context.getString(R.string.msg_no_settings_screen))
          }
        }
      },
      onOpenWifiSettings = {
        if (!SystemPhoneLauncher.openWifiSettings(context)) {
          scope.launch {
            snackbarHostState.showSnackbar(context.getString(R.string.msg_no_settings_screen))
          }
        }
      },
      onEraseAllLocalData = {
        viewModel.eraseAllLocalData {
          scope.launch {
            snackbarHostState.showSnackbar(context.getString(R.string.msg_data_erased))
          }
        }
      },
      onDismiss = { showSettingsSheet = false },
    )
  }
}

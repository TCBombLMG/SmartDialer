package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiCalling3
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.CallDirection
import com.example.data.local.entity.CallRecordEntity
import com.example.data.local.entity.ContactEntity
import com.example.ui.RecentsFilter
import com.example.ui.components.ContactAvatar
import com.example.ui.components.EmptyStateView
import com.example.util.PhoneFormatUtils
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentsScreen(
  recents: List<CallRecordEntity>,
  contacts: List<ContactEntity>,
  filter: RecentsFilter,
  hasCallLogPermission: Boolean,
  isSyncingCallLog: Boolean,
  onFilterChange: (RecentsFilter) -> Unit,
  onRequestSyncCallLog: () -> Unit,
  onCallNumber: (String, ContactEntity?) -> Unit,
  onOpenContactDetail: (Long) -> Unit,
  onCreateContactFromNumber: (String) -> Unit,
  onDeleteRecent: (Long) -> Unit,
  onClearAllRecents: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showClearConfirmDialog by remember { mutableStateOf(false) }
  var selectedRecordForSheet by remember { mutableStateOf<Pair<CallRecordEntity, ContactEntity?>?>(null) }

  val contactsById = remember(contacts) { contacts.associateBy { it.id } }
  val contactsByPhone =
    remember(contacts) {
      contacts.filter { it.normalizedPhone.isNotEmpty() }.associateBy { it.normalizedPhone }
    }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
      // Top iOS Segmented Filter Bar + Sync / Clear
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.testTag("recents_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = stringResource(R.string.cd_appearance_settings),
            tint = MaterialTheme.colorScheme.primary,
          )
        }

        // Segmented Control (All | Missed)
        Row(
          modifier =
            Modifier.width(184.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHigh)
              .padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          SegmentedTab(
            label = stringResource(R.string.filter_all),
            selected = filter == RecentsFilter.ALL,
            onClick = { onFilterChange(RecentsFilter.ALL) },
            modifier = Modifier.weight(1f).testTag("recents_filter_all"),
          )
          SegmentedTab(
            label = stringResource(R.string.filter_missed),
            selected = filter == RecentsFilter.MISSED,
            onClick = { onFilterChange(RecentsFilter.MISSED) },
            modifier = Modifier.weight(1f).testTag("recents_filter_missed"),
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (hasCallLogPermission) {
            IconButton(
              onClick = onRequestSyncCallLog,
              enabled = !isSyncingCallLog,
              modifier = Modifier.testTag("recents_sync_button"),
            ) {
              if (isSyncingCallLog) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.primary,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.Sync,
                  contentDescription = stringResource(R.string.cd_sync_call_log),
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          if (recents.isNotEmpty()) {
            TextButton(
              onClick = { showClearConfirmDialog = true },
              modifier = Modifier.testTag("recents_clear_button"),
            ) {
              Text(
                text = stringResource(R.string.action_clear_recents),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          } else if (!hasCallLogPermission) {
            Spacer(modifier = Modifier.width(48.dp))
          }
        }
      }

      Text(
        text = stringResource(R.string.title_recents),
        style = MaterialTheme.typography.displayMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 20.dp),
      )

      Spacer(modifier = Modifier.height(10.dp))

      if (!hasCallLogPermission) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 20.dp)
              .padding(bottom = 10.dp)
              .testTag("recents_sync_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Sync,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.banner_sync_call_log_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.banner_sync_call_log_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = onRequestSyncCallLog,
              shape = RoundedCornerShape(50),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.testTag("recents_sync_permission_button"),
            ) {
              Text(
                text = stringResource(R.string.action_sync),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }

      if (recents.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          EmptyStateView(
            icon = Icons.Rounded.History,
            title = stringResource(R.string.empty_recents_title),
            subtitle = stringResource(R.string.empty_recents_subtitle),
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        ) {
          item {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.fillMaxWidth()) {
                recents.forEachIndexed { index, record ->
                  val matchedContact =
                    record.contactId?.let { contactsById[it] }
                      ?: contactsByPhone[record.normalizedPhone]
                  RecentCallRow(
                    record = record,
                    matchedContact = matchedContact,
                    onClick = { onCallNumber(record.phoneNumber, matchedContact) },
                    onInfoClick = { selectedRecordForSheet = record to matchedContact },
                    onDeleteClick = { onDeleteRecent(record.id) },
                  )
                  if (index < recents.lastIndex) {
                    HorizontalDivider(
                      modifier = Modifier.padding(start = 74.dp),
                      thickness = 0.75.dp,
                      color = MaterialTheme.colorScheme.outlineVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  selectedRecordForSheet?.let { (record, matchedContact) ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val style = callDirectionVisuals(record.callType)
    val formattedDateTime =
      remember(record.timestamp) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
          .format(Date(record.timestamp))
      }

    ModalBottomSheet(
      onDismissRequest = { selectedRecordForSheet = null },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        ContactAvatar(
          photoPath = matchedContact?.photoPath,
          initials = matchedContact?.initials ?: "#",
          avatarColorIndex = matchedContact?.avatarColorIndex ?: 6,
          size = 72.dp,
          contentDescription = matchedContact?.fullName ?: record.displayName,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = matchedContact?.fullName ?: record.displayName,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = PhoneFormatUtils.formatForDisplay(record.phoneNumber),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier =
                    Modifier.size(30.dp)
                      .clip(CircleShape)
                      .background(style.containerColor),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = style.icon,
                    contentDescription = null,
                    tint = style.tintColor,
                    modifier = Modifier.size(16.dp),
                  )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = stringResource(style.detailLabelRes),
                  style = MaterialTheme.typography.titleMedium,
                  color = style.titleColor,
                )
                if (record.isWifiCall) {
                  Spacer(modifier = Modifier.width(8.dp))
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.WifiCalling3,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(12.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = stringResource(R.string.badge_wifi_call),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary,
                      )
                    }
                  }
                }
              }
              Text(
                text = PhoneFormatUtils.formatDurationVerbose(record.durationSeconds),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.label_call_time),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = formattedDateTime,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              selectedRecordForSheet = null
              onCallNumber(record.phoneNumber, matchedContact)
            },
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
              ),
            modifier = Modifier.weight(1f).height(48.dp).testTag("sheet_call_back_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Call,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_call_back))
          }

          Surface(
            onClick = {
              selectedRecordForSheet = null
              if (matchedContact != null) {
                onOpenContactDetail(matchedContact.id)
              } else {
                onCreateContactFromNumber(record.phoneNumber)
              }
            },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.weight(1f).height(48.dp).testTag("sheet_contact_action_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector =
                  if (matchedContact != null) Icons.Rounded.Person
                  else Icons.Rounded.PersonAdd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  stringResource(
                    if (matchedContact != null) R.string.action_view_contact
                    else R.string.action_create_contact
                  ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }

  if (showClearConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showClearConfirmDialog = false },
      title = { Text(stringResource(R.string.dialog_clear_recents_title)) },
      text = { Text(stringResource(R.string.dialog_clear_recents_message)) },
      confirmButton = {
        TextButton(
          onClick = {
            onClearAllRecents()
            showClearConfirmDialog = false
          }
        ) {
          Text(
            text = stringResource(R.string.action_clear_recents),
            color = MaterialTheme.colorScheme.error,
          )
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirmDialog = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

private data class CallDirectionStyle(
  val icon: ImageVector,
  val labelRes: Int,
  val detailLabelRes: Int,
  val tintColor: Color,
  val containerColor: Color,
  val titleColor: Color,
)

@Composable
private fun callDirectionVisuals(callType: String): CallDirectionStyle {
  return when (callType) {
    CallDirection.INCOMING.name ->
      CallDirectionStyle(
        icon = Icons.AutoMirrored.Rounded.CallReceived,
        labelRes = R.string.call_type_incoming,
        detailLabelRes = R.string.call_detail_incoming,
        tintColor = MaterialTheme.colorScheme.primary,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        titleColor = MaterialTheme.colorScheme.onSurface,
      )
    CallDirection.MISSED.name ->
      CallDirectionStyle(
        icon = Icons.AutoMirrored.Rounded.CallMissed,
        labelRes = R.string.call_type_missed,
        detailLabelRes = R.string.call_detail_missed,
        tintColor = MaterialTheme.colorScheme.error,
        containerColor = MaterialTheme.colorScheme.errorContainer,
        titleColor = MaterialTheme.colorScheme.error,
      )
    else ->
      CallDirectionStyle(
        icon = Icons.AutoMirrored.Rounded.CallMade,
        labelRes = R.string.call_type_outgoing,
        detailLabelRes = R.string.call_detail_outgoing,
        tintColor = MaterialTheme.colorScheme.secondary,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        titleColor = MaterialTheme.colorScheme.onSurface,
      )
  }
}

@Composable
private fun SegmentedTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .height(32.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      color =
        if (selected) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun RecentCallRow(
  record: CallRecordEntity,
  matchedContact: ContactEntity?,
  onClick: () -> Unit,
  onInfoClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  val style = callDirectionVisuals(record.callType)
  val formattedDuration =
    remember(record.durationSeconds) {
      PhoneFormatUtils.formatDurationShort(record.durationSeconds)
    }

  val relativeTime =
    remember(record.timestamp) {
      DateUtils.getRelativeTimeSpanString(
        record.timestamp,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
      ).toString()
    }

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp)
        .testTag("recent_row_${record.id}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Contact avatar with distinct Incoming / Outgoing / Missed badge
    Box(modifier = Modifier.size(46.dp)) {
      ContactAvatar(
        photoPath = matchedContact?.photoPath,
        initials = matchedContact?.initials ?: "#",
        avatarColorIndex = matchedContact?.avatarColorIndex ?: 6,
        size = 44.dp,
        contentDescription = matchedContact?.fullName ?: record.displayName,
      )
      Box(
        modifier =
          Modifier.size(19.dp)
            .align(Alignment.BottomEnd)
            .clip(CircleShape)
            .background(style.containerColor)
            .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLow, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = style.icon,
          contentDescription = stringResource(style.labelRes),
          tint = style.tintColor,
          modifier = Modifier.size(11.dp),
        )
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = matchedContact?.fullName ?: record.displayName,
        style = MaterialTheme.typography.titleMedium,
        color = style.titleColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = style.icon,
          contentDescription = null,
          tint = style.tintColor,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        val secondaryDetail =
          matchedContact?.phoneLabel ?: PhoneFormatUtils.formatForDisplay(record.phoneNumber)
        val wifiSuffix = if (record.isWifiCall) " • ${stringResource(R.string.badge_wifi_call)}" else ""
        if (record.isWifiCall) {
          Icon(
            imageVector = Icons.Rounded.WifiCalling3,
            contentDescription = stringResource(R.string.badge_wifi_call),
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(13.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
          text = "${stringResource(style.labelRes)} • $secondaryDetail$wifiSuffix",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(start = 6.dp, end = 2.dp),
    ) {
      Text(
        text = relativeTime,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.testTag("recent_duration_${record.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Timer,
          contentDescription = stringResource(R.string.label_call_duration),
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
          text = formattedDuration,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
    }

    IconButton(
      onClick = onInfoClick,
      modifier = Modifier.size(44.dp).testTag("recent_info_${record.id}"),
    ) {
      Icon(
        imageVector = Icons.Outlined.Info,
        contentDescription = stringResource(R.string.cd_contact_info),
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(21.dp),
      )
    }

    IconButton(
      onClick = onDeleteClick,
      modifier = Modifier.size(44.dp).testTag("recent_delete_${record.id}"),
    ) {
      Icon(
        imageVector = Icons.Rounded.DeleteOutline,
        contentDescription = stringResource(R.string.cd_delete_recent),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

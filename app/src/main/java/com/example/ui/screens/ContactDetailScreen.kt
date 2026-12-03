package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.ContactEntity
import com.example.ui.components.ContactAvatar
import com.example.ui.theme.ContactAvatarPalettes
import com.example.util.DialerHaptics
import com.example.util.PhoneFormatUtils

@Composable
fun ContactDetailScreen(
  contact: ContactEntity?,
  hapticsEnabled: Boolean,
  onBack: () -> Unit,
  onEdit: (Long) -> Unit,
  onCall: (ContactEntity) -> Unit,
  onMessage: (ContactEntity) -> Unit,
  onShare: (ContactEntity) -> Unit,
  onToggleFavorite: (Long, Boolean) -> Unit,
  onDelete: (Long) -> Unit,
  onCopiedToClipboard: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showDeleteConfirm by remember { mutableStateOf(false) }
  val clipboardManager = LocalClipboardManager.current
  val view = LocalView.current

  if (contact == null) {
    Box(
      modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = stringResource(R.string.empty_contacts_title),
          style = MaterialTheme.typography.titleLarge,
        )
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
      }
    }
    return
  }

  val palette = ContactAvatarPalettes[contact.avatarColorIndex.mod(ContactAvatarPalettes.size)]
  val formattedPhone =
    remember(contact.phoneNumber) { PhoneFormatUtils.formatForDisplay(contact.phoneNumber) }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Contact Poster Hero Header
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  palette.first.copy(alpha = 0.24f),
                  palette.second.copy(alpha = 0.08f),
                  MaterialTheme.colorScheme.background,
                )
            )
          )
          .statusBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Top Navigation Row
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          TextButton(
            onClick = onBack,
            modifier = Modifier.testTag("detail_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
              contentDescription = stringResource(R.string.action_back),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.title_contacts),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Surface(
            onClick = { onEdit(contact.id) },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            modifier = Modifier.padding(end = 8.dp).testTag("detail_edit_button"),
          ) {
            Text(
              text = stringResource(R.string.action_edit),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        ContactAvatar(
          photoPath = contact.photoPath,
          initials = contact.initials,
          avatarColorIndex = contact.avatarColorIndex,
          size = 118.dp,
          contentDescription = contact.fullName,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = contact.fullName,
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 24.dp),
        )

        if (contact.company.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = contact.company,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 4 iOS Quick-Action Tiles
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickActionTile(
            icon = Icons.AutoMirrored.Rounded.Message,
            label = stringResource(R.string.action_message),
            enabled = contact.phoneNumber.isNotBlank(),
            onClick = { onMessage(contact) },
            modifier = Modifier.weight(1f).testTag("detail_message_button"),
          )
          QuickActionTile(
            icon = Icons.Rounded.Call,
            label = stringResource(R.string.action_call),
            enabled = contact.phoneNumber.isNotBlank(),
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = { onCall(contact) },
            modifier = Modifier.weight(1f).testTag("detail_call_button"),
          )
          QuickActionTile(
            icon = Icons.Rounded.Share,
            label = stringResource(R.string.action_share),
            enabled = true,
            onClick = { onShare(contact) },
            modifier = Modifier.weight(1f).testTag("detail_share_button"),
          )
          QuickActionTile(
            icon =
              if (contact.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
            label =
              stringResource(
                if (contact.isFavorite) R.string.action_favorited else R.string.action_favorite
              ),
            enabled = true,
            accentColor =
              if (contact.isFavorite) MaterialTheme.colorScheme.tertiary
              else MaterialTheme.colorScheme.primary,
            onClick = {
              if (!contact.isFavorite) {
                DialerHaptics.performPinConfirm(view, hapticsEnabled)
              } else {
                DialerHaptics.performLightTick(view, hapticsEnabled)
              }
              onToggleFavorite(contact.id, !contact.isFavorite)
            },
            modifier = Modifier.weight(1f).testTag("detail_favorite_button"),
          )
        }
      }
    }

    // Grouped Details Cards
    Column(
      modifier =
        Modifier.widthIn(max = 640.dp)
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (contact.phoneNumber.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clickable { onCall(contact) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = contact.phoneLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = formattedPhone,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(contact.phoneNumber))
                onCopiedToClipboard()
              },
              modifier = Modifier.testTag("detail_copy_phone_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.action_copy),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      if (contact.email.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clickable {
                  clipboardManager.setText(AnnotatedString(contact.email))
                  onCopiedToClipboard()
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.label_email),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = contact.email,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = stringResource(R.string.action_copy),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      if (contact.notes.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
              text = stringResource(R.string.label_notes),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = contact.notes,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      // Delete Contact Button Card
      Surface(
        onClick = { showDeleteConfirm = true },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("detail_delete_button"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_delete_contact),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text(stringResource(R.string.dialog_delete_contact_title)) },
      text = { Text(stringResource(R.string.dialog_delete_contact_message)) },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteConfirm = false
            onDelete(contact.id)
          }
        ) {
          Text(
            text = stringResource(R.string.action_delete),
            color = MaterialTheme.colorScheme.error,
          )
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

@Composable
private fun QuickActionTile(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  accentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
) {
  val effectiveTint =
    if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = modifier.height(68.dp).clip(RoundedCornerShape(14.dp)),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = effectiveTint,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.height(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color = effectiveTint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

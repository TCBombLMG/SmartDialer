package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.ContactEntity
import com.example.ui.FrequentContactSuggestion
import com.example.ui.components.ContactAvatar
import com.example.ui.components.EmptyStateView
import com.example.util.DialerHaptics
import com.example.util.PhoneFormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
  favorites: List<ContactEntity>,
  frequentSuggestions: List<FrequentContactSuggestion>,
  allContacts: List<ContactEntity>,
  hapticsEnabled: Boolean,
  onCallContact: (ContactEntity) -> Unit,
  onOpenContactDetail: (Long) -> Unit,
  onToggleFavorite: (Long, Boolean) -> Unit,
  onMoveFavorite: (Long, Int) -> Unit,
  onCreateFavoriteContact: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  var showPickFavoriteSheet by remember { mutableStateOf(false) }
  var isEditing by remember { mutableStateOf(false) }

  LaunchedEffect(favorites.isEmpty()) {
    if (favorites.isEmpty()) {
      isEditing = false
    }
  }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
      // Top Action Bar
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        if (favorites.isNotEmpty()) {
          TextButton(
            onClick = { isEditing = !isEditing },
            modifier = Modifier.testTag("favorites_edit_button"),
          ) {
            Text(
              text = stringResource(if (isEditing) R.string.action_done else R.string.action_edit),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (isEditing) FontWeight.Bold else FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        } else {
          Spacer(modifier = Modifier.width(64.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("favorites_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = stringResource(R.string.cd_appearance_settings),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(
            onClick = {
              val nonFavorites = allContacts.filter { !it.isFavorite }
              if (nonFavorites.isNotEmpty()) {
                showPickFavoriteSheet = true
              } else {
                onCreateFavoriteContact()
              }
            },
            modifier = Modifier.testTag("favorites_add_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = stringResource(R.string.action_add_favorite),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp),
            )
          }
        }
      }

      // Title + Speed Dial Pill
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.title_favorites),
          style = MaterialTheme.typography.displayMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        ) {
          Text(
            text = stringResource(R.string.badge_speed_dial),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      if (favorites.isEmpty() && frequentSuggestions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          EmptyStateView(
            icon = Icons.Rounded.Star,
            title = stringResource(R.string.empty_favorites_title),
            subtitle = stringResource(R.string.empty_favorites_subtitle),
            actionLabel = stringResource(R.string.action_add_favorite),
            onAction = {
              val nonFavorites = allContacts.filter { !it.isFavorite }
              if (nonFavorites.isNotEmpty()) {
                showPickFavoriteSheet = true
              } else {
                onCreateFavoriteContact()
              }
            },
          )
        }
      } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val columns = if (maxWidth >= 560.dp) 3 else 2
          val chunkedFavorites = remember(favorites, columns) { favorites.chunked(columns) }

          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (favorites.isNotEmpty()) {
              item(key = "pinned_header") {
                Text(
                  text = stringResource(R.string.section_pinned_speed_dial),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(start = 2.dp, bottom = 2.dp),
                )
              }

              itemsIndexed(
                items = chunkedFavorites,
                key = { rowIdx, rowItems -> "row_${rowIdx}_${rowItems.first().id}" },
              ) { rowIdx, rowItems ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  rowItems.forEachIndexed { colIdx, contact ->
                    val absoluteIndex = rowIdx * columns + colIdx
                    SpeedDialCard(
                      contact = contact,
                      slotNumber = absoluteIndex + 1,
                      isEditing = isEditing,
                      canMoveEarlier = absoluteIndex > 0,
                      canMoveLater = absoluteIndex < favorites.lastIndex,
                      onCallClick = {
                        DialerHaptics.performPinConfirm(view, hapticsEnabled)
                        if (contact.phoneNumber.isNotBlank()) {
                          onCallContact(contact)
                        } else {
                          onOpenContactDetail(contact.id)
                        }
                      },
                      onInfoClick = { onOpenContactDetail(contact.id) },
                      onUnpinClick = {
                        DialerHaptics.performLightTick(view, hapticsEnabled)
                        onToggleFavorite(contact.id, false)
                      },
                      onMoveEarlier = {
                        DialerHaptics.performLightTick(view, hapticsEnabled)
                        onMoveFavorite(contact.id, -1)
                      },
                      onMoveLater = {
                        DialerHaptics.performLightTick(view, hapticsEnabled)
                        onMoveFavorite(contact.id, 1)
                      },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            } else {
              item(key = "empty_pinned_banner") {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Star,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(30.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                      text = stringResource(R.string.empty_favorites_title),
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = stringResource(R.string.empty_favorites_subtitle),
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      textAlign = TextAlign.Center,
                    )
                  }
                }
              }
            }

            if (frequentSuggestions.isNotEmpty()) {
              item(key = "frequent_header") {
                Text(
                  text = stringResource(R.string.section_frequently_called),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(start = 2.dp, top = 8.dp),
                )
              }

              item(key = "frequent_card") {
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.fillMaxWidth()) {
                    frequentSuggestions.forEachIndexed { index, suggestion ->
                      FrequentSuggestionRow(
                        suggestion = suggestion,
                        onCallClick = {
                          DialerHaptics.performPinConfirm(view, hapticsEnabled)
                          onCallContact(suggestion.contact)
                        },
                        onPinClick = {
                          DialerHaptics.performPinConfirm(view, hapticsEnabled)
                          onToggleFavorite(suggestion.contact.id, true)
                        },
                      )
                      if (index < frequentSuggestions.lastIndex) {
                        HorizontalDivider(
                          modifier = Modifier.padding(start = 70.dp),
                          thickness = 0.75.dp,
                          color = MaterialTheme.colorScheme.outlineVariant,
                        )
                      }
                    }
                  }
                }
              }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
          }
        }
      }
    }
  }

  if (showPickFavoriteSheet) {
    val nonFavorites = allContacts.filter { !it.isFavorite }
    var sheetQuery by remember { mutableStateOf("") }
    val filteredNonFavorites =
      remember(nonFavorites, sheetQuery) {
        val q = sheetQuery.trim().lowercase()
        if (q.isEmpty()) nonFavorites
        else {
          nonFavorites.filter {
            it.fullName.lowercase().contains(q) || it.phoneNumber.contains(q)
          }
        }
      }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showPickFavoriteSheet = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.action_add_favorite),
            style = MaterialTheme.typography.titleLarge,
          )
          TextButton(
            onClick = {
              showPickFavoriteSheet = false
              onCreateFavoriteContact()
            }
          ) {
            Text(stringResource(R.string.title_new_contact))
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Search filter inside Pin Contact sheet
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.fillMaxWidth().height(42.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
              if (sheetQuery.isEmpty()) {
                Text(
                  text = stringResource(R.string.search_pin_contact_hint),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              BasicTextField(
                value = sheetQuery,
                onValueChange = { sheetQuery = it },
                singleLine = true,
                textStyle =
                  MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                  ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().testTag("pin_contact_search_input"),
              )
            }
            if (sheetQuery.isNotEmpty()) {
              IconButton(
                onClick = { sheetQuery = "" },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.cd_clear_search),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
          itemsIndexed(filteredNonFavorites, key = { _, item -> item.id }) { index, contact ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    DialerHaptics.performPinConfirm(view, hapticsEnabled)
                    onToggleFavorite(contact.id, true)
                    showPickFavoriteSheet = false
                  }
                  .padding(vertical = 10.dp)
                  .testTag("pin_sheet_row_${contact.id}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ContactAvatar(
                photoPath = contact.photoPath,
                initials = contact.initials,
                avatarColorIndex = contact.avatarColorIndex,
                size = 42.dp,
                contentDescription = contact.fullName,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = contact.fullName,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (contact.phoneNumber.isNotBlank()) {
                  Text(
                    text = PhoneFormatUtils.formatForDisplay(contact.phoneNumber),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = stringResource(R.string.action_pin),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            if (index < filteredNonFavorites.lastIndex) {
              HorizontalDivider(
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

@Composable
private fun SpeedDialCard(
  contact: ContactEntity,
  slotNumber: Int,
  isEditing: Boolean,
  canMoveEarlier: Boolean,
  canMoveLater: Boolean,
  onCallClick: () -> Unit,
  onInfoClick: () -> Unit,
  onUnpinClick: () -> Unit,
  onMoveEarlier: () -> Unit,
  onMoveLater: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border =
      BorderStroke(
        width = 0.85.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
      ),
    modifier =
      modifier
        .clip(RoundedCornerShape(20.dp))
        .clickable(enabled = !isEditing, onClick = onCallClick)
        .testTag("speed_dial_card_${contact.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top row: slot badge + Info or Unpin button
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
        ) {
          Text(
            text = "#$slotNumber",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }

        if (isEditing) {
          IconButton(
            onClick = onUnpinClick,
            modifier = Modifier.size(36.dp).testTag("unpin_favorite_${contact.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.RemoveCircle,
              contentDescription = stringResource(R.string.cd_unpin_favorite),
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(21.dp),
            )
          }
        } else {
          IconButton(
            onClick = onInfoClick,
            modifier = Modifier.size(36.dp).testTag("favorite_info_${contact.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Info,
              contentDescription = stringResource(R.string.cd_contact_info),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      // Large Avatar with green One-Tap Call badge
      Box(modifier = Modifier.size(66.dp)) {
        ContactAvatar(
          photoPath = contact.photoPath,
          initials = contact.initials,
          avatarColorIndex = contact.avatarColorIndex,
          size = 64.dp,
          contentDescription = contact.fullName,
        )
        Box(
          modifier =
            Modifier.size(22.dp)
              .align(Alignment.BottomEnd)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.secondary)
              .border(2.dp, MaterialTheme.colorScheme.surfaceContainerLow, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Call,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(12.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = contact.fullName,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text =
          if (contact.phoneNumber.isNotBlank()) {
            "${contact.phoneLabel} • ${PhoneFormatUtils.formatForDisplay(contact.phoneNumber)}"
          } else {
            contact.phoneLabel
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )

      AnimatedVisibility(
        visible = isEditing,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        Row(
          modifier = Modifier.padding(top = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onMoveEarlier,
            enabled = canMoveEarlier,
            modifier = Modifier.size(36.dp).testTag("move_earlier_${contact.id}"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
              contentDescription = stringResource(R.string.cd_move_earlier),
              tint =
                if (canMoveEarlier) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
            )
          }
          IconButton(
            onClick = onMoveLater,
            enabled = canMoveLater,
            modifier = Modifier.size(36.dp).testTag("move_later_${contact.id}"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = stringResource(R.string.cd_move_later),
              tint =
                if (canMoveLater) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FrequentSuggestionRow(
  suggestion: FrequentContactSuggestion,
  onCallClick: () -> Unit,
  onPinClick: () -> Unit,
) {
  val contact = suggestion.contact
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onCallClick)
        .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
        .testTag("frequent_row_${contact.id}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ContactAvatar(
      photoPath = contact.photoPath,
      initials = contact.initials,
      avatarColorIndex = contact.avatarColorIndex,
      size = 42.dp,
      contentDescription = contact.fullName,
    )
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = contact.fullName,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      val countLabel =
        if (suggestion.callCount == 1) {
          stringResource(R.string.calls_count_singular, suggestion.callCount)
        } else {
          stringResource(R.string.calls_count_plural, suggestion.callCount)
        }
      Text(
        text = "$countLabel • ${PhoneFormatUtils.formatForDisplay(contact.phoneNumber)}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Surface(
      onClick = onPinClick,
      shape = RoundedCornerShape(50),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
      modifier = Modifier.testTag("pin_frequent_${contact.id}"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.PushPin,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = stringResource(R.string.action_pin),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

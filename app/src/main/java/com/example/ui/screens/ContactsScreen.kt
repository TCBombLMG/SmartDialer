package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.ContactEntity
import com.example.ui.components.ContactAvatar
import com.example.ui.components.EmptyStateView
import com.example.util.PhoneFormatUtils

@Composable
fun ContactsScreen(
  contacts: List<ContactEntity>,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  onContactClick: (Long) -> Unit,
  onCallContact: (ContactEntity) -> Unit,
  onAddContactClick: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val groupedContacts =
    remember(contacts) {
      contacts.groupBy { it.sortSectionLetter }.toSortedMap(
        compareBy<String> { if (it == "#") "ZZZ" else it }
      )
    }

  var isSearchFocused by remember { mutableStateOf(false) }
  val isSearchExpanded = isSearchFocused || searchQuery.isNotEmpty()
  val focusRequester = remember { FocusRequester() }
  val focusManager = LocalFocusManager.current

  val collapseSearch = {
    onSearchQueryChange("")
    isSearchFocused = false
    focusManager.clearFocus()
  }

  BackHandler(enabled = isSearchExpanded) {
    collapseSearch()
  }

  val searchBarHeight by
    animateDpAsState(
      targetValue = if (isSearchExpanded) 48.dp else 42.dp,
      animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
      label = "search_bar_height",
    )
  val searchHorizontalPadding by
    animateDpAsState(
      targetValue = if (isSearchExpanded) 16.dp else 22.dp,
      animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
      label = "search_bar_h_padding",
    )
  val searchCornerRadius by
    animateDpAsState(
      targetValue = if (isSearchExpanded) 15.dp else 12.dp,
      animationSpec = tween(durationMillis = 220),
      label = "search_bar_corner",
    )
  val searchContainerColor by
    animateColorAsState(
      targetValue =
        if (isSearchExpanded) MaterialTheme.colorScheme.surfaceContainerHighest
        else MaterialTheme.colorScheme.surfaceContainerHigh,
      animationSpec = tween(durationMillis = 220),
      label = "search_bar_bg",
    )
  val searchBorderColor by
    animateColorAsState(
      targetValue =
        if (isSearchExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        else Color.Transparent,
      animationSpec = tween(durationMillis = 220),
      label = "search_bar_border",
    )

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
      // Top Header collapses smoothly when search expands
      androidx.compose.animation.AnimatedVisibility(
        visible = !isSearchExpanded,
        enter =
          expandVertically(
            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
          ) + fadeIn(animationSpec = tween(200)),
        exit =
          shrinkVertically(
            animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
          ) + fadeOut(animationSpec = tween(160)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.title_contacts),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.testTag("contacts_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.cd_appearance_settings),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = onAddContactClick,
              modifier = Modifier.testTag("add_contact_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_contact),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
              )
            }
          }
        }
      }

      // iOS-style smoothly expanding Search Bar + sliding Cancel button
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = searchHorizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
          shape = RoundedCornerShape(searchCornerRadius),
          color = searchContainerColor,
          modifier =
            Modifier.weight(1f)
              .height(searchBarHeight)
              .border(
                width = 1.25.dp,
                color = searchBorderColor,
                shape = RoundedCornerShape(searchCornerRadius),
              )
              .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                  isSearchFocused = true
                  focusRequester.requestFocus()
                },
              )
              .testTag("contacts_search_bar"),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint =
                if (isSearchExpanded) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
              if (searchQuery.isEmpty()) {
                Text(
                  text = stringResource(R.string.search_contacts_hint),
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              BasicTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                textStyle =
                  MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                  ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier =
                  Modifier.fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { state ->
                      if (state.isFocused) {
                        isSearchFocused = true
                      }
                    }
                    .testTag("contacts_search_input"),
              )
            }
            androidx.compose.animation.AnimatedVisibility(
              visible = searchQuery.isNotEmpty(),
              enter = fadeIn(tween(150)),
              exit = fadeOut(tween(120)),
            ) {
              IconButton(
                onClick = { onSearchQueryChange("") },
                modifier = Modifier.size(36.dp).testTag("clear_search_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.cd_clear_search),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        androidx.compose.animation.AnimatedVisibility(
          visible = isSearchExpanded,
          enter =
            expandHorizontally(
              animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(tween(180)),
          exit =
            shrinkHorizontally(
              animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
            ) + fadeOut(tween(140)),
        ) {
          TextButton(
            onClick = collapseSearch,
            modifier = Modifier.padding(start = 6.dp).testTag("cancel_search_button"),
          ) {
            Text(
              text = stringResource(R.string.action_cancel),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      if (contacts.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          if (searchQuery.isNotBlank()) {
            EmptyStateView(
              icon = Icons.Rounded.SearchOff,
              title = stringResource(R.string.empty_search_title),
              subtitle = stringResource(R.string.empty_search_subtitle),
            )
          } else {
            EmptyStateView(
              icon = Icons.Rounded.Contacts,
              title = stringResource(R.string.empty_contacts_title),
              subtitle = stringResource(R.string.empty_contacts_subtitle),
              actionLabel = stringResource(R.string.title_new_contact),
              onAction = onAddContactClick,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 24.dp),
        ) {
          groupedContacts.forEach { (sectionLetter, sectionContacts) ->
            item(key = "header_$sectionLetter") {
              Text(
                text = sectionLetter,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp),
              )
            }
            item(key = "group_$sectionLetter") {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                  sectionContacts.forEachIndexed { index, contact ->
                    ContactListRow(
                      contact = contact,
                      onClick = { onContactClick(contact.id) },
                      onCallClick = { onCallContact(contact) },
                    )
                    if (index < sectionContacts.lastIndex) {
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
  }
}

@Composable
private fun ContactListRow(
  contact: ContactEntity,
  onClick: () -> Unit,
  onCallClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
        .testTag("contact_row_${contact.id}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ContactAvatar(
      photoPath = contact.photoPath,
      initials = contact.initials,
      avatarColorIndex = contact.avatarColorIndex,
      size = 46.dp,
      contentDescription = contact.fullName,
    )
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = contact.fullName,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        if (contact.isFavorite) {
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(15.dp),
          )
        }
      }
      val subtitle =
        contact.company.ifBlank {
          PhoneFormatUtils.formatForDisplay(contact.phoneNumber)
        }
      if (subtitle.isNotBlank()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    if (contact.phoneNumber.isNotBlank()) {
      IconButton(
        onClick = onCallClick,
        modifier = Modifier.size(48.dp).testTag("contact_call_${contact.id}"),
      ) {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.secondaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Call,
            contentDescription = stringResource(R.string.cd_call_button),
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

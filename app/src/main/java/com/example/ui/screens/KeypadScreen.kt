package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiCalling3
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.entity.ContactEntity
import com.example.ui.components.ContactAvatar
import com.example.util.DialerHaptics
import com.example.util.PhoneFormatUtils

private data class KeypadKey(
  val digit: Char,
  val letters: String,
)

private val keypadRows = listOf(
  listOf(KeypadKey('1', ""), KeypadKey('2', "ABC"), KeypadKey('3', "DEF")),
  listOf(KeypadKey('4', "GHI"), KeypadKey('5', "JKL"), KeypadKey('6', "MNO")),
  listOf(KeypadKey('7', "PQRS"), KeypadKey('8', "TUV"), KeypadKey('9', "WXYZ")),
  listOf(KeypadKey('*', ""), KeypadKey('0', "+"), KeypadKey('#', "")),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadScreen(
  dialedDigits: String,
  matchedContact: ContactEntity?,
  hapticsEnabled: Boolean,
  wifiCallingEnabled: Boolean,
  isWifiConnected: Boolean,
  onDigitPress: (Char) -> Unit,
  onZeroLongPress: () -> Unit,
  onBackspace: () -> Unit,
  onClearAll: () -> Unit,
  onPasteDigits: (String) -> Unit,
  onPlaceCall: (String, ContactEntity?) -> Unit,
  onAddNumberToContact: (String) -> Unit,
  onOpenContact: (Long) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val clipboardManager = LocalClipboardManager.current
  val formattedNumber = remember(dialedDigits) { PhoneFormatUtils.formatForDisplay(dialedDigits) }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(horizontal = 20.dp),
    contentAlignment = Alignment.TopCenter,
  ) {
    val availableHeight = maxHeight
    val availableWidth = maxWidth.coerceAtMost(420.dp)

    // Dynamically size circular iOS keys so everything fits comfortably without scrolling
    val verticalBudgetForGrid = (availableHeight - 170.dp).coerceAtLeast(240.dp)
    val maxKeyFromHeight = (verticalBudgetForGrid - 48.dp) / 5f
    val maxKeyFromWidth = (availableWidth - 56.dp) / 3f
    val keySize = minOf(maxKeyFromHeight, maxKeyFromWidth, 82.dp).coerceAtLeast(56.dp)
    val rowSpacing = if (availableHeight < 620.dp) 10.dp else 14.dp
    val colSpacing = if (availableWidth < 330.dp) 14.dp else 22.dp

    Column(
      modifier = Modifier.widthIn(max = 420.dp).fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top utility row: Wi-Fi Call + On-Device status pill & Settings
      val wifiCallActive = wifiCallingEnabled && isWifiConnected
      val pillContainer =
        if (wifiCallActive) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f)
      val pillContent =
        if (wifiCallActive) MaterialTheme.colorScheme.secondary
        else MaterialTheme.colorScheme.onSurfaceVariant
      val wifiStatusLabel =
        when {
          wifiCallActive -> stringResource(R.string.status_wifi_call_ready)
          wifiCallingEnabled -> stringResource(R.string.status_wifi_disconnected)
          else -> stringResource(R.string.status_cellular_mode)
        }

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          onClick = onOpenSettings,
          shape = RoundedCornerShape(50),
          color = pillContainer,
          modifier = Modifier.testTag("keypad_wifi_privacy_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector =
                when {
                  wifiCallActive -> Icons.Rounded.WifiCalling3
                  wifiCallingEnabled -> Icons.Rounded.WifiOff
                  else -> Icons.Rounded.Call
                },
              contentDescription = null,
              tint = pillContent,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = wifiStatusLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = pillContent,
              maxLines = 1,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier =
                Modifier.size(3.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.privacy_badge_local),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
            )
          }
        }

        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.testTag("keypad_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = stringResource(R.string.cd_appearance_settings),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      // Top number display & Add Number / Contact Match area
      Box(
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          val displayFontSize =
            when {
              formattedNumber.length <= 10 -> 38.sp
              formattedNumber.length <= 14 -> 32.sp
              formattedNumber.length <= 18 -> 26.sp
              else -> 22.sp
            }

          Text(
            text = formattedNumber.ifEmpty { " " },
            fontSize = displayFontSize,
            lineHeight = displayFontSize * 1.15f,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
              Modifier.testTag("keypad_number_display")
                .combinedClickable(
                  onClick = {},
                  onLongClick = {
                    val clip = clipboardManager.getText()?.text.orEmpty()
                    val filtered = clip.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
                    if (filtered.isNotEmpty()) {
                      onPasteDigits(filtered)
                    }
                  },
                ),
          )

          Spacer(modifier = Modifier.height(8.dp))

          if (dialedDigits.isEmpty()) {
            val clipText = clipboardManager.getText()?.text.orEmpty()
            val clipDigits = clipText.filter { it.isDigit() || it == '+' }
            if (clipDigits.length >= 3) {
              Surface(
                onClick = { onPasteDigits(clipDigits) },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                modifier = Modifier.testTag("keypad_paste_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = stringResource(R.string.action_paste_number),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            } else {
              Spacer(modifier = Modifier.height(34.dp))
            }
          } else if (matchedContact != null) {
            Surface(
              onClick = { onOpenContact(matchedContact.id) },
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              modifier = Modifier.testTag("keypad_matched_contact_chip"),
            ) {
              Row(
                modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                ContactAvatar(
                  photoPath = matchedContact.photoPath,
                  initials = matchedContact.initials,
                  avatarColorIndex = matchedContact.avatarColorIndex,
                  size = 24.dp,
                  contentDescription = matchedContact.fullName,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = matchedContact.fullName,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          } else {
            Surface(
              onClick = { onAddNumberToContact(dialedDigits) },
              shape = RoundedCornerShape(50),
              color = Color.Transparent,
              modifier = Modifier.testTag("keypad_add_number_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.PersonAdd,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = stringResource(R.string.action_add_number),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }

      // 3x4 Circular Keypad Grid
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(rowSpacing),
      ) {
        keypadRows.forEach { rowKeys ->
          Row(
            horizontalArrangement = Arrangement.spacedBy(colSpacing),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            rowKeys.forEach { key ->
              IosDialKeyButton(
                digit = key.digit,
                letters = key.letters,
                size = keySize,
                onClick = {
                  DialerHaptics.performKeyTap(view, hapticsEnabled)
                  onDigitPress(key.digit)
                },
                onLongClick =
                  if (key.digit == '0') {
                    {
                      DialerHaptics.performLongPress(view, hapticsEnabled)
                      onZeroLongPress()
                    }
                  } else null,
              )
            }
          }
        }

        // Bottom Call + Backspace row
        Row(
          horizontalArrangement = Arrangement.spacedBy(colSpacing),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Spacer(modifier = Modifier.size(keySize))

          // iOS Emerald Green Call Button
          val callInteraction = remember { MutableInteractionSource() }
          val callPressed by callInteraction.collectIsPressedAsState()
          val callScale by
            animateFloatAsState(
              targetValue = if (callPressed) 0.92f else 1f,
              animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
              label = "call_scale",
            )

          Box(
            modifier =
              Modifier.size(keySize)
                .scale(callScale)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary)
                .combinedClickable(
                  interactionSource = callInteraction,
                  indication = ripple(color = Color.White),
                  role = Role.Button,
                  onClick = {
                    DialerHaptics.performPinConfirm(view, hapticsEnabled)
                    if (dialedDigits.isNotBlank()) {
                      onPlaceCall(dialedDigits, matchedContact)
                    }
                  },
                )
                .testTag("keypad_call_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector =
                if (wifiCallingEnabled && isWifiConnected) Icons.Rounded.WifiCalling3
                else Icons.Rounded.Call,
              contentDescription =
                stringResource(
                  if (wifiCallingEnabled && isWifiConnected) R.string.status_wifi_call_ready
                  else R.string.cd_call_button
                ),
              tint = Color.White,
              modifier = Modifier.size(keySize * 0.42f),
            )
          }

          // Backspace button
          Box(modifier = Modifier.size(keySize), contentAlignment = Alignment.Center) {
            androidx.compose.animation.AnimatedVisibility(
              visible = dialedDigits.isNotEmpty(),
              enter = fadeIn() + scaleIn(initialScale = 0.8f),
              exit = fadeOut() + scaleOut(targetScale = 0.8f),
            ) {
              Box(
                modifier =
                  Modifier.size(56.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                      role = Role.Button,
                      onClick = {
                        DialerHaptics.performKeyTap(view, hapticsEnabled)
                        onBackspace()
                      },
                      onLongClick = {
                        DialerHaptics.performLongPress(view, hapticsEnabled)
                        onClearAll()
                      },
                    )
                    .testTag("keypad_backspace_button"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Backspace,
                  contentDescription = stringResource(R.string.action_backspace),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(26.dp),
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(if (availableHeight < 640.dp) 14.dp else 24.dp))
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosDialKeyButton(
  digit: Char,
  letters: String,
  size: Dp,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.93f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "key_scale",
    )

  val digitFontSize = (size.value * 0.42f).sp
  val letterFontSize = (size.value * 0.135f).sp

  Box(
    modifier =
      Modifier.size(size)
        .scale(scale)
        .clip(CircleShape)
        .background(
          if (isPressed) MaterialTheme.colorScheme.surfaceContainerHighest
          else MaterialTheme.colorScheme.surfaceContainerHigh
        )
        .combinedClickable(
          interactionSource = interactionSource,
          indication = ripple(),
          role = Role.Button,
          onClick = onClick,
          onLongClick = onLongClick,
        )
        .testTag("keypad_key_$digit"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = digit.toString(),
        fontSize = digitFontSize,
        lineHeight = digitFontSize,
        fontWeight = if (digit == '*' || digit == '#') FontWeight.Light else FontWeight.Normal,
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (letters.isNotEmpty()) {
        Text(
          text = letters,
          fontSize = letterFontSize,
          lineHeight = letterFontSize * 1.1f,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 1.4.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Spacer(modifier = Modifier.height(4.dp))
      }
    }
  }
}

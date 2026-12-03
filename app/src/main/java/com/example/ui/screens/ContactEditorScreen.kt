package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.ContactEntity
import com.example.ui.components.ContactAvatar
import com.example.ui.theme.ContactAvatarPalettes
import kotlinx.coroutines.launch

private val phoneLabels = listOf("mobile", "home", "work", "main", "other")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContactEditorScreen(
  existingContact: ContactEntity?,
  prefillPhone: String,
  prefillFavorite: Boolean,
  onImportPhoto: suspend (Uri) -> String?,
  onDiscardTempPhoto: (String?) -> Unit,
  onSave: suspend (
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
  ) -> Unit,
  onCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  val isEditing = existingContact != null

  var firstName by remember(existingContact?.id) { mutableStateOf(existingContact?.firstName ?: "") }
  var lastName by remember(existingContact?.id) { mutableStateOf(existingContact?.lastName ?: "") }
  var company by remember(existingContact?.id) { mutableStateOf(existingContact?.company ?: "") }
  var phoneNumber by remember(existingContact?.id, prefillPhone) {
    mutableStateOf(existingContact?.phoneNumber ?: prefillPhone)
  }
  var phoneLabel by remember(existingContact?.id) {
    mutableStateOf(existingContact?.phoneLabel ?: "mobile")
  }
  var email by remember(existingContact?.id) { mutableStateOf(existingContact?.email ?: "") }
  var notes by remember(existingContact?.id) { mutableStateOf(existingContact?.notes ?: "") }
  var photoPath by remember(existingContact?.id) { mutableStateOf(existingContact?.photoPath) }
  var tempImportedPhotos by remember { mutableStateOf(emptyList<String>()) }
  var avatarColorIndex by remember(existingContact?.id) {
    mutableIntStateOf(existingContact?.avatarColorIndex ?: (0 until ContactAvatarPalettes.size).random())
  }
  var isFavorite by remember(existingContact?.id, prefillFavorite) {
    mutableStateOf(existingContact?.isFavorite ?: prefillFavorite)
  }
  var isSaving by remember { mutableStateOf(false) }

  LaunchedEffect(existingContact) {
    if (existingContact != null) {
      firstName = existingContact.firstName
      lastName = existingContact.lastName
      company = existingContact.company
      phoneNumber = existingContact.phoneNumber
      phoneLabel = existingContact.phoneLabel
      email = existingContact.email
      notes = existingContact.notes
      photoPath = existingContact.photoPath
      avatarColorIndex = existingContact.avatarColorIndex
      isFavorite = existingContact.isFavorite
    }
  }

  // Zero-permission Android Photo Picker
  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
      if (uri != null) {
        scope.launch {
          val savedPath = onImportPhoto(uri)
          if (savedPath != null) {
            photoPath = savedPath
            tempImportedPhotos = tempImportedPhotos + savedPath
          }
        }
      }
    }

  val canSave =
    !isSaving &&
      (firstName.isNotBlank() ||
        lastName.isNotBlank() ||
        company.isNotBlank() ||
        phoneNumber.isNotBlank())

  val previewInitials = remember(firstName, lastName, company) {
    val f = firstName.trim().firstOrNull()?.uppercaseChar()
    val l = lastName.trim().firstOrNull()?.uppercaseChar()
    when {
      f != null && l != null -> "$f$l"
      f != null -> "$f"
      l != null -> "$l"
      company.trim().isNotEmpty() -> company.trim().first().uppercaseChar().toString()
      else -> "+"
    }
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
      // Top iOS Action Bar (Cancel | Title | Done)
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TextButton(
          onClick = {
            tempImportedPhotos.forEach { onDiscardTempPhoto(it) }
            onCancel()
          },
          modifier = Modifier.testTag("editor_cancel_button"),
        ) {
          Text(
            text = stringResource(R.string.action_cancel),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Text(
          text =
            stringResource(
              if (isEditing) R.string.title_edit_contact else R.string.title_new_contact
            ),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )

        TextButton(
          enabled = canSave,
          onClick = {
            isSaving = true
            scope.launch {
              // Discard any intermediate picked photos that weren't the final chosen one
              tempImportedPhotos
                .filter { it != photoPath }
                .forEach { onDiscardTempPhoto(it) }
              onSave(
                existingContact?.id,
                firstName,
                lastName,
                company,
                phoneNumber,
                phoneLabel,
                email,
                notes,
                photoPath,
                avatarColorIndex,
                isFavorite,
              )
            }
          },
          modifier = Modifier.testTag("editor_done_button"),
        ) {
          Text(
            text = stringResource(R.string.action_done),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color =
              if (canSave) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
          )
        }
      }

      Column(
        modifier =
          Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Photo Picker Avatar Section
        Box(
          modifier =
            Modifier.clip(CircleShape)
              .clickable {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
              .testTag("editor_avatar_preview"),
          contentAlignment = Alignment.Center,
        ) {
          ContactAvatar(
            photoPath = photoPath,
            initials = previewInitials,
            avatarColorIndex = avatarColorIndex,
            size = 112.dp,
            contentDescription = stringResource(R.string.action_add_photo),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.testTag("editor_pick_photo_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.AddAPhoto,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  stringResource(
                    if (photoPath.isNullOrBlank()) R.string.action_add_photo
                    else R.string.action_change_photo
                  ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          if (!photoPath.isNullOrBlank()) {
            Surface(
              onClick = { photoPath = null },
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.testTag("editor_remove_photo_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = stringResource(R.string.action_remove_photo),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }

        // Avatar Color Swatches when using Monogram Poster
        if (photoPath.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(14.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ContactAvatarPalettes.forEachIndexed { idx, pair ->
              val selected = avatarColorIndex.mod(ContactAvatarPalettes.size) == idx
              Box(
                modifier =
                  Modifier.size(32.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                    .then(
                      if (selected) {
                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                      } else Modifier
                    )
                    .clickable { avatarColorIndex = idx }
                    .testTag("editor_color_swatch_$idx"),
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Name & Company Card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            IosFormField(
              value = firstName,
              onValueChange = { firstName = it },
              placeholder = stringResource(R.string.field_first_name),
              capitalization = KeyboardCapitalization.Words,
              testTag = "editor_first_name_input",
            )
            FormDivider()
            IosFormField(
              value = lastName,
              onValueChange = { lastName = it },
              placeholder = stringResource(R.string.field_last_name),
              capitalization = KeyboardCapitalization.Words,
              testTag = "editor_last_name_input",
            )
            FormDivider()
            IosFormField(
              value = company,
              onValueChange = { company = it },
              placeholder = stringResource(R.string.field_company),
              capitalization = KeyboardCapitalization.Words,
              testTag = "editor_company_input",
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Phone & Label Card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            IosFormField(
              value = phoneNumber,
              onValueChange = { phoneNumber = it },
              placeholder = stringResource(R.string.field_phone),
              keyboardType = KeyboardType.Phone,
              testTag = "editor_phone_input",
            )
            FormDivider()
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
              Text(
                text = stringResource(R.string.field_phone_label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(6.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                phoneLabels.forEach { label ->
                  FilterChip(
                    selected = phoneLabel == label,
                    onClick = { phoneLabel = label },
                    label = { Text(label) },
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Email & Notes Card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            IosFormField(
              value = email,
              onValueChange = { email = it },
              placeholder = stringResource(R.string.field_email),
              keyboardType = KeyboardType.Email,
              testTag = "editor_email_input",
            )
            FormDivider()
            IosFormField(
              value = notes,
              onValueChange = { notes = it },
              placeholder = stringResource(R.string.field_notes),
              singleLine = false,
              capitalization = KeyboardCapitalization.Sentences,
              testTag = "editor_notes_input",
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Favorite Switch Card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.action_add_favorite),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Switch(
              checked = isFavorite,
              onCheckedChange = { isFavorite = it },
              modifier = Modifier.testTag("editor_favorite_switch"),
            )
          }
        }

        Spacer(modifier = Modifier.height(32.dp))
      }
    }
  }
}

@Composable
private fun IosFormField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  keyboardType: KeyboardType = KeyboardType.Text,
  capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
  singleLine: Boolean = true,
  testTag: String,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
    contentAlignment = Alignment.CenterStart,
  ) {
    if (value.isEmpty()) {
      Text(
        text = placeholder,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      singleLine = singleLine,
      keyboardOptions =
        KeyboardOptions(
          keyboardType = keyboardType,
          capitalization = capitalization,
        ),
      textStyle =
        MaterialTheme.typography.bodyLarge.copy(
          color = MaterialTheme.colorScheme.onSurface
        ),
      cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
      modifier = Modifier.fillMaxWidth().testTag(testTag),
    )
  }
}

@Composable
private fun FormDivider() {
  HorizontalDivider(
    modifier = Modifier.padding(start = 16.dp),
    thickness = 0.75.dp,
    color = MaterialTheme.colorScheme.outlineVariant,
  )
}

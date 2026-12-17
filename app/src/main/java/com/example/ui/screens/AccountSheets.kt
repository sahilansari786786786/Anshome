package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.feedback.DeviceBrandProfile
import com.example.feedback.FeedbackSettings
import com.example.feedback.VibrationStrength
import com.example.ui.CLASS_OPTIONS
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoTagStyle
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ReadyGreen
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.ThinkRed
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileSheet(
  initialDisplayName: String,
  initialStudentClass: String,
  initialBio: String,
  avatarUriString: String?,
  email: String,
  onUpdateProfilePhoto: (Uri) -> Unit,
  onSaveProfileDetails: (displayName: String, studentClass: String, bio: String) -> Unit,
  onDismiss: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onUpdateProfilePhoto(uri)
      onShowMessage("Profile photo updated")
    }
  }

  var displayName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
  var studentClass by remember(initialStudentClass) {
    mutableStateOf(initialStudentClass.ifBlank { "Class 10" })
  }
  var bio by remember(initialBio) { mutableStateOf(initialBio) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = PureWhite,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Edit profile",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        FriendAvatar(
          name = displayName.ifBlank { email.ifBlank { "User" } },
          avatarUriString = avatarUriString,
          sizeDp = 68,
        )
        OutlinedButton(
          onClick = {
            photoPicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
          modifier = Modifier.testTag("change_profile_photo_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.AddAPhoto,
            contentDescription = null,
            tint = ElectricBlue,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (avatarUriString == null) "Add Profile Photo" else "Change Photo",
            style = MaterialTheme.typography.labelLarge,
            color = ElectricBlue,
          )
        }
      }

      OutlinedTextField(
        value = displayName,
        onValueChange = { displayName = it },
        label = { Text("Name") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("edit_profile_name_input"),
      )

      OutlinedTextField(
        value = bio,
        onValueChange = { bio = it },
        label = { Text("Bio / Study Goal") },
        placeholder = { Text("Preparing for exams, loves Math & Science") },
        maxLines = 3,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("edit_profile_bio_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "CLASS / GRADE",
          style = MonoTagStyle,
          color = ElectricBlue,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          CLASS_OPTIONS.forEach { cls ->
            FilterChip(
              selected = studentClass == cls,
              onClick = { studentClass = cls },
              label = { Text(cls) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = ElectricBlue,
                selectedLabelColor = PureWhite,
              ),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text("Cancel")
        }
        Button(
          onClick = {
            onSaveProfileDetails(displayName, studentClass, bio)
            onShowMessage("Profile updated")
            onDismiss()
          },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = ElectricBlue,
            contentColor = PureWhite,
          ),
          modifier = Modifier
            .weight(1f)
            .testTag("save_profile_button"),
        ) {
          Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Save")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SoundVibrationSheet(
  settings: FeedbackSettings,
  detectedBrand: DeviceBrandProfile,
  onUpdateSettings: (FeedbackSettings, Boolean) -> Unit,
  onTestFeedback: (FeedbackSettings) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val activeBrand = if (settings.brandProfile == DeviceBrandProfile.AUTO) {
    detectedBrand
  } else {
    settings.brandProfile
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = PureWhite,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Sound & Vibration",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Hardware-tuned haptics & crisp feedback",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = ReadyGreen.copy(alpha = 0.14f),
        ) {
          Text(
            text = activeBrand.displayName.uppercase(),
            style = MonoTagStyle,
            color = ReadyGreen,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      // Active Brand Tuning Summary Card
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SkyBlueSoft.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.25f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.PhoneAndroid,
            contentDescription = null,
            tint = ElectricBlue,
            modifier = Modifier.size(24.dp),
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val modeLabel = if (settings.brandProfile == DeviceBrandProfile.AUTO) {
              "Auto · Detected ${detectedBrand.displayName}"
            } else {
              "Optimized for ${activeBrand.displayName}"
            }
            Text(
              text = modeLabel,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = ElectricBlue,
            )
            Text(
              text = activeBrand.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Master Sound Toggle + Volume Slider
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = null,
                tint = ElectricBlue,
              )
              Column {
                Text(
                  text = "Sound Effects",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = if (settings.soundEnabled) {
                    "Volume ${(settings.soundVolume * 100).roundToInt()}%"
                  } else {
                    "Muted"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = settings.soundEnabled,
              onCheckedChange = { enabled ->
                onUpdateSettings(settings.copy(soundEnabled = enabled), true)
              },
              colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = ElectricBlue,
              ),
              modifier = Modifier.testTag("sound_master_switch"),
            )
          }

          if (settings.soundEnabled) {
            Slider(
              value = settings.soundVolume,
              onValueChange = { vol ->
                onUpdateSettings(settings.copy(soundVolume = vol), false)
              },
              onValueChangeFinished = {
                onTestFeedback(settings)
              },
              valueRange = 0.1f..1.0f,
              colors = SliderDefaults.colors(
                thumbColor = ElectricBlue,
                activeTrackColor = ElectricBlue,
              ),
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Outlined.Vibration,
                contentDescription = null,
                tint = ThinkRed,
              )
              Column {
                Text(
                  text = "Vibration & Haptics",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = if (settings.vibrationEnabled) {
                    "Strength: ${settings.vibrationStrength.label} (${activeBrand.tapDurationMs}ms pulse)"
                  } else {
                    "Off"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = settings.vibrationEnabled,
              onCheckedChange = { enabled ->
                onUpdateSettings(settings.copy(vibrationEnabled = enabled), true)
              },
              colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = ThinkRed,
              ),
              modifier = Modifier.testTag("vibration_master_switch"),
            )
          }

          if (settings.vibrationEnabled) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              VibrationStrength.entries.forEach { strength ->
                val selected = settings.vibrationStrength == strength
                FilterChip(
                  selected = selected,
                  onClick = {
                    val updated = settings.copy(vibrationStrength = strength)
                    onUpdateSettings(updated, true)
                  },
                  label = { Text(strength.label) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ThinkRed,
                    selectedLabelColor = PureWhite,
                  ),
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      // Brand Optimization Picker (Apple, Samsung, OPPO, Redmi, realme, vivo, POCO, Infinix)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "OPTIMIZE FOR DEVICE BRAND",
          style = MonoTagStyle,
          color = ElectricBlue,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DeviceBrandProfile.entries.forEach { brand ->
            val selected = settings.brandProfile == brand
            FilterChip(
              selected = selected,
              onClick = {
                val updated = settings.copy(brandProfile = brand)
                onUpdateSettings(updated, false)
                onTestFeedback(updated)
              },
              leadingIcon = if (selected) {
                {
                  Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else {
                null
              },
              label = { Text(brand.displayName) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = ElectricBlue,
                selectedLabelColor = PureWhite,
                selectedLeadingIconColor = PureWhite,
              ),
              modifier = Modifier.testTag("brand_chip_${brand.name.lowercase()}"),
            )
          }
        }
      }

      // Event Feedback Switches
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "FEEDBACK EVENTS",
            style = MonoTagStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FeedbackEventToggleRow(
            title = "Tap & Tab Clicks",
            checked = settings.clickSoundEnabled,
            onCheckedChange = { onUpdateSettings(settings.copy(clickSoundEnabled = it), true) },
          )
          FeedbackEventToggleRow(
            title = "AI Answer Ready Chime",
            checked = settings.answerChimeEnabled,
            onCheckedChange = { onUpdateSettings(settings.copy(answerChimeEnabled = it), true) },
          )
          FeedbackEventToggleRow(
            title = "Friend Chat Send Tone",
            checked = settings.messageToneEnabled,
            onCheckedChange = { onUpdateSettings(settings.copy(messageToneEnabled = it), true) },
          )
        }
      }

      // Live Test Button
      Button(
        onClick = { onTestFeedback(settings) },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = ElectricBlue,
          contentColor = PureWhite,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("test_feedback_button"),
      ) {
        Icon(Icons.Outlined.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Test ${activeBrand.displayName} Sound & Vibration")
      }
    }
  }
}

@Composable
private fun FeedbackEventToggleRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = PureWhite,
        checkedTrackColor = ElectricBlue,
      ),
    )
  }
}

package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiEnginePreference
import com.example.ui.CLASS_OPTIONS
import com.example.ui.MainUiState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoTagStyle
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ReadyGreen
import com.example.ui.theme.ThinkRed

@Composable
fun RouterScreen(
  uiState: MainUiState,
  onUpdateProfilePhoto: (Uri) -> Unit,
  onSaveProfileDetails: (displayName: String, studentClass: String, bio: String) -> Unit,
  onSelectEngine: (AiEnginePreference) -> Unit,
  onClearCooldowns: () -> Unit,
  onSignOut: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onUpdateProfilePhoto(uri)
      onShowMessage("Profile photo updated")
    }
  }

  var displayName by remember(uiState.session.displayName) {
    mutableStateOf(uiState.session.displayName)
  }
  var studentClass by remember(uiState.session.studentClass) {
    mutableStateOf(uiState.session.studentClass.ifBlank { "Class 10" })
  }
  var bio by remember(uiState.session.bio) {
    mutableStateOf(uiState.session.bio)
  }

  val totalAnswers = uiState.answers.size
  val avgLatency = if (uiState.answers.isNotEmpty()) {
    uiState.answers.map { it.latencyMs }.average().toLong()
  } else {
    0L
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 720.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Profile Photo & Details Card
      item(key = "profile_card") {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Box(
                modifier = Modifier
                  .clickable {
                    photoPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                  }
                  .testTag("profile_photo_picker"),
              ) {
                FriendAvatar(
                  name = displayName.ifBlank { uiState.session.email.ifBlank { "User" } },
                  avatarUriString = uiState.session.avatarUrl,
                  sizeDp = 76,
                )
                Surface(
                  shape = CircleShape,
                  color = ElectricBlue,
                  border = BorderStroke(2.dp, PureWhite),
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AddAPhoto,
                    contentDescription = "Add profile photo",
                    tint = PureWhite,
                    modifier = Modifier.padding(5.dp),
                  )
                }
              }

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = displayName.ifBlank { "Answer Home User" },
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                  text = uiState.session.email.ifBlank { "Guest session" },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                  onClick = {
                    photoPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                  },
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.testTag("change_profile_photo_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AddAPhoto,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (uiState.session.avatarUrl == null) "Add Profile Photo" else "Change Photo",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricBlue,
                  )
                }
              }
            }

            OutlinedTextField(
              value = displayName,
              onValueChange = { displayName = it },
              label = { Text("Display Name") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
              value = bio,
              onValueChange = { bio = it },
              label = { Text("Study Bio / Goal") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "MY CLASS",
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

            Button(
              onClick = {
                onSaveProfileDetails(displayName, studentClass, bio)
                onShowMessage("Profile saved")
              },
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = ElectricBlue,
                contentColor = PureWhite,
              ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save Profile", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      // Secure AI Engine Card (API internals hidden)
      item(key = "secure_engine_card") {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = ElectricBlue.copy(alpha = 0.10f),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier
                      .padding(10.dp)
                      .size(20.dp),
                  )
                }
                Column {
                  Text(
                    text = "Secure AI Engine",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                  Text(
                    text = "Protected credentials · High-speed routing",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (uiState.configuredProviderCount > 0) {
                  ReadyGreen.copy(alpha = 0.14f)
                } else {
                  ThinkRed.copy(alpha = 0.12f)
                },
              ) {
                Text(
                  text = if (uiState.configuredProviderCount > 0) "PROTECTED" else "OFFLINE",
                  style = MonoTagStyle,
                  color = if (uiState.configuredProviderCount > 0) ReadyGreen else ThinkRed,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.weight(1f),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text("ANSWERS", style = MonoTagStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    text = "$totalAnswers",
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricBlue,
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.weight(1f),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Bolt,
                      contentDescription = null,
                      tint = ThinkRed,
                      modifier = Modifier.size(14.dp),
                    )
                    Text("AVG SPEED", style = MonoTagStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Text(
                    text = if (avgLatency > 0L) "${avgLatency}ms" else "Fast",
                    style = MaterialTheme.typography.titleLarge,
                    color = ThinkRed,
                  )
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "PREFERRED ENGINE",
                style = MonoTagStyle,
                color = ElectricBlue,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AiEnginePreference.entries.forEach { option ->
                  FilterChip(
                    selected = uiState.enginePreference == option,
                    onClick = {
                      onSelectEngine(option)
                      if (option == AiEnginePreference.GEMINI && !uiState.geminiConfigured) {
                        onShowMessage("Add your Gemini secret in AI Studio Secrets for direct Gemini answers.")
                      }
                    },
                    label = {
                      val statusText = if (option == AiEnginePreference.GEMINI) {
                        if (uiState.geminiConfigured) "Gemini (Ready)" else "Gemini (Add Key)"
                      } else {
                        option.label
                      }
                      Text(statusText)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = ElectricBlue,
                      selectedLabelColor = PureWhite,
                    ),
                  )
                }
              }
            }

            OutlinedButton(
              onClick = onClearCooldowns,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("reset_cooldowns_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Refresh Engine Connection", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
            }
          }
        }
      }

      // Account Card
      item(key = "account_card") {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = ReadyGreen,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (uiState.session.isGuest) "Guest Session" else "Verified Account",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                  text = uiState.session.email.ifBlank { "No active email" },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = ReadyGreen.copy(alpha = 0.14f),
              ) {
                Text(
                  text = "18+ VERIFIED",
                  style = MonoTagStyle,
                  color = ReadyGreen,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            Button(
              onClick = onSignOut,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = ThinkRed.copy(alpha = 0.10f),
                contentColor = ThinkRed,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("sign_out_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (uiState.session.isGuest) "Switch to Account Sign-In" else stringResource(R.string.sign_out),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}

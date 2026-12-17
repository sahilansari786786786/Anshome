package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiEnginePreference
import com.example.data.AnswerEntity
import com.example.feedback.DeviceBrandProfile
import com.example.feedback.FeedbackSettings
import com.example.ui.MainUiState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoTagStyle
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ReadyGreen
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.ThinkRed

@Composable
fun RouterScreen(
  uiState: MainUiState,
  onUpdateProfilePhoto: (Uri) -> Unit,
  onSaveProfileDetails: (displayName: String, studentClass: String, bio: String) -> Unit,
  onUpdateFeedbackSettings: (FeedbackSettings, Boolean) -> Unit,
  onTestFeedback: (FeedbackSettings) -> Unit,
  onSelectEngine: (AiEnginePreference) -> Unit,
  onClearCooldowns: () -> Unit,
  onOpenAnswer: () -> Unit,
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

  var showEditProfileSheet by rememberSaveable { mutableStateOf(false) }
  var showSoundVibrationSheet by rememberSaveable { mutableStateOf(false) }
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }

  val displayName = uiState.session.displayName.ifBlank { "Answer Home User" }
  val handleSlug = (
    uiState.session.displayName.ifBlank {
      uiState.session.email.substringBefore("@").ifBlank { "student" }
    }
    ).lowercase().replace(Regex("[^a-z0-9_]"), "")
    .ifBlank { "student" }

  val savedAnswers = uiState.answers.filter { it.isBookmarked }
  val totalAnswers = uiState.answers.size
  val friendsCount = uiState.friends.size
  val savedCount = savedAnswers.size
  val avgLatency = if (uiState.answers.isNotEmpty()) {
    uiState.answers.map { it.latencyMs }.average().toLong()
  } else {
    0L
  }
  val activeBrand = if (uiState.feedbackSettings.brandProfile == DeviceBrandProfile.AUTO) {
    uiState.detectedBrandProfile
  } else {
    uiState.feedbackSettings.brandProfile
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(PureWhite),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 720.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      // TikTok-inspired Top Header
      item(key = "tiktok_header") {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = SkyBlueSoft,
            ) {
              Text(
                text = uiState.session.studentClass.ifBlank { "Class 10" },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = ElectricBlue,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = displayName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (!uiState.session.isGuest) {
                Icon(
                  imageVector = Icons.Outlined.Verified,
                  contentDescription = "Verified account",
                  tint = ElectricBlue,
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            IconButton(
              onClick = { showSoundVibrationSheet = true },
              modifier = Modifier.testTag("top_sound_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = "Sound and vibration settings",
                tint = MaterialTheme.colorScheme.onBackground,
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Centered Avatar with Electric Blue + Think Red Ring
          Box(
            modifier = Modifier
              .clickable {
                photoPicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              }
              .testTag("profile_photo_picker"),
          ) {
            Box(
              modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .border(
                  width = 3.dp,
                  brush = Brush.linearGradient(listOf(ElectricBlue, ThinkRed)),
                  shape = CircleShape,
                )
                .padding(5.dp),
              contentAlignment = Alignment.Center,
            ) {
              FriendAvatar(
                name = displayName,
                avatarUriString = uiState.session.avatarUrl,
                sizeDp = 88,
              )
            }
            Surface(
              shape = CircleShape,
              color = ElectricBlue,
              border = BorderStroke(2.dp, PureWhite),
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(30.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.AddAPhoto,
                contentDescription = "Change profile photo",
                tint = PureWhite,
                modifier = Modifier.padding(6.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Text(
            text = "@$handleSlug",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
          )

          Spacer(modifier = Modifier.height(14.dp))

          // TikTok 3-Column Metrics Row
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            TikTokStatColumn(
              value = "$friendsCount",
              label = "Friends",
              modifier = Modifier.weight(1f),
            )
            Box(
              modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(MaterialTheme.colorScheme.outline),
            )
            TikTokStatColumn(
              value = "$totalAnswers",
              label = "Answers",
              modifier = Modifier.weight(1f),
            )
            Box(
              modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(MaterialTheme.colorScheme.outline),
            )
            TikTokStatColumn(
              value = "$savedCount",
              label = "Saved",
              modifier = Modifier.weight(1f),
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          // TikTok-style Action Buttons Row (Edit Profile + Sound & Vibration)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = { showEditProfileSheet = true },
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onBackground,
              ),
              contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
              modifier = Modifier.testTag("edit_profile_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Edit profile",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
              )
            }

            OutlinedButton(
              onClick = { showSoundVibrationSheet = true },
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              modifier = Modifier.testTag("quick_sound_vibration_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Sound & Vibration",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricBlue,
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Centered Bio
          Text(
            text = uiState.session.bio.ifBlank { "Tap Edit profile to add your study goal or bio." },
            style = MaterialTheme.typography.bodyMedium,
            color = if (uiState.session.bio.isBlank()) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onBackground
            },
            textAlign = TextAlign.Center,
            modifier = Modifier
              .clickable { showEditProfileSheet = true }
              .padding(horizontal = 24.dp, vertical = 4.dp),
          )
        }
      }

      // Clickable Sound & Vibration Settings Banner Row (Always Visible & Shows Active Tuning)
      item(key = "sound_vibration_settings_row") {
        Card(
          onClick = { showSoundVibrationSheet = true },
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.25f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("sound_vibration_row"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = ElectricBlue.copy(alpha = 0.12f),
            ) {
              Icon(
                imageVector = Icons.Outlined.Vibration,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier
                  .padding(10.dp)
                  .size(20.dp),
              )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "Sound & Vibration",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = ThinkRed.copy(alpha = 0.12f),
                ) {
                  Text(
                    text = activeBrand.displayName.uppercase(),
                    style = MonoTagStyle,
                    color = ThinkRed,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  )
                }
              }
              val soundSummary = if (uiState.feedbackSettings.soundEnabled) "Sound On" else "Muted"
              val vibSummary = if (uiState.feedbackSettings.vibrationEnabled) {
                "Vibration ${uiState.feedbackSettings.vibrationStrength.label}"
              } else {
                "Vibration Off"
              }
              Text(
                text = "$soundSummary · $vibSummary · Tap to optimize",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Icon(
              imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
              contentDescription = "Open Sound and Vibration settings",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // TikTok-style Tab Strip (Answers | Saved | Settings)
      item(key = "tiktok_tabs") {
        Column(modifier = Modifier.fillMaxWidth()) {
          TabRow(
            selectedTabIndex = selectedTab,
            containerColor = PureWhite,
            contentColor = ElectricBlue,
            indicator = { tabPositions ->
              if (selectedTab < tabPositions.size) {
                TabRowDefaults.SecondaryIndicator(
                  modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                  color = ElectricBlue,
                )
              }
            },
          ) {
            Tab(
              selected = selectedTab == 0,
              onClick = { selectedTab = 0 },
              icon = { Icon(Icons.Outlined.GridView, contentDescription = "Answers grid") },
              text = { Text("Answers") },
              modifier = Modifier.testTag("profile_tab_answers"),
            )
            Tab(
              selected = selectedTab == 1,
              onClick = { selectedTab = 1 },
              icon = { Icon(Icons.Outlined.BookmarkBorder, contentDescription = "Saved answers") },
              text = { Text("Saved") },
              modifier = Modifier.testTag("profile_tab_saved"),
            )
            Tab(
              selected = selectedTab == 2,
              onClick = { selectedTab = 2 },
              icon = { Icon(Icons.Outlined.Tune, contentDescription = "Settings and engine") },
              text = { Text("Settings") },
              modifier = Modifier.testTag("profile_tab_settings"),
            )
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        }
      }

      when (selectedTab) {
        0 -> {
          item(key = "answers_grid") {
            TikTokAnswerGrid(
              answers = uiState.answers,
              emptyTitle = "No answers yet",
              emptySubtitle = "Questions you solve in Ask will appear here in your study grid.",
              onOpenAnswer = onOpenAnswer,
            )
          }
        }
        1 -> {
          item(key = "saved_grid") {
            TikTokAnswerGrid(
              answers = savedAnswers,
              emptyTitle = "No saved answers yet",
              emptySubtitle = "Bookmark any answer to pin it to your profile collection.",
              onOpenAnswer = onOpenAnswer,
            )
          }
        }
        else -> {
          item(key = "engine_and_account_panel") {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              // Secure AI Engine Card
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
                      modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      AiEnginePreference.entries.forEach { option ->
                        val needsKey = option.providerId != null && !uiState.isEngineConfigured(option)
                        FilterChip(
                          selected = uiState.enginePreference == option,
                          onClick = {
                            onSelectEngine(option)
                            if (needsKey) {
                              val keyHint = when (option) {
                                AiEnginePreference.GEMINI -> "GEMINI_API_KEY"
                                AiEnginePreference.CLOUDFLARE -> "CLOUDFLARE_API_TOKEN & CLOUDFLARE_ACCOUNT_ID"
                                AiEnginePreference.OPENROUTER -> "OPENROUTER_API_KEY"
                                AiEnginePreference.AUTO -> ""
                              }
                              onShowMessage("Add $keyHint in Secrets (or Supabase ai-proxy) for direct ${option.label} answers.")
                            }
                          },
                          label = {
                            val statusText = if (option.providerId != null) {
                              if (!needsKey) "${option.label} (Ready)" else "${option.label} (Add Key)"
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

              // Account Card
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
    }
  }

  if (showEditProfileSheet) {
    EditProfileSheet(
      initialDisplayName = uiState.session.displayName,
      initialStudentClass = uiState.session.studentClass,
      initialBio = uiState.session.bio,
      avatarUriString = uiState.session.avatarUrl,
      email = uiState.session.email,
      onUpdateProfilePhoto = onUpdateProfilePhoto,
      onSaveProfileDetails = onSaveProfileDetails,
      onDismiss = { showEditProfileSheet = false },
      onShowMessage = onShowMessage,
    )
  }

  if (showSoundVibrationSheet) {
    SoundVibrationSheet(
      settings = uiState.feedbackSettings,
      detectedBrand = uiState.detectedBrandProfile,
      onUpdateSettings = onUpdateFeedbackSettings,
      onTestFeedback = onTestFeedback,
      onDismiss = { showSoundVibrationSheet = false },
    )
  }
}

@Composable
private fun TikTokStatColumn(
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun TikTokAnswerGrid(
  answers: List<AnswerEntity>,
  emptyTitle: String,
  emptySubtitle: String,
  onOpenAnswer: () -> Unit,
) {
  if (answers.isEmpty()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = emptyTitle,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = emptySubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
    return
  }

  val rows = answers.chunked(2)
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    rows.forEach { pair ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        pair.forEach { item ->
          Card(
            onClick = onOpenAnswer,
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier
              .weight(1f)
              .height(132.dp),
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = SkyBlueSoft,
              ) {
                Text(
                  text = item.subject.ifBlank { item.topic }.take(16),
                  style = MonoTagStyle,
                  color = ElectricBlue,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                )
              }
              Text(
                text = item.question,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${item.latencyMs}ms · ${item.studentClass}",
                style = MonoTagStyle,
                color = ThinkRed,
                maxLines = 1,
              )
            }
          }
        }
        if (pair.size == 1) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

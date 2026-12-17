package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.AiEnginePreference
import com.example.ai.AnswerRewriteMode
import com.example.data.AnswerEntity
import com.example.ui.CLASS_OPTIONS
import com.example.ui.MainUiState
import com.example.ui.SUBJECT_OPTIONS
import com.example.ui.components.AnswerCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoTagStyle
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ReadyGreen
import com.example.ui.theme.ThinkRed

private val STARTER_PROMPTS = listOf(
  "Explain Newton's 3rd Law with a rocket example",
  "How does quadratic factoring work step by step?",
  "Summarize photosynthesis cleanly for revision",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskScreen(
  uiState: MainUiState,
  onPromptChange: (String) -> Unit,
  onImageSelected: (Uri?) -> Unit,
  onStructuredModeChange: (Boolean) -> Unit,
  onSelectClass: (String) -> Unit,
  onSelectSubject: (String) -> Unit,
  onSelectEngine: (AiEnginePreference) -> Unit,
  onClearReplyToAnswer: () -> Unit,
  onReplyToAnswer: (AnswerEntity) -> Unit,
  onRewriteAnswer: (Long, AnswerRewriteMode) -> Unit,
  onSubmitQuestion: (String?) -> Unit,
  onToggleBookmark: (Long) -> Unit,
  onDeleteAnswer: (Long) -> Unit,
  onNavigateToRouter: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onImageSelected(uri)
    }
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
      // Top Header Bar with Profile Avatar + Router Pill
      item(key = "header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_book_tick_art_1797443661169),
              contentDescription = "Answer Home logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onNavigateToRouter() },
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "Answer Home",
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = ThinkRed.copy(alpha = 0.10f),
                ) {
                  Text(
                    text = "FAST",
                    style = MonoTagStyle,
                    color = ThinkRed,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              Text(
                text = "${uiState.selectedClass} · ${uiState.selectedSubject}",
                style = MaterialTheme.typography.bodySmall,
                color = ElectricBlue,
              )
            }
          }

          Surface(
            onClick = onNavigateToRouter,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              val dotColor = if (uiState.configuredProviderCount > 0) ReadyGreen else ThinkRed
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(dotColor),
              )
              Icon(
                imageVector = Icons.Outlined.Hub,
                contentDescription = "Open profile",
                modifier = Modifier.size(16.dp),
                tint = ElectricBlue,
              )
              Text(
                text = if (uiState.configuredProviderCount > 0) "Secure AI" else "Offline",
                style = MonoTagStyle,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }
          }
        }
      }

      // Class & Subject Picker Row
      item(key = "class_subject") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "CLASS",
              style = MonoTagStyle,
              color = ElectricBlue,
              modifier = Modifier.padding(end = 4.dp),
            )
            CLASS_OPTIONS.forEach { cls ->
              val selected = uiState.selectedClass == cls
              FilterChip(
                selected = selected,
                onClick = { onSelectClass(cls) },
                label = { Text(cls, style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElectricBlue,
                  selectedLabelColor = PureWhite,
                ),
                modifier = Modifier.testTag("class_chip_$cls"),
              )
            }
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "SUBJECT",
              style = MonoTagStyle,
              color = ThinkRed,
              modifier = Modifier.padding(end = 4.dp),
            )
            SUBJECT_OPTIONS.forEach { subj ->
              val selected = uiState.selectedSubject == subj
              FilterChip(
                selected = selected,
                onClick = { onSelectSubject(subj) },
                label = { Text(subj, style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ThinkRed,
                  selectedLabelColor = PureWhite,
                ),
                modifier = Modifier.testTag("subject_chip_$subj"),
              )
            }
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "ENGINE",
              style = MonoTagStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(end = 4.dp),
            )
            AiEnginePreference.entries.forEach { option ->
              val selected = uiState.enginePreference == option
              val needsKey = option.providerId != null && !uiState.isEngineConfigured(option)
              FilterChip(
                selected = selected,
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
                  val suffix = if (needsKey) " (Key needed)" else ""
                  Text("${option.label}$suffix", style = MaterialTheme.typography.labelMedium)
                },
                leadingIcon = {
                  Icon(
                    imageVector = when (option) {
                      AiEnginePreference.GEMINI -> Icons.Filled.AutoAwesome
                      AiEnginePreference.CLOUDFLARE -> Icons.Outlined.Cloud
                      AiEnginePreference.OPENROUTER -> Icons.Outlined.Hub
                      AiEnginePreference.AUTO -> Icons.Outlined.Bolt
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElectricBlue,
                  selectedLabelColor = PureWhite,
                  selectedLeadingIconColor = PureWhite,
                ),
                modifier = Modifier.testTag("engine_chip_${option.name.lowercase()}"),
              )
            }
          }
        }
      }

      // Prompt Composer Card
      item(key = "composer") {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
          border = BorderStroke(1.5.dp, ElectricBlue.copy(alpha = 0.25f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Replying to answer context banner
            AnimatedVisibility(visible = !uiState.replyToAnswerSnippet.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = ThinkRed.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, ThinkRed.copy(alpha = 0.35f)),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .width(3.dp)
                      .height(26.dp)
                      .clip(RoundedCornerShape(99.dp))
                      .background(ThinkRed),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "REPLYING TO ANSWER",
                      style = MonoTagStyle,
                      color = ThinkRed,
                    )
                    Text(
                      text = uiState.replyToAnswerSnippet.orEmpty(),
                      style = MaterialTheme.typography.bodySmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  IconButton(onClick = onClearReplyToAnswer) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Cancel reply",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }

            OutlinedTextField(
              value = uiState.promptText,
              onValueChange = onPromptChange,
              placeholder = {
                Text(
                  text = stringResource(R.string.ask_placeholder),
                  style = MaterialTheme.typography.bodyMedium,
                )
              },
              minLines = 2,
              maxLines = 6,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("ask_input"),
            )

            // Selected image preview
            AnimatedVisibility(visible = uiState.selectedImageUri != null) {
              uiState.selectedImageUri?.let { uri ->
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    AsyncImage(
                      model = uri,
                      contentDescription = "Selected photo preview",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "Vision photo attached",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                      )
                      Text(
                        text = "Routes across fast vision models",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    IconButton(onClick = { onImageSelected(null) }) {
                      Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.clear_photo),
                      )
                    }
                  }
                }
              }
            }

            // Error banner
            AnimatedVisibility(visible = !uiState.askError.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = ThinkRed.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, ThinkRed.copy(alpha = 0.5f)),
              ) {
                Text(
                  text = uiState.askError.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onBackground,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                )
              }
            }

            // Controls Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                  },
                  enabled = !uiState.isAsking,
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                  modifier = Modifier.testTag("attach_photo_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AddPhotoAlternate,
                    contentDescription = stringResource(R.string.attach_photo),
                    tint = ElectricBlue,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Photo", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                }

                FilterChip(
                  selected = uiState.structuredMode,
                  onClick = { onStructuredModeChange(!uiState.structuredMode) },
                  label = {
                    Text(
                      text = stringResource(R.string.structured_mode),
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.AutoAwesome,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ThinkRed,
                    selectedLabelColor = PureWhite,
                    selectedLeadingIconColor = PureWhite,
                  ),
                  modifier = Modifier.testTag("structured_mode_chip"),
                )
              }

              Button(
                onClick = { onSubmitQuestion(null) },
                enabled = !uiState.isAsking &&
                  (uiState.promptText.isNotBlank() || uiState.selectedImageUri != null),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = ElectricBlue,
                  contentColor = PureWhite,
                ),
                modifier = Modifier.testTag("ask_button"),
              ) {
                if (uiState.isAsking) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = PureWhite,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Thinking…",
                    style = MaterialTheme.typography.labelLarge,
                  )
                } else {
                  Text(stringResource(R.string.ask_button), style = MaterialTheme.typography.labelLarge)
                  Spacer(modifier = Modifier.width(6.dp))
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Empty State & Starter Prompts
      if (uiState.answers.isEmpty()) {
        item(key = "empty_state") {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(135.dp),
              ) {
                Image(
                  painter = painterResource(id = R.drawable.img_answer_hero_1797440395771),
                  contentDescription = "Answer Home studio illustration",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .background(
                      Brush.verticalGradient(
                        listOf(Color.Transparent, MaterialTheme.colorScheme.surface),
                      ),
                    ),
                )
              }
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Bolt,
                    contentDescription = null,
                    tint = ThinkRed,
                  )
                  Text(
                    text = stringResource(R.string.no_answers_yet),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                }
                Text(
                  text = stringResource(R.string.no_answers_hint),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  STARTER_PROMPTS.forEach { starter ->
                    AssistChip(
                      onClick = { onSubmitQuestion(starter) },
                      label = {
                        Text(
                          text = starter,
                          style = MaterialTheme.typography.labelMedium,
                        )
                      },
                    )
                  }
                }
              }
            }
          }
        }
      } else {
        items(items = uiState.answers, key = { it.id }) { answer ->
          AnswerCard(
            item = answer,
            isRewriting = uiState.rewritingAnswerId == answer.id,
            onToggleBookmark = onToggleBookmark,
            onDelete = onDeleteAnswer,
            onReplyClick = onReplyToAnswer,
            onRewriteClick = onRewriteAnswer,
            onFollowUpClick = { followUp -> onSubmitQuestion(followUp) },
            onCopied = onShowMessage,
          )
        }
      }
    }
  }
}

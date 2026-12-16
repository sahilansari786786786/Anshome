package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.AnswerRewriteMode
import com.example.data.AnswerEntity
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoTagStyle
import com.example.ui.theme.ReadyGreen
import com.example.ui.theme.ThinkRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnswerCard(
  item: AnswerEntity,
  isRewriting: Boolean,
  onToggleBookmark: (Long) -> Unit,
  onDelete: (Long) -> Unit,
  onReplyClick: (AnswerEntity) -> Unit,
  onRewriteClick: (Long, AnswerRewriteMode) -> Unit,
  onFollowUpClick: (String) -> Unit,
  onCopied: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  val takeaways = item.takeawaysList()
  val followUps = item.followUpsList()

  Card(
    modifier = modifier
      .fillMaxWidth()
      .animateContentSize()
      .testTag("answer_card_${item.id}"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top Metadata: Secure AI badge, Latency, Class (Blue), Subject (Think Red)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .horizontalScroll(rememberScrollState()),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = ReadyGreen.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, ReadyGreen.copy(alpha = 0.4f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = ReadyGreen,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = "Answer AI",
                style = MonoTagStyle,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = "${item.latencyMs}ms",
              style = MonoTagStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }

          Surface(
            shape = RoundedCornerShape(999.dp),
            color = ElectricBlue.copy(alpha = 0.10f),
          ) {
            Text(
              text = item.studentClass,
              style = MonoTagStyle,
              color = ElectricBlue,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }

          Surface(
            shape = RoundedCornerShape(999.dp),
            color = ThinkRed.copy(alpha = 0.10f),
          ) {
            Text(
              text = item.subject,
              style = MonoTagStyle,
              color = ThinkRed,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = formatTimestamp(item.createdAt),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Quoted Reply-to Context if replying to an earlier answer
      if (!item.replyToSnippet.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = ThinkRed.copy(alpha = 0.07f),
          border = BorderStroke(1.dp, ThinkRed.copy(alpha = 0.25f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .width(3.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(ThinkRed),
            )
            Text(
              text = "Replying to: ${item.replyToSnippet}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Question & optional attached image
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Text(
          text = item.question,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.weight(1f),
        )
        if (!item.imageUriString.isNullOrBlank()) {
          AsyncImage(
            model = Uri.parse(item.imageUriString),
            contentDescription = "Attached question image",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(56.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant),
          )
        }
      }

      // Executive Summary callout if structured
      if (item.isStructured && item.summary.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = ElectricBlue.copy(alpha = 0.07f),
          border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.25f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "THINK BRIEF",
              style = MonoTagStyle,
              color = ThinkRed,
            )
            Text(
              text = item.summary,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
        }
      }

      // Main Answer Body
      Text(
        text = item.answerText,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
      )

      // Length / Size Rewrite Controls (1 Sentence, Smaller, Small, Big, Bigger)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "ADJUST SIZE",
            style = MonoTagStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (isRewriting) {
            CircularProgressIndicator(
              modifier = Modifier.size(14.dp),
              strokeWidth = 2.dp,
              color = ElectricBlue,
            )
          }
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AnswerRewriteMode.entries.forEach { mode ->
            val isThinkRedHighlight = mode == AnswerRewriteMode.ONE_SENTENCE || mode == AnswerRewriteMode.BIGGER
            Surface(
              onClick = { onRewriteClick(item.id, mode) },
              enabled = !isRewriting,
              shape = RoundedCornerShape(999.dp),
              color = if (isThinkRedHighlight) {
                ThinkRed.copy(alpha = 0.08f)
              } else {
                ElectricBlue.copy(alpha = 0.08f)
              },
              border = BorderStroke(
                1.dp,
                if (isThinkRedHighlight) ThinkRed.copy(alpha = 0.35f) else ElectricBlue.copy(alpha = 0.35f),
              ),
              modifier = Modifier.testTag("rewrite_${mode.name.lowercase()}_${item.id}"),
            ) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isThinkRedHighlight) ThinkRed else ElectricBlue,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              )
            }
          }
        }
      }

      // Takeaways
      if (takeaways.isNotEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "KEY TAKEAWAYS",
            style = MonoTagStyle,
            color = ThinkRed,
          )
          takeaways.forEach { bullet ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Box(
                modifier = Modifier
                  .padding(top = 7.dp)
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(ElectricBlue),
              )
              Text(
                text = bullet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }
          }
        }
      }

      // Follow-up Chips
      if (followUps.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "FOLLOW UP",
            style = MonoTagStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            followUps.forEach { followUp ->
              AssistChip(
                onClick = { onFollowUpClick(followUp) },
                label = {
                  Text(
                    text = followUp,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                trailingIcon = {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Ask follow-up",
                    tint = ElectricBlue,
                    modifier = Modifier.size(16.dp),
                  )
                },
                colors = AssistChipDefaults.assistChipColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
              )
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // Footer Actions (Reply + Copy + Bookmark + Delete)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TextButton(
          onClick = { onReplyClick(item) },
          modifier = Modifier.testTag("reply_answer_${item.id}"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Reply,
            contentDescription = "Reply to answer",
            tint = ElectricBlue,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Reply",
            style = MaterialTheme.typography.labelLarge,
            color = ElectricBlue,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = {
              val copyText = buildString {
                if (item.summary.isNotBlank()) appendLine(item.summary).appendLine()
                append(item.answerText)
              }
              clipboard.setText(AnnotatedString(copyText))
              onCopied("Answer copied to clipboard")
            },
          ) {
            Icon(
              imageVector = Icons.Outlined.ContentCopy,
              contentDescription = "Copy answer",
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = { onToggleBookmark(item.id) },
          ) {
            Icon(
              imageVector = if (item.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
              contentDescription = if (item.isBookmarked) "Remove bookmark" else "Save answer",
              tint = if (item.isBookmarked) ThinkRed else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(22.dp),
            )
          }
          IconButton(
            onClick = { onDelete(item.id) },
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = "Delete answer",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(21.dp),
            )
          }
        }
      }
    }
  }
}

private fun formatTimestamp(millis: Long): String {
  return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))
}

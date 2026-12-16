package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChatMessageEntity
import com.example.data.FriendEntity
import com.example.ui.MainUiState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoTagStyle
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ThinkRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FriendsScreen(
  uiState: MainUiState,
  onSearchQueryChange: (String) -> Unit,
  onAddFriend: (name: String, handleOrEmail: String, studentClass: String, subject: String, avatarUri: Uri?) -> Unit,
  onPromoteFriend: (FriendEntity) -> Unit,
  onDeleteFriend: (Long) -> Unit,
  onOpenChat: (Long?) -> Unit,
  onChatDraftChange: (String) -> Unit,
  onChatImageSelected: (Uri?) -> Unit,
  onReplyToMessage: (ChatMessageEntity?) -> Unit,
  onSendChatMessage: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeFriend = uiState.activeChatFriend
  var showAddDialog by remember { mutableStateOf(false) }

  if (activeFriend != null) {
    BackHandler { onOpenChat(null) }
    FriendChatView(
      friend = activeFriend,
      messages = uiState.activeChatMessages,
      draft = uiState.chatMessageDraft,
      selectedImageUri = uiState.chatImageUri,
      replyToMessage = uiState.replyToChatMessage,
      onBack = { onOpenChat(null) },
      onDraftChange = onChatDraftChange,
      onImageSelected = onChatImageSelected,
      onReplyToMessage = onReplyToMessage,
      onSend = onSendChatMessage,
      modifier = modifier,
    )
    return
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 720.dp)
        .fillMaxSize(),
    ) {
      // Header + Search & Add by Name Only
      val trimmedQuery = uiState.friendSearchQuery.trim()
      val hasExactMatch = trimmedQuery.isNotEmpty() && (
        uiState.friends.any { it.name.equals(trimmedQuery, ignoreCase = true) } ||
          uiState.filteredDiscoverablePeople.any { it.name.equals(trimmedQuery, ignoreCase = true) }
        )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = "Study Friends",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Type a name to search or add instantly",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Button(
            onClick = {
              if (trimmedQuery.isNotEmpty() && !hasExactMatch) {
                onAddFriend(trimmedQuery, "", uiState.selectedClass, uiState.selectedSubject, null)
              } else {
                showAddDialog = true
              }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = ElectricBlue,
              contentColor = PureWhite,
            ),
            modifier = Modifier.testTag("add_friend_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.PersonAdd,
              contentDescription = "Add friend",
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add", style = MaterialTheme.typography.labelLarge)
          }
        }

        OutlinedTextField(
          value = uiState.friendSearchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text(stringResource(R.string.search_friends)) },
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.friendSearchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(Icons.Filled.Close, contentDescription = "Clear friend search")
              }
            }
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(
            onDone = {
              if (trimmedQuery.isNotEmpty() && !hasExactMatch) {
                onAddFriend(trimmedQuery, "", uiState.selectedClass, uiState.selectedSubject, null)
              }
            },
          ),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("search_friends_input"),
        )
      }

      val filteredFriends = uiState.filteredFriends
      val discoverablePeople = uiState.filteredDiscoverablePeople

      if (filteredFriends.isEmpty() && discoverablePeople.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = ElectricBlue.copy(alpha = 0.10f),
            ) {
              Icon(
                imageVector = Icons.Outlined.Group,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier
                  .padding(18.dp)
                  .size(36.dp),
              )
            }
            Text(
              text = if (trimmedQuery.isNotEmpty()) "No people found for \"$trimmedQuery\"" else "No friends added yet",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = if (trimmedQuery.isNotEmpty()) {
                "Tap below to add \"$trimmedQuery\" by name and start chatting."
              } else {
                "Search any name above to find people or add a new friend."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = {
                if (trimmedQuery.isNotEmpty()) {
                  onAddFriend(trimmedQuery, "", uiState.selectedClass, uiState.selectedSubject, null)
                } else {
                  showAddDialog = true
                }
              },
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
              modifier = Modifier.testTag("quick_add_friend_empty_button"),
            ) {
              Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (trimmedQuery.isNotEmpty()) "Add \"$trimmedQuery\"" else "Add Friend by Name")
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (filteredFriends.isNotEmpty()) {
            item(key = "header_your_friends") {
              Text(
                text = "YOUR FRIENDS (${filteredFriends.size})",
                style = MonoTagStyle,
                color = ElectricBlue,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
              )
            }
            items(items = filteredFriends, key = { "friend_${it.id}" }) { friend ->
              val lastMessage = uiState.allMessages.firstOrNull { it.friendId == friend.id }
              FriendRowCard(
                friend = friend,
                lastMessage = lastMessage,
                onClick = { onOpenChat(friend.id) },
                onDelete = { onDeleteFriend(friend.id) },
              )
            }
          }

          if (discoverablePeople.isNotEmpty()) {
            item(key = "header_discover_people") {
              Text(
                text = if (trimmedQuery.isNotEmpty()) {
                  "PEOPLE MATCHING \"$trimmedQuery\" (NOT FRIENDS YET)"
                } else {
                  "PEOPLE YOU CAN ADD"
                },
                style = MonoTagStyle,
                color = ThinkRed,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
              )
            }
            items(items = discoverablePeople, key = { "discover_${it.id}_${it.name}" }) { person ->
              DiscoverPersonCard(
                person = person,
                onAddClick = { onPromoteFriend(person) },
              )
            }
          }

          if (trimmedQuery.isNotEmpty() && !hasExactMatch) {
            item(key = "quick_add_banner") {
              Card(
                onClick = {
                  onAddFriend(trimmedQuery, "", uiState.selectedClass, uiState.selectedSubject, null)
                },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ElectricBlue.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("quick_add_friend_card"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Surface(
                    shape = CircleShape,
                    color = ElectricBlue,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.PersonAdd,
                      contentDescription = "Add $trimmedQuery",
                      tint = PureWhite,
                      modifier = Modifier.padding(10.dp).size(20.dp),
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Add \"$trimmedQuery\" as new friend",
                      style = MaterialTheme.typography.titleMedium,
                      color = ElectricBlue,
                    )
                    Text(
                      text = "Tap to add by name and open chat",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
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

  if (showAddDialog) {
    AddFriendNameOnlyDialog(
      onDismiss = { showAddDialog = false },
      onConfirm = { name ->
        onAddFriend(name, "", uiState.selectedClass, uiState.selectedSubject, null)
        showAddDialog = false
      },
    )
  }
}

@Composable
private fun FriendRowCard(
  friend: FriendEntity,
  lastMessage: ChatMessageEntity?,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("friend_card_${friend.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      FriendAvatar(
        name = friend.name,
        avatarUriString = friend.avatarUriString,
        sizeDp = 50,
      )

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = friend.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = ElectricBlue.copy(alpha = 0.10f),
          ) {
            Text(
              text = friend.studentClass,
              style = MonoTagStyle,
              color = ElectricBlue,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = ThinkRed.copy(alpha = 0.10f),
          ) {
            Text(
              text = friend.subject,
              style = MonoTagStyle,
              color = ThinkRed,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }

        Text(
          text = when {
            lastMessage != null && !lastMessage.imageUriString.isNullOrBlank() && lastMessage.text.isBlank() ->
              "Shared a photo"
            lastMessage != null -> lastMessage.text
            friend.handleOrEmail.isNotBlank() -> friend.handleOrEmail
            else -> "Tap to start chatting"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription = "Remove friend",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun DiscoverPersonCard(
  person: FriendEntity,
  onAddClick: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("discover_person_${person.name}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      FriendAvatar(
        name = person.name,
        avatarUriString = person.avatarUriString,
        sizeDp = 46,
      )

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = person.name,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = ElectricBlue.copy(alpha = 0.10f),
          ) {
            Text(
              text = person.studentClass,
              style = MonoTagStyle,
              color = ElectricBlue,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = ThinkRed.copy(alpha = 0.10f),
          ) {
            Text(
              text = person.subject,
              style = MonoTagStyle,
              color = ThinkRed,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
      }

      Button(
        onClick = onAddClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = ElectricBlue,
          contentColor = PureWhite,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = Modifier.testTag("add_discovered_${person.name}"),
      ) {
        Icon(
          imageVector = Icons.Filled.PersonAdd,
          contentDescription = "Add ${person.name}",
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text("Add", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun FriendChatView(
  friend: FriendEntity,
  messages: List<ChatMessageEntity>,
  draft: String,
  selectedImageUri: Uri?,
  replyToMessage: ChatMessageEntity?,
  onBack: () -> Unit,
  onDraftChange: (String) -> Unit,
  onImageSelected: (Uri?) -> Unit,
  onReplyToMessage: (ChatMessageEntity?) -> Unit,
  onSend: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val listState = rememberLazyListState()
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) onImageSelected(uri)
  }

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.size - 1)
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 720.dp)
        .fillMaxSize(),
    ) {
      // Chat Top Bar
      Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 1.dp,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back to friends",
            )
          }
          FriendAvatar(
            name = friend.name,
            avatarUriString = friend.avatarUriString,
            sizeDp = 42,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = friend.name,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "${friend.studentClass} · ${friend.subject}",
              style = MaterialTheme.typography.bodySmall,
              color = ElectricBlue,
            )
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // Messages List
      if (messages.isEmpty()) {
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Start chatting with ${friend.name}",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Share study photos, notes, or reply to any message.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(items = messages, key = { it.id }) { msg ->
            ChatBubbleRow(
              message = msg,
              onReply = { onReplyToMessage(msg) },
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // Reply Preview & Selected Photo Bar
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.background)
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AnimatedVisibility(visible = replyToMessage != null) {
          replyToMessage?.let { target ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = ThinkRed.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, ThinkRed.copy(alpha = 0.3f)),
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
                    text = "Replying to message",
                    style = MonoTagStyle,
                    color = ThinkRed,
                  )
                  Text(
                    text = target.text.ifBlank { "Photo attachment" },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(onClick = { onReplyToMessage(null) }) {
                  Icon(Icons.Filled.Close, contentDescription = "Cancel reply", modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }

        AnimatedVisibility(visible = selectedImageUri != null) {
          selectedImageUri?.let { uri ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              AsyncImage(
                model = uri,
                contentDescription = "Photo to share",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(52.dp)
                  .clip(RoundedCornerShape(10.dp)),
              )
              Text(
                text = "Photo ready to send",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricBlue,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = { onImageSelected(null) }) {
                Icon(Icons.Filled.Close, contentDescription = "Remove photo")
              }
            }
          }
        }

        // Chat Input Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IconButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            modifier = Modifier.testTag("chat_attach_photo_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.AddPhotoAlternate,
              contentDescription = "Share photo in chat",
              tint = ElectricBlue,
            )
          }

          OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            placeholder = { Text("Message ${friend.name}…") },
            maxLines = 4,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("chat_message_input"),
          )

          Button(
            onClick = onSend,
            enabled = draft.isNotBlank() || selectedImageUri != null,
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = ElectricBlue,
              contentColor = PureWhite,
            ),
            modifier = Modifier
              .size(48.dp)
              .testTag("chat_send_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send message",
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChatBubbleRow(
  message: ChatMessageEntity,
  onReply: () -> Unit,
) {
  val isMe = message.senderIsMe
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
    verticalAlignment = Alignment.Bottom,
  ) {
    if (isMe) {
      IconButton(
        onClick = onReply,
        modifier = Modifier.testTag("reply_msg_${message.id}"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Reply,
          contentDescription = "Reply to message",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    Surface(
      shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isMe) 18.dp else 4.dp,
        bottomEnd = if (isMe) 4.dp else 18.dp,
      ),
      color = if (isMe) ElectricBlue else MaterialTheme.colorScheme.surfaceVariant,
      modifier = Modifier.widthIn(max = 300.dp),
    ) {
      Column(
        modifier = Modifier.padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (!message.replyToPreview.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isMe) Color.White.copy(alpha = 0.16f) else ThinkRed.copy(alpha = 0.10f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .width(3.dp)
                  .height(22.dp)
                  .clip(RoundedCornerShape(99.dp))
                  .background(if (isMe) PureWhite else ThinkRed),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = message.replyToPreview,
                style = MaterialTheme.typography.bodySmall,
                color = if (isMe) PureWhite.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (!message.imageUriString.isNullOrBlank()) {
          AsyncImage(
            model = Uri.parse(message.imageUriString),
            contentDescription = "Shared chat photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(170.dp)
              .clip(RoundedCornerShape(12.dp)),
          )
        }

        if (message.text.isNotBlank()) {
          Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isMe) PureWhite else MaterialTheme.colorScheme.onBackground,
          )
        }

        Text(
          text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.createdAt)),
          style = MaterialTheme.typography.labelSmall,
          color = if (isMe) PureWhite.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.align(Alignment.End),
        )
      }
    }

    if (!isMe) {
      IconButton(
        onClick = onReply,
        modifier = Modifier.testTag("reply_msg_${message.id}"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Reply,
          contentDescription = "Reply to message",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
fun FriendAvatar(
  name: String,
  avatarUriString: String?,
  sizeDp: Int,
  modifier: Modifier = Modifier,
) {
  if (!avatarUriString.isNullOrBlank()) {
    AsyncImage(
      model = Uri.parse(avatarUriString),
      contentDescription = "$name photo",
      contentScale = ContentScale.Crop,
      modifier = modifier
        .size(sizeDp.dp)
        .clip(CircleShape)
        .background(ElectricBlue.copy(alpha = 0.12f)),
    )
  } else {
    val initials = name.trim()
      .split(" ")
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercase() }
      .ifEmpty { "F" }
    Box(
      modifier = modifier
        .size(sizeDp.dp)
        .clip(CircleShape)
        .background(ElectricBlue.copy(alpha = 0.12f)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = initials,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = ElectricBlue,
      )
    }
  }
}

@Composable
private fun AddFriendNameOnlyDialog(
  onDismiss: () -> Unit,
  onConfirm: (name: String) -> Unit,
) {
  var name by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Friend") },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Friend's Name") },
        placeholder = { Text("Enter name…") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(
          onDone = {
            if (name.isNotBlank()) onConfirm(name)
          },
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("add_friend_name_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(name) },
        enabled = name.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
        modifier = Modifier.testTag("confirm_add_friend_button"),
      ) {
        Text("Add")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AnswerRewriteMode
import com.example.data.AnswerEntity
import com.example.ui.LibraryFilter
import com.example.ui.MainUiState
import com.example.ui.components.AnswerCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PureWhite

@Composable
fun LibraryScreen(
  uiState: MainUiState,
  onSearchQueryChange: (String) -> Unit,
  onSelectFilter: (LibraryFilter) -> Unit,
  onToggleBookmark: (Long) -> Unit,
  onDeleteAnswer: (Long) -> Unit,
  onReplyClick: (AnswerEntity) -> Unit,
  onRewriteClick: (Long, AnswerRewriteMode) -> Unit,
  onFollowUpClick: (String) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val filtered = uiState.filteredAnswers

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 720.dp)
        .fillMaxSize(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Answer Library",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )

        OutlinedTextField(
          value = uiState.searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text(stringResource(R.string.search_library)) },
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(Icons.Filled.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(LibraryFilter.entries) { filter ->
            FilterChip(
              selected = uiState.selectedFilter == filter,
              onClick = { onSelectFilter(filter) },
              label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = ElectricBlue,
                selectedLabelColor = PureWhite,
              ),
            )
          }
        }
      }

      if (filtered.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Bookmarks,
              contentDescription = null,
              tint = ElectricBlue,
              modifier = Modifier.size(44.dp),
            )
            Text(
              text = if (uiState.answers.isEmpty()) "No saved history yet" else "No matching answers",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = if (uiState.answers.isEmpty()) {
                "Questions you ask in Answer Home are automatically archived here."
              } else {
                "Try clearing your search or switching provider filters."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          items(items = filtered, key = { it.id }) { item ->
            AnswerCard(
              item = item,
              isRewriting = uiState.rewritingAnswerId == item.id,
              onToggleBookmark = onToggleBookmark,
              onDelete = onDeleteAnswer,
              onReplyClick = onReplyClick,
              onRewriteClick = onRewriteClick,
              onFollowUpClick = onFollowUpClick,
              onCopied = onShowMessage,
            )
          }
        }
      }
    }
  }
}

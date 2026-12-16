package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.MainUiState
import com.example.ui.theme.MonoTagStyle
import com.example.ui.theme.ReadyGreen

@Composable
fun AuthScreen(
  uiState: MainUiState,
  ageVerified18Plus: Boolean,
  onAgeVerifiedChange: (Boolean) -> Unit,
  onGoogleSignIn: () -> Unit,
  onEmailSignIn: (email: String, password: String) -> Unit,
  onEmailSignUp: (email: String, password: String, fullName: String) -> Unit,
  onContinueAsGuest: () -> Unit,
  onRefreshGoogleReady: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isSignUpTab by rememberSaveable { mutableStateOf(false) }
  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var fullName by rememberSaveable { mutableStateOf("") }
  var showPassword by rememberSaveable { mutableStateOf(false) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 560.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Hero Banner
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(220.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_answer_hero_1797440395771),
          contentDescription = "Answer Home editorial prism artwork",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color.Black.copy(alpha = 0.15f),
                  MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                  MaterialTheme.colorScheme.background,
                ),
              ),
            ),
        )
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(horizontal = 20.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "FAST AI + FRIENDS + SUPABASE",
                style = MonoTagStyle,
                color = MaterialTheme.colorScheme.tertiary,
              )
            }
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_book_tick_art_1797443661169),
              contentDescription = "Answer Home open book logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp)),
            )
            Text(
              text = stringResource(R.string.auth_title),
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          Text(
            text = stringResource(R.string.auth_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 18+ Verification Gate (Mirrors ageVerified18Plus check in Supabase bundle)
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onAgeVerifiedChange(!ageVerified18Plus) }
            .testTag("age_gate_checkbox"),
          shape = RoundedCornerShape(16.dp),
          color = if (ageVerified18Plus) {
            ReadyGreen.copy(alpha = 0.10f)
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
          },
          border = BorderStroke(
            width = 1.dp,
            color = if (ageVerified18Plus) ReadyGreen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline,
          ),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = ageVerified18Plus,
              onCheckedChange = onAgeVerifiedChange,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.age_gate_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Required before creating or verifying a session.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Feedback / Error Banner
        if (!uiState.authMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (uiState.authIsError) {
              MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
            } else {
              ReadyGreen.copy(alpha = 0.14f)
            },
            border = BorderStroke(
              1.dp,
              if (uiState.authIsError) MaterialTheme.colorScheme.error else ReadyGreen,
            ),
          ) {
            Text(
              text = uiState.authMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            )
          }
        }

        // Supabase Status Indicator
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (uiState.supabaseConfigured) ReadyGreen else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = if (uiState.supabaseConfigured) {
                  if (uiState.googleReadyState.googleEnabled) {
                    "Cloud Sign-In & Google OAuth ready"
                  } else {
                    uiState.googleReadyState.reason ?: "Cloud Sign-In connected"
                  }
                } else {
                  uiState.googleReadyState.reason
                    ?: "Cloud sign-in is unavailable. Continue as Guest below."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (uiState.supabaseConfigured) {
              TextButton(onClick = onRefreshGoogleReady) {
                Text("Check", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }

        // Google OAuth Button
        Button(
          onClick = onGoogleSignIn,
          enabled = !uiState.isAuthBusy && uiState.supabaseConfigured && uiState.googleReadyState.googleEnabled,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("google_signin_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        ) {
          if (uiState.isAuthBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Text(
              text = stringResource(R.string.continue_google),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
          Text(
            text = "OR WITH EMAIL",
            style = MonoTagStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        }

        // Sign In / Create Account segmented toggle
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = !isSignUpTab,
            onClick = { isSignUpTab = false },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          ) {
            Text(stringResource(R.string.sign_in_email))
          }
          SegmentedButton(
            selected = isSignUpTab,
            onClick = { isSignUpTab = true },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          ) {
            Text(stringResource(R.string.create_account))
          }
        }

        if (isSignUpTab) {
          OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Full Name") },
            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("Email address") },
          leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text("Password") },
          leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
          trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
              Icon(
                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (showPassword) "Hide password" else "Show password",
              )
            }
          },
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Button(
          onClick = {
            if (isSignUpTab) {
              onEmailSignUp(email, password, fullName)
            } else {
              onEmailSignIn(email, password)
            }
          },
          enabled = !uiState.isAuthBusy && uiState.supabaseConfigured,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("email_signin_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
          ),
        ) {
          Text(
            text = if (isSignUpTab) stringResource(R.string.create_account) else stringResource(R.string.sign_in_email),
            style = MaterialTheme.typography.labelLarge,
          )
        }

        // Guest Explorer Access
        OutlinedButton(
          onClick = onContinueAsGuest,
          enabled = !uiState.isAuthBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("guest_continue_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(
            text = stringResource(R.string.continue_guest),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
  primary = ElectricBlue,
  onPrimary = PureWhite,
  primaryContainer = SkyBlueSoft,
  onPrimaryContainer = DeepBlue,
  secondary = ElectricBlue,
  onSecondary = PureWhite,
  secondaryContainer = SkyBlueSoft,
  onSecondaryContainer = DeepBlue,
  tertiary = ThinkRed,
  onTertiary = PureWhite,
  tertiaryContainer = RoseTint,
  onTertiaryContainer = CrimsonDeep,
  background = PureWhite,
  onBackground = InkDark,
  surface = SnowCanvas,
  onSurface = InkDark,
  surfaceVariant = CoolMist,
  onSurfaceVariant = InkMuted,
  outline = SoftBorder,
  error = CrimsonDeep,
  onError = PureWhite,
)

private val DarkColorScheme = darkColorScheme(
  primary = BlueGlow,
  onPrimary = Color(0xFF001A41),
  primaryContainer = Color(0xFF1E3A8A),
  onPrimaryContainer = SkyBlueSoft,
  secondary = BlueGlow,
  onSecondary = Color(0xFF001A41),
  secondaryContainer = Color(0xFF1E3A8A),
  onSecondaryContainer = SkyBlueSoft,
  tertiary = ThinkRed,
  onTertiary = PureWhite,
  tertiaryContainer = Color(0xFF7F1D1D),
  onTertiaryContainer = RoseTint,
  background = SlateMidnight,
  onBackground = PureWhite,
  surface = SlateSurface,
  onSurface = PureWhite,
  surfaceVariant = SlateSurfaceElevated,
  onSurfaceVariant = Color(0xFFCBD5E1),
  outline = SlateOutline,
  error = ThinkRed,
  onError = PureWhite,
)

@Composable
fun AnswerHomeTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AnswerHomeTypography,
    content = content,
  )
}

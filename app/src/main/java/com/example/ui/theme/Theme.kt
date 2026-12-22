package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
  primary = BrandPrimary,
  onPrimary = Color.White,
  primaryContainer = BrandPrimaryContainer,
  onPrimaryContainer = BrandPrimary,
  secondary = VacationColor,
  onSecondary = Color.White,
  secondaryContainer = VacationTint,
  onSecondaryContainer = VacationColor,
  tertiary = OvertimeColor,
  onTertiary = Color.White,
  background = CanvasLight,
  onBackground = InkPrimary,
  surface = SurfaceLight,
  onSurface = InkPrimary,
  surfaceVariant = SurfaceVariantLight,
  onSurfaceVariant = InkSecondary,
  outline = BorderLight,
  outlineVariant = Color(0xFFEDF2F7),
  error = SickColor,
  onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
  primary = Color(0xFF8AB4E8),
  onPrimary = Color(0xFF0E2038),
  primaryContainer = Color(0xFF1F3858),
  onPrimaryContainer = Color(0xFFD6E4F7),
  secondary = VacationColor,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFF1B344D),
  onSecondaryContainer = Color(0xFF9AC5F0),
  tertiary = OvertimeColor,
  onTertiary = Color.White,
  background = CanvasDark,
  onBackground = InkPrimaryDark,
  surface = SurfaceDark,
  onSurface = InkPrimaryDark,
  surfaceVariant = SurfaceVariantDark,
  onSurfaceVariant = InkSecondaryDark,
  outline = BorderDark,
  outlineVariant = Color(0xFF233044),
  error = Color(0xFFEF6C6C),
  onError = Color.White,
)

val WorkLedgerShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun WorkLedgerTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = WorkLedgerShapes,
    content = content,
  )
}

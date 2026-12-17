package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LedgerlyLightColorScheme =
  lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = SageSecondary,
    onSecondary = OnSageSecondary,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = TerracottaTertiary,
    onTertiary = OnTerracottaTertiary,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = WarmIvoryBackground,
    onBackground = InkOnBackground,
    surface = CrispSurface,
    onSurface = InkOnBackground,
    surfaceVariant = WarmOatSurfaceVariant,
    onSurfaceVariant = MutedCharcoal,
    surfaceContainerLowest = CrispSurface,
    surfaceContainerLow = WarmOatContainerLow,
    surfaceContainer = WarmOatContainer,
    surfaceContainerHigh = WarmOatContainerHigh,
    outline = SubtleOutline,
    outlineVariant = WarmOatSurfaceVariant,
    error = OverBudgetCoral,
  )

private val LedgerlyDarkColorScheme =
  darkColorScheme(
    primary = MintDarkPrimary,
    onPrimary = OnMintDarkPrimary,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = OnEmeraldDarkContainer,
    secondary = SageDarkSecondary,
    onSecondary = OnSageDarkSecondary,
    secondaryContainer = SageDarkContainer,
    onSecondaryContainer = OnSageDarkContainer,
    tertiary = CoralDarkTertiary,
    onTertiary = OnCoralDarkTertiary,
    tertiaryContainer = TerracottaDarkContainer,
    onTertiaryContainer = OnTerracottaDarkContainer,
    background = ObsidianPineBackground,
    onBackground = InkLightOnDark,
    surface = PineSurface,
    onSurface = InkLightOnDark,
    surfaceVariant = PineContainer,
    onSurfaceVariant = MutedLightOnDark,
    surfaceContainerLowest = ObsidianPineBackground,
    surfaceContainerLow = PineContainerLow,
    surfaceContainer = PineContainer,
    surfaceContainerHigh = PineContainerHigh,
    outline = PineOutline,
    outlineVariant = PineContainerHigh,
    error = CoralDarkTertiary,
  )

val LedgerlyShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun LedgerlyTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> LedgerlyDarkColorScheme
      else -> LedgerlyLightColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = LedgerlyTypography,
    shapes = LedgerlyShapes,
    content = content,
  )
}

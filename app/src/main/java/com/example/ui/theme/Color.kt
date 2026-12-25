package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Brand Core — Petrol Teal & Mint Cyan (matches Notification Saver logo)
val BrandPetrol = Color(0xFF094658)
val BrandPetrolDeep = Color(0xFF062C38)
val BrandPetrolLight = Color(0xFF14647B)
val BrandMint = Color(0xFF4FD1C5)
val BrandMintSoft = Color(0xFF8BE8DF)
val BrandMintDark = Color(0xFF007A78)

// Light Theme Surfaces & Content
val LightPrimary = Color(0xFF09576B)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFCDEEF4)
val LightOnPrimaryContainer = Color(0xFF002D38)

val LightSecondary = Color(0xFF006D6B)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFC8F3EE)
val LightOnSecondaryContainer = Color(0xFF002F2E)

val LightTertiary = Color(0xFF3E6374)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFD5E9F3)
val LightOnTertiaryContainer = Color(0xFF0D2D3A)

val LightBackground = Color(0xFFF2F8F9)
val LightOnBackground = Color(0xFF0D2026)
val LightSurface = Color(0xFFF2F8F9)
val LightOnSurface = Color(0xFF0D2026)
val LightSurfaceVariant = Color(0xFFDAE6EA)
val LightOnSurfaceVariant = Color(0xFF41565D)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFEAF3F5)
val LightSurfaceContainer = Color(0xFFE3EEF1)
val LightSurfaceContainerHigh = Color(0xFFDBE7EB)
val LightSurfaceContainerHighest = Color(0xFFD3E1E6)
val LightOutline = Color(0xFF6B8188)
val LightOutlineVariant = Color(0xFFBECFD4)

// Dark Theme Surfaces & Content
val DarkPrimary = Color(0xFF64D8E2)
val DarkOnPrimary = Color(0xFF00353D)
val DarkPrimaryContainer = Color(0xFF0B4E61)
val DarkOnPrimaryContainer = Color(0xFFC4F1F6)

val DarkSecondary = Color(0xFF5CE1D6)
val DarkOnSecondary = Color(0xFF003734)
val DarkSecondaryContainer = Color(0xFF0A4F4B)
val DarkOnSecondaryContainer = Color(0xFFBDF7F1)

val DarkTertiary = Color(0xFF9ACCE2)
val DarkOnTertiary = Color(0xFF0A3343)
val DarkTertiaryContainer = Color(0xFF214A5C)
val DarkOnTertiaryContainer = Color(0xFFCBE9F7)

val DarkBackground = Color(0xFF071A21)
val DarkOnBackground = Color(0xFFE0F0F4)
val DarkSurface = Color(0xFF071A21)
val DarkOnSurface = Color(0xFFE0F0F4)
val DarkSurfaceVariant = Color(0xFF1E3942)
val DarkOnSurfaceVariant = Color(0xFFA6C0C8)
val DarkSurfaceContainerLowest = Color(0xFF041319)
val DarkSurfaceContainerLow = Color(0xFF0D242C)
val DarkSurfaceContainer = Color(0xFF112C35)
val DarkSurfaceContainerHigh = Color(0xFF17353F)
val DarkSurfaceContainerHighest = Color(0xFF1E3F4A)
val DarkOutline = Color(0xFF58757E)
val DarkOutlineVariant = Color(0xFF274752)

// Semantic Status
val StatusSuccessLight = Color(0xFF0D8A65)
val StatusSuccessDark = Color(0xFF4BE3B0)
val StatusWarningLight = Color(0xFFC26A00)
val StatusWarningDark = Color(0xFFFFB74D)
val StatusDangerLight = Color(0xFFBA1A1A)
val StatusDangerDark = Color(0xFFFFB4AB)
val StarGold = Color(0xFFF5A623)

@androidx.compose.runtime.Composable
fun isDarkBackground(): Boolean {
    return androidx.compose.material3.MaterialTheme.colorScheme.background.let {
        (0.299f * it.red + 0.587f * it.green + 0.114f * it.blue) < 0.5f
    }
}

@androidx.compose.runtime.Composable
fun elevatedCardColor(): Color {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    return if (isDarkBackground()) scheme.surfaceContainer else scheme.surfaceContainerLowest
}

@androidx.compose.runtime.Composable
fun subtleCardBorder(): androidx.compose.foundation.BorderStroke {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val alpha = if (isDarkBackground()) 0.36f else 0.24f
    return androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = alpha))
}

@androidx.compose.runtime.Composable
fun statusSuccessColor(): Color = if (isDarkBackground()) StatusSuccessDark else StatusSuccessLight

@androidx.compose.runtime.Composable
fun statusWarningColor(): Color = if (isDarkBackground()) StatusWarningDark else StatusWarningLight

@androidx.compose.runtime.Composable
fun statusDangerColor(): Color = if (isDarkBackground()) StatusDangerDark else StatusDangerLight

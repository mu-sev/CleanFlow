package com.cleanflow.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal object CleanFlowPalette {
    val Night = Color(0xFF090D1D)
    val Panel = Color(0xFF151C34)
    val Purple = Color(0xFF9B7BFF)
    val Cyan = Color(0xFF59D7E8)
    val Muted = Color(0xFF9CA8C7)
    val White = Color(0xFFF7F8FF)
    val Border = Color(0xFF293453)
    val Error = Color(0xFFFF8F9B)
}
internal val Night = CleanFlowPalette.Night
internal val Panel = CleanFlowPalette.Panel
internal val Purple = CleanFlowPalette.Purple
internal val Cyan = CleanFlowPalette.Cyan
internal val Muted = CleanFlowPalette.Muted
internal val AppsNight = Night
internal val AppsPanel = Panel
internal val AppsPurple = Purple
internal val AppsMuted = Muted
internal val FileNight = Night
internal val FilePanel = Panel
internal val FilePurple = Purple
internal val FileMuted = Muted
internal val DuplicateNight = Night
internal val DuplicatePanel = Panel
internal val DuplicatePurple = Purple
internal val DuplicateMuted = Muted
internal val HiddenNight = Night
internal val HiddenPanel = Panel
internal val HiddenPurple = Purple
internal val HiddenMuted = Muted
internal val PrivacyNight = Night
internal val PrivacyPanel = Panel
internal val PrivacyPurple = Purple
internal val PrivacyMuted = Muted
internal val SettingsNight = Night
internal val SettingsPanel = Panel
internal val SettingsPurple = Purple
internal val SettingsMuted = Muted
internal val SmartNight = Night
internal val SmartPanel = Panel
internal val SmartPurple = Purple
internal val SmartCyan = Cyan
internal val SmartMuted = Muted
internal val CleanerNight = Night
internal val CleanerPanel = Panel
internal val CleanerPurple = Purple
internal val CleanerMuted = Muted
internal val TrashNight = Night
internal val TrashPanel = Panel
internal val TrashPurple = Purple
internal val TrashMuted = Muted

@Composable
fun CleanFlowTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = CleanFlowPalette.Purple, onPrimary = CleanFlowPalette.Night,
        primaryContainer = Color(0xFF34275F), onPrimaryContainer = Color(0xFFE8DEFF),
        secondary = CleanFlowPalette.Cyan, onSecondary = CleanFlowPalette.Night,
        secondaryContainer = Color(0xFF123C4A), onSecondaryContainer = Color(0xFFD5F9FF),
        tertiary = Color(0xFFFFC36E), onTertiary = CleanFlowPalette.Night,
        background = CleanFlowPalette.Night, onBackground = CleanFlowPalette.White,
        surface = CleanFlowPalette.Panel, onSurface = CleanFlowPalette.White,
        surfaceVariant = Color(0xFF202944), onSurfaceVariant = CleanFlowPalette.Muted,
        outline = CleanFlowPalette.Border, outlineVariant = Color(0xFF35415F),
        error = CleanFlowPalette.Error, onError = Color(0xFF3B0710),
        errorContainer = Color(0xFF5A1725), onErrorContainer = Color(0xFFFFD9DE),
        inverseSurface = CleanFlowPalette.White, inverseOnSurface = CleanFlowPalette.Night,
        inversePrimary = Color(0xFF6046B2), scrim = Color(0x99000000)
    )
    MaterialTheme(colorScheme = colors, content = content)
}

package com.bilo.vactive.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bilo.vactive.core.ui.format.VenueDateFormat
import com.bilo.vactive.core.ui.format.rememberDateNames

private val VActiveColorScheme =
    lightColorScheme(
        primary = VirginRed,
        onPrimary = Color.White,
        primaryContainer = VirginRedContainer,
        onPrimaryContainer = OnVirginRedContainer,
        secondary = VirginRedDark,
        onSecondary = Color.White,
        secondaryContainer = VirginRedContainer,
        onSecondaryContainer = OnVirginRedContainer,
        background = Paper,
        onBackground = Ink,
        surface = Paper,
        onSurface = Ink,
        surfaceVariant = PaperMuted,
        onSurfaceVariant = InkMuted,
        surfaceContainer = Paper,
        surfaceContainerLow = PaperMuted,
        surfaceContainerHigh = PaperMuted,
        outline = Outline,
        outlineVariant = Outline,
    )

private val VActiveShapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
    )

/** Brand colours Material 3 has no slot for. Read them through [VActiveTheme.statusColors]. */
@Immutable
data class StatusColors(
    val successContainer: Color = SuccessContainer,
    val onSuccessContainer: Color = OnSuccessContainer,
    val warningContainer: Color = WarningContainer,
    val onWarningContainer: Color = OnWarningContainer,
)

private val LocalStatusColors = staticCompositionLocalOf { StatusColors() }

private val LocalVenueDateFormat =
    staticCompositionLocalOf<VenueDateFormat> { error("No VenueDateFormat: wrap the content in VActiveTheme") }

/**
 * Virgin Active look: white surfaces, red primary, light grey cards. Light only;
 * dark mode is out of scope (docs/3-ASSIGNMENT.md section 5).
 */
@Composable
fun VActiveTheme(content: @Composable () -> Unit) {
    val dateFormat = rememberDateNames().let { names -> remember(names) { VenueDateFormat(names) } }
    CompositionLocalProvider(LocalStatusColors provides StatusColors(), LocalVenueDateFormat provides dateFormat) {
        MaterialTheme(
            colorScheme = VActiveColorScheme,
            shapes = VActiveShapes,
            content = content,
        )
    }
}

/** Accessors for theme values outside [MaterialTheme]. */
object VActiveTheme {
    val statusColors: StatusColors
        @Composable get() = LocalStatusColors.current

    /** Formats every date and time on screen, with names from the string resources. */
    val dateFormat: VenueDateFormat
        @Composable get() = LocalVenueDateFormat.current
}

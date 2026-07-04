package com.example.animetracker.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.animetracker.data.AnimeStatus

// --- Brand palette: indigo (primary) + coral (secondary) + teal (tertiary) ---
// Replaces the unmodified Material template purple.

// Light scheme
val IndigoPrimaryLight = Color(0xFF5B4FE8)
val OnIndigoPrimaryLight = Color(0xFFFFFFFF)
val IndigoPrimaryContainerLight = Color(0xFFE4E0FF)
val OnIndigoPrimaryContainerLight = Color(0xFF1A0F63)

val CoralSecondaryLight = Color(0xFFE94F70)
val OnCoralSecondaryLight = Color(0xFFFFFFFF)
val CoralSecondaryContainerLight = Color(0xFFFFE0E8)
val OnCoralSecondaryContainerLight = Color(0xFF5C1830)

val TealTertiaryLight = Color(0xFF00897B)
val OnTealTertiaryLight = Color(0xFFFFFFFF)

val BackgroundLight = Color(0xFFFAF9FF)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFEDEAF6)
val OnSurfaceLight = Color(0xFF1C1B22)
val OnSurfaceVariantLight = Color(0xFF49454F)
val ErrorLight = Color(0xFFBA1A1A)

// Dark scheme
val IndigoPrimaryDark = Color(0xFFC3BEFF)
val OnIndigoPrimaryDark = Color(0xFF2A1E80)
val IndigoPrimaryContainerDark = Color(0xFF433AA0)
val OnIndigoPrimaryContainerDark = Color(0xFFE4E0FF)

val CoralSecondaryDark = Color(0xFFFFB1C1)
val OnCoralSecondaryDark = Color(0xFF5C1830)
val CoralSecondaryContainerDark = Color(0xFF7A2C45)
val OnCoralSecondaryContainerDark = Color(0xFFFFE0E8)

val TealTertiaryDark = Color(0xFF4DD8D3)
val OnTealTertiaryDark = Color(0xFF00332F)

val BackgroundDark = Color(0xFF141318)
val SurfaceDark = Color(0xFF1D1B22)
val SurfaceVariantDark = Color(0xFF49454F)
val OnSurfaceDark = Color(0xFFE6E1E9)
val OnSurfaceVariantDark = Color(0xFFCAC4D0)
val ErrorDark = Color(0xFFFFB4AB)

// --- Status accent colors, used for the status badge on each card ---
// Distinct hues per status so the list is scannable at a glance, instead of
// every badge being the same secondaryContainer color.
data class StatusColor(val container: Color, val onContainer: Color)

fun statusColorFor(status: AnimeStatus, darkTheme: Boolean): StatusColor = when (status) {
    AnimeStatus.WATCHING -> if (darkTheme) {
        StatusColor(Color(0xFF3D5A2E), Color(0xFFC5E8AE))
    } else {
        StatusColor(Color(0xFFDCF0CB), Color(0xFF2B4A1D))
    }
    AnimeStatus.COMPLETED -> if (darkTheme) {
        StatusColor(Color(0xFF1F4E4A), Color(0xFFA6F0E8))
    } else {
        StatusColor(Color(0xFFCFF0EA), Color(0xFF0F3A36))
    }
    AnimeStatus.PLAN_TO_WATCH -> if (darkTheme) {
        StatusColor(Color(0xFF4A3B1F), Color(0xFFF0D9A6))
    } else {
        StatusColor(Color(0xFFF3E4C4), Color(0xFF4A3B1F))
    }
}

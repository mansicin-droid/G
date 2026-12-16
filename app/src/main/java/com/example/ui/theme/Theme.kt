package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.model.HeroAvatar

private fun heroLightColorScheme(hero: HeroAvatar) = lightColorScheme(
    primary = if (hero == HeroAvatar.YUSUF) YusufOrange else SalihaPink,
    onPrimary = Color.White,
    primaryContainer = if (hero == HeroAvatar.YUSUF) YusufOrangeSoft else SalihaPinkSoft,
    onPrimaryContainer = if (hero == HeroAvatar.YUSUF) YusufNavy else SalihaPurple,
    secondary = if (hero == HeroAvatar.YUSUF) YusufNavy else SalihaPurple,
    onSecondary = Color.White,
    secondaryContainer = SoftCloudSurface,
    onSecondaryContainer = DeepSlate,
    tertiary = SunnyGold,
    onTertiary = DeepSlate,
    background = WarmCream,
    onBackground = DeepSlate,
    surface = Color.White,
    onSurface = DeepSlate,
    surfaceVariant = SoftCloudSurface,
    onSurfaceVariant = Color(0xFF475569),
    error = BrickRed,
    onError = Color.White
)

@Composable
fun YusufSalihaTheme(
    selectedHero: HeroAvatar = HeroAvatar.YUSUF,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = heroLightColorScheme(selectedHero),
        typography = AppTypography,
        content = content
    )
}

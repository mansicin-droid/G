package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LevelCatalog
import com.example.model.HeroAvatar
import com.example.model.PlayerProgress
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBlueLight
import com.example.ui.theme.SunnyGold

@Composable
fun CharacterSelectScreen(
    selectedHero: HeroAvatar,
    selectedLevel: Int,
    progress: PlayerProgress,
    isMuted: Boolean,
    onSelectHero: (HeroAvatar) -> Unit,
    onSelectLevel: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onStartGame: () -> Unit
) {
    val bgTop by animateColorAsState(
        targetValue = if (selectedHero == HeroAvatar.YUSUF) SkyBlue else Color(0xFF4A148C),
        label = "bgTop"
    )
    val bgBottom by animateColorAsState(
        targetValue = if (selectedHero == HeroAvatar.YUSUF) SkyBlueLight else Color(0xFFF48FB1),
        label = "bgBottom"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom, Color(0xFFE8F5E9))))
            .drawBehind {
                // Decorative sunny clouds & hills in background
                drawCircle(
                    color = Color.White.copy(alpha = 0.22f),
                    radius = size.width * 0.24f,
                    center = Offset(size.width * 0.14f, size.height * 0.14f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = size.width * 0.28f,
                    center = Offset(size.width * 0.88f, size.height * 0.20f)
                )
                drawCircle(
                    color = MeadowGreen.copy(alpha = 0.25f),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.25f, size.height * 1.02f)
                )
                drawCircle(
                    color = MeadowGreen.copy(alpha = 0.30f),
                    radius = size.width * 0.50f,
                    center = Offset(size.width * 0.85f, size.height * 1.04f)
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = maxWidth > maxHeight

            if (isLandscape) {
                // Viewport-fitted two-pane Landscape Menu with comfortable breathing room
                Column(
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .heightIn(max = 460.dp)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Compact Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatBadge(
                                icon = Icons.Filled.EmojiEvents,
                                tint = SunnyGold,
                                text = "${progress.bestScore}"
                            )
                            StatBadge(
                                icon = Icons.Filled.MonetizationOn,
                                tint = SunnyGold,
                                text = "${progress.totalCoins}"
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            shadowElevation = 4.dp,
                            border = BorderStroke(2.dp, SunnyGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SkyBlueDark
                                )
                                Icon(Icons.Filled.Star, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(16.dp))
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.9f),
                            shadowElevation = 4.dp
                        ) {
                            IconButton(
                                onClick = onToggleMute,
                                modifier = Modifier.testTag("btn_sound_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.sound_toggle),
                                    tint = SkyBlueDark
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Pane: Yusuf & Saliha Photo Cards side by side, sized cleanly within height
                        Row(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeroCard(
                                hero = HeroAvatar.YUSUF,
                                isSelected = selectedHero == HeroAvatar.YUSUF,
                                onClick = { onSelectHero(HeroAvatar.YUSUF) },
                                compact = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("hero_card_yusuf")
                            )
                            HeroCard(
                                hero = HeroAvatar.SALIHA,
                                isSelected = selectedHero == HeroAvatar.SALIHA,
                                onClick = { onSelectHero(HeroAvatar.SALIHA) },
                                compact = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("hero_card_saliha")
                            )
                        }

                        // Right Pane: Choose hint + Level Selector + Play CTA
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(R.string.choose_hero),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.choose_hero_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.94f),
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = stringResource(R.string.select_level),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SkyBlueDark
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LevelCatalog.levels.forEach { lvl ->
                                            val unlocked = lvl.number <= progress.highestUnlockedLevel
                                            val active = lvl.number == selectedLevel
                                            LevelSelectPill(
                                                levelNumber = lvl.number,
                                                levelName = stringResource(lvl.nameResId),
                                                unlocked = unlocked,
                                                selected = active,
                                                accentColor = selectedHero.primaryColor,
                                                onClick = { if (unlocked) onSelectLevel(lvl.number) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("level_chip_${lvl.number}")
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = onStartGame,
                                shape = RoundedCornerShape(22.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = selectedHero.primaryColor,
                                    contentColor = Color.White
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("play_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${stringResource(selectedHero.nameResId)} ile ${stringResource(R.string.play_now)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Bar with Stats & Sound Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatBadge(
                                icon = Icons.Filled.EmojiEvents,
                                tint = SunnyGold,
                                text = "${progress.bestScore}"
                            )
                            StatBadge(
                                icon = Icons.Filled.MonetizationOn,
                                tint = SunnyGold,
                                text = "${progress.totalCoins}"
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.9f),
                            shadowElevation = 4.dp
                        ) {
                            IconButton(
                                onClick = onToggleMute,
                                modifier = Modifier.testTag("btn_sound_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.sound_toggle),
                                    tint = SkyBlueDark
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Game Logo Title
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        shadowElevation = 6.dp,
                        border = BorderStroke(3.dp, SunnyGold)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(24.dp))
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = SkyBlueDark
                                )
                                Icon(Icons.Filled.Star, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(24.dp))
                            }
                            Text(
                                text = stringResource(R.string.game_subtitle),
                                style = MaterialTheme.typography.titleMedium,
                                color = selectedHero.primaryColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = stringResource(R.string.choose_hero),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.choose_hero_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Hero Selection Cards (Yusuf & Saliha using their real photos!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroCard(
                            hero = HeroAvatar.YUSUF,
                            isSelected = selectedHero == HeroAvatar.YUSUF,
                            onClick = { onSelectHero(HeroAvatar.YUSUF) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_card_yusuf")
                        )
                        HeroCard(
                            hero = HeroAvatar.SALIHA,
                            isSelected = selectedHero == HeroAvatar.SALIHA,
                            onClick = { onSelectHero(HeroAvatar.SALIHA) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_card_saliha")
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Level Selector Strip (same 3D worlds for both Yusuf and Saliha)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.select_level),
                                style = MaterialTheme.typography.titleLarge,
                                color = SkyBlueDark
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LevelCatalog.levels.forEach { lvl ->
                                    val unlocked = lvl.number <= progress.highestUnlockedLevel
                                    val active = lvl.number == selectedLevel
                                    LevelSelectPill(
                                        levelNumber = lvl.number,
                                        levelName = stringResource(lvl.nameResId),
                                        unlocked = unlocked,
                                        selected = active,
                                        accentColor = selectedHero.primaryColor,
                                        onClick = { if (unlocked) onSelectLevel(lvl.number) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("level_chip_${lvl.number}")
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Big Play CTA Button
                    Button(
                        onClick = onStartGame,
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = selectedHero.primaryColor,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 360.dp)
                            .testTag("play_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(selectedHero.nameResId)} ile ${stringResource(R.string.play_now)}",
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun HeroCard(
    hero: HeroAvatar,
    isSelected: Boolean,
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.02f else 0.98f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "heroScale"
    )

    Card(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color.White else Color.White.copy(alpha = 0.88f)
        ),
        border = BorderStroke(
            width = if (isSelected) 3.5.dp else 1.5.dp,
            color = if (isSelected) hero.primaryColor else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 8.dp else 3.dp)
    ) {
        Column(
            modifier = Modifier
                .then(if (compact) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(if (compact) 7.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = if (compact) {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(hero.softBgColor)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.95f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(hero.softBgColor)
                }
            ) {
                Image(
                    painter = painterResource(id = hero.cardDrawableResId),
                    contentDescription = stringResource(hero.contentDescResId),
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, if (hero == HeroAvatar.SALIHA) -0.28f else -0.10f),
                    modifier = Modifier.fillMaxSize()
                )
                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = hero.primaryColor,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(3.dp).size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 4.dp else 10.dp))

            Text(
                text = stringResource(hero.nameResId),
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = hero.primaryColor,
                maxLines = 1
            )
            Text(
                text = stringResource(hero.titleResId),
                style = MaterialTheme.typography.labelSmall,
                color = hero.secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(hero.descResId),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LevelSelectPill(
    levelNumber: Int,
    levelName: String,
    unlocked: Boolean,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = unlocked, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = when {
            !unlocked -> Color(0xFFE2E8F0)
            selected -> accentColor
            else -> Color(0xFFF1F5F9)
        },
        border = if (selected) null else BorderStroke(1.dp, Color(0xFFCBD5E1))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!unlocked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.level_label, levelNumber),
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        !unlocked -> Color(0xFF64748B)
                        selected -> Color.White
                        else -> SkyBlueDark
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = levelName,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    !unlocked -> Color(0xFF94A3B8)
                    selected -> Color.White.copy(alpha = 0.92f)
                    else -> Color(0xFF475569)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.92f),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = SkyBlueDark
            )
        }
    }
}

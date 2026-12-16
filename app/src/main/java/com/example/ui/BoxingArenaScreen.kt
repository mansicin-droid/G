package com.example.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomFaceStore
import com.example.game3d.BoxingGLViewport
import com.example.game3d.BoxingSimulation
import com.example.model.BoxingDamageText
import com.example.model.BoxingHudState
import com.example.model.BoxingPhase
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import com.example.ui.theme.BrickRed
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SunnyGold
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun BoxingArenaScreen(
    simulation: BoxingSimulation,
    localHero: HeroAvatar,
    localCostume: HeroCostume,
    yusufFaceVersion: Int,
    salihaFaceVersion: Int,
    hud: BoxingHudState,
    onHudTick: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onPunch: () -> Unit,
    onUppercut: () -> Unit,
    onBlockHeld: (Boolean) -> Unit,
    onDodge: () -> Unit,
    onCycleCostume: () -> Unit,
    onToggleMute: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRematch: () -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler {
        if (hud.phase == BoxingPhase.FIGHTING) {
            onPause()
        } else {
            onExitToMenu()
        }
    }

    val localFaceVer = if (localHero == HeroAvatar.YUSUF) yusufFaceVersion else salihaFaceVersion
    val oppFaceVer = if (hud.opponentHero == HeroAvatar.YUSUF) yusufFaceVersion else salihaFaceVersion

    Box(modifier = Modifier.fillMaxSize()) {
        BoxingGLViewport(
            simulation = simulation,
            yusufFaceVersion = yusufFaceVersion,
            salihaFaceVersion = salihaFaceVersion,
            onHudTick = onHudTick,
            modifier = Modifier.fillMaxSize()
        )

        // Floating Live Hit Damage Popups over the 3D Arena
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight
            hud.popups.forEach { popup ->
                val xDp = w * (0.5f + popup.offsetXFraction)
                val riseDp = h * 0.36f - (popup.age * 72f).dp
                val alpha = (1f - popup.age * 1.05f).coerceIn(0f, 1f)
                DamagePopupPill(
                    popup = popup,
                    modifier = Modifier
                        .offset(x = xDp - 54.dp, y = riseDp)
                        .alpha(alpha)
                )
            }
        }

        // HUD & Combat Controls inside safe window insets
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Fighter Bars + Timer + LAN indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FighterHealthCard(
                    hero = localHero,
                    faceVersion = localFaceVer,
                    hp = hud.playerHp,
                    maxHp = hud.maxHp,
                    stamina = hud.playerStamina,
                    comboCount = hud.playerCombo,
                    alignEnd = false,
                    modifier = Modifier.weight(1f)
                )

                // Center Timer & Quick Actions
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0F172A).copy(alpha = 0.88f),
                        border = BorderStroke(2.dp, SunnyGold),
                        shadowElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${hud.roundTimeSec}s",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = SunnyGold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (hud.isLanMatch) {
                                    Icon(Icons.Filled.Lan, contentDescription = null, tint = MeadowGreen, modifier = Modifier.size(12.dp))
                                }
                                Text(
                                    text = stringResource(if (hud.isLanMatch) R.string.boxing_lan_connected else R.string.boxing_bot_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.90f)
                        ) {
                            IconButton(
                                onClick = onCycleCostume,
                                modifier = Modifier.testTag("btn_boxing_costume")
                            ) {
                                Icon(Icons.Filled.Checkroom, contentDescription = stringResource(R.string.switch_costume), tint = localCostume.badgeColor)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.90f)
                        ) {
                            IconButton(
                                onClick = onToggleMute,
                                modifier = Modifier.testTag("btn_boxing_mute")
                            ) {
                                Icon(
                                    imageVector = if (hud.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.sound_toggle),
                                    tint = SkyBlueDark
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.90f)
                        ) {
                            IconButton(
                                onClick = onPause,
                                modifier = Modifier.testTag("btn_boxing_pause")
                            ) {
                                Icon(Icons.Filled.Pause, contentDescription = stringResource(R.string.cd_pause), tint = DeepSlate)
                            }
                        }
                    }
                }

                FighterHealthCard(
                    hero = hud.opponentHero,
                    faceVersion = oppFaceVer,
                    hp = hud.opponentHp,
                    maxHp = hud.maxHp,
                    stamina = hud.opponentStamina,
                    comboCount = 0,
                    alignEnd = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // Bottom Combat Controls: Left 2D Ring Joystick + Right Boxing Action Pad
            if (hud.phase == BoxingPhase.FIGHTING) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    BoxingMoveJoystick(
                        accentColor = localHero.primaryColor,
                        onAxisChanged = onMove,
                        modifier = Modifier.testTag("boxing_joystick")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            HoldBoxingActionButton(
                                label = stringResource(R.string.boxing_block),
                                icon = Icons.Filled.Shield,
                                color = Color(0xFF0284C7),
                                sizeDp = 62,
                                onHoldChange = onBlockHeld,
                                modifier = Modifier.testTag("btn_boxing_block")
                            )
                            TapBoxingActionButton(
                                label = stringResource(R.string.boxing_dodge),
                                icon = Icons.Filled.DirectionsRun,
                                color = MeadowGreen,
                                sizeDp = 62,
                                onClick = onDodge,
                                modifier = Modifier.testTag("btn_boxing_dodge")
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            TapBoxingActionButton(
                                label = stringResource(R.string.boxing_uppercut),
                                icon = Icons.Filled.Bolt,
                                color = Color(0xFFF59E0B),
                                sizeDp = 68,
                                onClick = onUppercut,
                                modifier = Modifier.testTag("btn_boxing_uppercut")
                            )
                            TapBoxingActionButton(
                                label = stringResource(R.string.boxing_punch),
                                icon = Icons.Filled.SportsMma,
                                color = BrickRed,
                                sizeDp = 78,
                                onClick = onPunch,
                                modifier = Modifier.testTag("btn_boxing_punch")
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Pause / KO / Match End Overlay
        AnimatedVisibility(
            visible = hud.phase != BoxingPhase.FIGHTING,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            BoxingResultOverlay(
                phase = hud.phase,
                localHero = localHero,
                localFaceVersion = localFaceVer,
                onResume = onResume,
                onRematch = onRematch,
                onExitToMenu = onExitToMenu
            )
        }
    }
}

@Composable
private fun DamagePopupPill(
    popup: BoxingDamageText,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        popup.isCritical -> Color(0xFFDC2626)
        popup.isBlocked -> Color(0xFF0284C7)
        else -> Color(0xFFF59E0B)
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(2.dp, Color.White),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Text(
            text = popup.text,
            style = if (popup.isCritical) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun FighterHealthCard(
    hero: HeroAvatar,
    faceVersion: Int,
    hp: Int,
    maxHp: Int,
    stamina: Float,
    comboCount: Int,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    val hpFrac = (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val hpColor = when {
        hpFrac > 0.55f -> MeadowGreen
        hpFrac > 0.28f -> Color(0xFFF59E0B)
        else -> BrickRed
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.92f),
        border = BorderStroke(2.dp, hero.primaryColor),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!alignEnd) {
                BoxerFaceThumb(
                    hero = hero,
                    faceVersion = faceVersion,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(2.dp, hero.primaryColor, CircleShape)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(hero.nameResId),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = hero.primaryColor
                    )
                    Text(
                        text = if (comboCount >= 2) "${comboCount}x KOMBO • $hp HP" else "$hp / $maxHp",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DeepSlate
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { hpFrac },
                    color = hpColor,
                    trackColor = Color(0xFFE2E8F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp))
                )
                Spacer(modifier = Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { stamina.coerceIn(0f, 1f) },
                    color = Color(0xFF0EA5E9),
                    trackColor = Color(0xFFE2E8F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            if (alignEnd) {
                BoxerFaceThumb(
                    hero = hero,
                    faceVersion = faceVersion,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(2.dp, hero.primaryColor, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun BoxingMoveJoystick(
    accentColor: Color,
    onAxisChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }
    val desc = stringResource(R.string.cd_joystick)

    val maxTravelPx = with(density) { 36.dp.toPx() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(126.dp)
            .semantics { contentDescription = desc }
            .pointerInput(maxTravelPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f
                    isActive = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                    fun updateKnob(pos: Offset) {
                        val dx = pos.x - centerX
                        val dy = pos.y - centerY
                        val dist = hypot(dx, dy)
                        val clamped = if (dist > maxTravelPx && dist > 0.001f) {
                            Offset(dx * (maxTravelPx / dist), dy * (maxTravelPx / dist))
                        } else {
                            Offset(dx, dy)
                        }
                        knobOffset = clamped
                        onAxisChanged(
                            (clamped.x / maxTravelPx).coerceIn(-1f, 1f),
                            (clamped.y / maxTravelPx).coerceIn(-1f, 1f)
                        )
                    }

                    updateKnob(down.position)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        updateKnob(change.position)
                        change.consume()
                    }

                    isActive = false
                    knobOffset = Offset.Zero
                    onAxisChanged(0f, 0f)
                }
            }
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = if (isActive) 0.42f else 0.28f),
            border = BorderStroke(3.dp, if (isActive) accentColor else Color.White.copy(alpha = 0.85f)),
            shadowElevation = 6.dp,
            modifier = Modifier.size(118.dp)
        ) {}

        Surface(
            shape = CircleShape,
            color = if (isActive) accentColor else Color.White.copy(alpha = 0.94f),
            border = BorderStroke(3.dp, if (isActive) Color.White else SkyBlueDark),
            shadowElevation = if (isActive) 4.dp else 10.dp,
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(54.dp)
        ) {}
    }
}

@Composable
private fun TapBoxingActionButton(
    label: String,
    icon: ImageVector,
    color: Color,
    sizeDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = CircleShape,
        color = color,
        border = BorderStroke(2.5.dp, Color.White),
        shadowElevation = 8.dp,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.40f).dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HoldBoxingActionButton(
    label: String,
    icon: ImageVector,
    color: Color,
    sizeDp: Int,
    onHoldChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = CircleShape,
        color = if (pressed) color else color.copy(alpha = 0.86f),
        border = BorderStroke(2.5.dp, if (pressed) SunnyGold else Color.White),
        shadowElevation = if (pressed) 2.dp else 8.dp,
        modifier = modifier
            .size(sizeDp.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onHoldChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onHoldChange(false)
                }
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.40f).dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BoxingResultOverlay(
    phase: BoxingPhase,
    localHero: HeroAvatar,
    localFaceVersion: Int,
    onResume: () -> Unit,
    onRematch: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val isVictory = phase == BoxingPhase.KO_WIN || phase == BoxingPhase.TIME_WIN
    val titleRes = when (phase) {
        BoxingPhase.PAUSED -> R.string.pause_title
        BoxingPhase.KO_WIN -> R.string.boxing_ko_win
        BoxingPhase.KO_LOSS -> R.string.boxing_ko_loss
        BoxingPhase.TIME_WIN -> R.string.boxing_time_win
        BoxingPhase.TIME_LOSS -> R.string.boxing_time_loss
        BoxingPhase.FIGHTING -> R.string.pause_title
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.White.copy(alpha = 0.97f),
        border = BorderStroke(3.dp, if (isVictory) SunnyGold else localHero.primaryColor),
        shadowElevation = 16.dp,
        modifier = Modifier
            .padding(20.dp)
            .widthIn(max = 360.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BoxerFaceThumb(
                hero = localHero,
                faceVersion = localFaceVersion,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .border(3.dp, if (isVictory) SunnyGold else localHero.primaryColor, CircleShape)
            )

            if (isVictory) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(30.dp))
            }

            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SkyBlueDark,
                textAlign = TextAlign.Center
            )

            if (phase == BoxingPhase.PAUSED) {
                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.resume_game))
                }
            }

            Button(
                onClick = onRematch,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = localHero.primaryColor),
                contentPadding = PaddingValues(vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_boxing_rematch")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.boxing_rematch))
            }

            OutlinedButton(
                onClick = onExitToMenu,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_boxing_exit")
            ) {
                Icon(Icons.Filled.Home, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.back_to_menu))
            }
        }
    }
}

@Composable
private fun BoxerFaceThumb(
    hero: HeroAvatar,
    faceVersion: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customBitmap = remember(hero, faceVersion) {
        if (faceVersion > 0 && CustomFaceStore.hasCustomFace(context, hero)) {
            BitmapFactory.decodeFile(CustomFaceStore.cardFile(context, hero).absolutePath)?.asImageBitmap()
        } else null
    }
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = stringResource(hero.contentDescResId),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = hero.faceDrawableResId),
            contentDescription = stringResource(hero.contentDescResId),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomFaceStore
import com.example.game3d.GameSimulation
import com.example.game3d.Mario3DViewport
import com.example.model.GameHudState
import com.example.model.GamePhase
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import com.example.ui.theme.BrickRed
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SunnyGold
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GamePlayScreen(
    simulation: GameSimulation,
    selectedHero: HeroAvatar,
    selectedCostume: HeroCostume,
    yusufFaceVersion: Int,
    salihaFaceVersion: Int,
    hud: GameHudState,
    onHudTick: () -> Unit,
    onMoveAxisChanged: (Float) -> Unit,
    onJumpChanged: (Boolean) -> Unit,
    onSwitchHero: () -> Unit,
    onCycleCostume: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleCamera: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onBackToMenu: () -> Unit
) {
    BackHandler {
        if (hud.phase == GamePhase.PLAYING) {
            onPause()
        } else {
            onBackToMenu()
        }
    }

    val activeFaceVersion = if (selectedHero == HeroAvatar.YUSUF) yusufFaceVersion else salihaFaceVersion

    Box(modifier = Modifier.fillMaxSize()) {
        // Real-time 3D OpenGL World
        Mario3DViewport(
            simulation = simulation,
            selectedHero = selectedHero,
            selectedCostume = selectedCostume,
            yusufFaceVersion = yusufFaceVersion,
            salihaFaceVersion = salihaFaceVersion,
            cameraMode = hud.cameraMode,
            onHudTick = onHudTick,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD + Bottom Multi-Touch Joystick & Jump Control inside safe area
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            TopHudBar(
                selectedHero = selectedHero,
                selectedCostume = selectedCostume,
                activeFaceVersion = activeFaceVersion,
                hud = hud,
                onSwitchHero = onSwitchHero,
                onCycleCostume = onCycleCostume,
                onToggleMute = onToggleMute,
                onToggleCamera = onToggleCamera,
                onPause = onPause
            )

            // Bottom Game Controls (only active while playing)
            if (hud.phase == GamePhase.PLAYING) {
                GameControlsOverlay(
                    heroColor = selectedHero.primaryColor,
                    onMoveAxisChanged = onMoveAxisChanged,
                    onJumpChanged = onJumpChanged
                )
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Pause / Level Complete / Game Over Dialog Overlays
        AnimatedVisibility(
            visible = hud.phase != GamePhase.PLAYING,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            GamePhaseOverlay(
                selectedHero = selectedHero,
                selectedCostume = selectedCostume,
                activeFaceVersion = activeFaceVersion,
                hud = hud,
                onSwitchHero = onSwitchHero,
                onCycleCostume = onCycleCostume,
                onResume = onResume,
                onRestart = onRestart,
                onNextLevel = onNextLevel,
                onBackToMenu = onBackToMenu
            )
        }
    }
}

@Composable
private fun HeroThumbImage(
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

@Composable
private fun TopHudBar(
    selectedHero: HeroAvatar,
    selectedCostume: HeroCostume,
    activeFaceVersion: Int,
    hud: GameHudState,
    onSwitchHero: () -> Unit,
    onCycleCostume: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleCamera: () -> Unit,
    onPause: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 560.dp

        if (isWide) {
            // Single sleek Landscape HUD Bar leaving maximum open 3D view
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroSwitchChip(
                    selectedHero = selectedHero,
                    faceVersion = activeFaceVersion,
                    onSwitchHero = onSwitchHero
                )

                CostumeSwitchChip(
                    selectedCostume = selectedCostume,
                    onCycleCostume = onCycleCostume
                )

                StatsPill(hud = hud)

                LevelProgressPill(
                    selectedHero = selectedHero,
                    hud = hud,
                    modifier = Modifier.weight(1f)
                )

                HudActionButtons(
                    hud = hud,
                    onToggleCamera = onToggleCamera,
                    onToggleMute = onToggleMute,
                    onPause = onPause
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeroSwitchChip(
                            selectedHero = selectedHero,
                            faceVersion = activeFaceVersion,
                            onSwitchHero = onSwitchHero
                        )
                        CostumeSwitchChip(
                            selectedCostume = selectedCostume,
                            onCycleCostume = onCycleCostume
                        )
                    }
                    StatsPill(hud = hud)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LevelProgressPill(
                        selectedHero = selectedHero,
                        hud = hud,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    HudActionButtons(
                        hud = hud,
                        onToggleCamera = onToggleCamera,
                        onToggleMute = onToggleMute,
                        onPause = onPause
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSwitchChip(
    selectedHero: HeroAvatar,
    faceVersion: Int,
    onSwitchHero: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.92f),
        border = BorderStroke(2.dp, selectedHero.primaryColor),
        shadowElevation = 6.dp,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onSwitchHero)
            .testTag("btn_switch_hero")
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeroThumbImage(
                hero = selectedHero,
                faceVersion = faceVersion,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(2.dp, selectedHero.primaryColor, CircleShape)
            )
            Column {
                Text(
                    text = stringResource(selectedHero.nameResId),
                    style = MaterialTheme.typography.labelLarge,
                    color = selectedHero.primaryColor,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = DeepSlate,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.switch_hero),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF475569),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CostumeSwitchChip(
    selectedCostume: HeroCostume,
    onCycleCostume: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.92f),
        border = BorderStroke(2.dp, selectedCostume.badgeColor),
        shadowElevation = 5.dp,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onCycleCostume)
            .testTag("btn_switch_costume")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Checkroom,
                contentDescription = stringResource(R.string.switch_costume),
                tint = selectedCostume.badgeColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(selectedCostume.shortNameResId),
                style = MaterialTheme.typography.labelLarge,
                color = DeepSlate,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatsPill(hud: GameHudState) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.92f),
        shadowElevation = 5.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (i in 1..3) {
                    Icon(
                        imageVector = if (i <= hud.lives) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        tint = if (i <= hud.lives) BrickRed else Color(0xFFCBD5E1),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MonetizationOn,
                    contentDescription = null,
                    tint = SunnyGold,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "${hud.coinsCollected}",
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepSlate
                )
            }

            Text(
                text = "${hud.score}",
                style = MaterialTheme.typography.titleMedium,
                color = SkyBlueDark,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LevelProgressPill(
    selectedHero: HeroAvatar,
    hud: GameHudState,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.88f),
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.level_label, hud.levelNumber)}: ${stringResource(hud.levelNameResId)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (hud.hasStarPower) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${hud.starTimeLeftSec}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = selectedHero.primaryColor
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { hud.progress },
                color = selectedHero.primaryColor,
                trackColor = Color(0xFFE2E8F0),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun HudActionButtons(
    hud: GameHudState,
    onToggleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onPause: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.92f),
            shadowElevation = 4.dp,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onToggleCamera)
                .testTag("btn_camera_toggle")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = stringResource(R.string.camera_3d_mode),
                    tint = SkyBlueDark,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = hud.cameraMode.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepSlate,
                    maxLines = 1
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.90f),
            shadowElevation = 4.dp
        ) {
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("btn_sound_toggle")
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
            color = Color.White.copy(alpha = 0.90f),
            shadowElevation = 4.dp
        ) {
            IconButton(
                onClick = onPause,
                modifier = Modifier.testTag("btn_pause")
            ) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = stringResource(R.string.cd_pause),
                    tint = DeepSlate
                )
            }
        }
    }
}

@Composable
private fun GameControlsOverlay(
    heroColor: Color,
    onMoveAxisChanged: (Float) -> Unit,
    onJumpChanged: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        VirtualJoystick(
            heroColor = heroColor,
            onAxisXChanged = onMoveAxisChanged,
            modifier = Modifier.testTag("joystick_move")
        )

        HoldableGamePadButton(
            icon = Icons.Filled.ArrowUpward,
            contentDesc = stringResource(R.string.cd_jump),
            accentColor = heroColor,
            sizeDp = 86,
            onPressChange = onJumpChanged,
            modifier = Modifier.testTag("btn_jump")
        )
    }
}

@Composable
private fun VirtualJoystick(
    heroColor: Color,
    onAxisXChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }
    val joystickDesc = stringResource(R.string.cd_joystick)

    val maxTravelDp = 36.dp
    val maxTravelPx = with(density) { maxTravelDp.toPx() }
    val normX = (knobOffset.x / maxTravelPx).coerceIn(-1f, 1f)
    val moving = isActive && abs(normX) > 0.1f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(128.dp)
            .semantics { contentDescription = joystickDesc }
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
                        onAxisXChanged((clamped.x / maxTravelPx).coerceIn(-1f, 1f))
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
                    onAxisXChanged(0f)
                }
            }
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = if (isActive) 0.42f else 0.30f),
            border = BorderStroke(
                width = 3.dp,
                color = if (moving) heroColor else Color.White.copy(alpha = 0.85f)
            ),
            shadowElevation = 6.dp,
            modifier = Modifier.size(120.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = if (normX < -0.15f) heroColor else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .size(20.dp)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (normX > 0.15f) heroColor else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(20.dp)
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = if (isActive) heroColor else Color.White.copy(alpha = 0.94f),
            border = BorderStroke(3.dp, if (isActive) Color.White else SkyBlueDark.copy(alpha = 0.75f)),
            shadowElevation = if (isActive) 4.dp else 10.dp,
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) Color.White.copy(alpha = 0.35f)
                            else heroColor.copy(alpha = 0.25f)
                        )
                )
            }
        }
    }
}

@Composable
private fun HoldableGamePadButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    accentColor: Color,
    sizeDp: Int,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Surface(
        shape = CircleShape,
        color = if (pressed) accentColor else Color.White.copy(alpha = 0.86f),
        border = BorderStroke(3.dp, if (pressed) Color.White else accentColor.copy(alpha = 0.85f)),
        shadowElevation = if (pressed) 2.dp else 8.dp,
        modifier = modifier
            .size(sizeDp.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPressChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChange(false)
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (pressed) Color.White else accentColor,
                modifier = Modifier.size((sizeDp * 0.48f).dp)
            )
        }
    }
}

@Composable
private fun GamePhaseOverlay(
    selectedHero: HeroAvatar,
    selectedCostume: HeroCostume,
    activeFaceVersion: Int,
    hud: GameHudState,
    onSwitchHero: () -> Unit,
    onCycleCostume: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onBackToMenu: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.97f),
        shadowElevation = 16.dp,
        border = BorderStroke(3.dp, selectedHero.primaryColor),
        modifier = Modifier
            .padding(20.dp)
            .widthIn(max = 390.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HeroThumbImage(
                hero = selectedHero,
                faceVersion = activeFaceVersion,
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .border(3.dp, selectedHero.primaryColor, CircleShape)
            )

            Spacer(modifier = Modifier.height(8.dp))

            val title = when (hud.phase) {
                GamePhase.PAUSED -> stringResource(R.string.pause_title)
                GamePhase.LEVEL_COMPLETE -> stringResource(R.string.level_complete)
                GamePhase.ALL_COMPLETE -> stringResource(R.string.all_levels_complete)
                GamePhase.GAME_OVER -> stringResource(R.string.game_over)
                GamePhase.PLAYING -> ""
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = SkyBlueDark,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(18.dp))
                    Text(text = "${hud.score}", style = MaterialTheme.typography.titleMedium, color = DeepSlate)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(18.dp))
                    Text(text = "${hud.coinsCollected}", style = MaterialTheme.typography.titleMedium, color = DeepSlate)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (hud.phase) {
                GamePhase.PAUSED -> {
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_resume")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.resume_game), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSwitchHero,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = selectedHero.primaryColor, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (selectedHero == HeroAvatar.YUSUF) "Saliha" else "Yusuf",
                                color = selectedHero.primaryColor,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onCycleCostume,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Checkroom, contentDescription = null, tint = selectedCostume.badgeColor, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(selectedCostume.shortNameResId),
                                color = selectedCostume.badgeColor,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onRestart,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_restart")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.restart_level), style = MaterialTheme.typography.labelLarge)
                    }
                }

                GamePhase.LEVEL_COMPLETE -> {
                    Button(
                        onClick = onNextLevel,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_next_level")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.next_level), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onRestart,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_restart")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.restart_level), style = MaterialTheme.typography.labelLarge)
                    }
                }

                GamePhase.ALL_COMPLETE, GamePhase.GAME_OVER -> {
                    Button(
                        onClick = onRestart,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = selectedHero.primaryColor),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_restart")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.try_again), style = MaterialTheme.typography.labelLarge)
                    }
                }

                GamePhase.PLAYING -> Unit
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onBackToMenu,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_back_menu")
            ) {
                Icon(Icons.Filled.Home, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.back_to_menu), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

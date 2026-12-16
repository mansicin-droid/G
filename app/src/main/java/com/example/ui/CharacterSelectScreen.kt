package com.example.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.CustomFaceStore
import com.example.data.LevelCatalog
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import com.example.model.PlayerProgress
import com.example.model.UpdateStatus
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBlueLight
import com.example.ui.theme.SunnyGold

@Composable
fun CharacterSelectScreen(
    selectedHero: HeroAvatar,
    selectedCostume: HeroCostume,
    selectedLevel: Int,
    progress: PlayerProgress,
    isMuted: Boolean,
    isProcessingFace: Boolean,
    faceStatusMessage: String?,
    updateStatus: UpdateStatus,
    showUpdateDialog: Boolean,
    onSelectHero: (HeroAvatar) -> Unit,
    onSelectCostume: (HeroCostume) -> Unit,
    onSelectLevel: (Int) -> Unit,
    onImportFacePhoto: (HeroAvatar, Uri) -> Unit,
    onResetCustomFace: (HeroAvatar) -> Unit,
    onDismissFaceStatus: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onCloseUpdateDialog: () -> Unit,
    onCheckUpdate: (String) -> Unit,
    onStartGame: () -> Unit,
    onOpenBoxing: () -> Unit
) {
    var pickerTargetHero by remember { mutableStateOf(selectedHero) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportFacePhoto(pickerTargetHero, uri)
        }
    }

    val launchGalleryPicker: (HeroAvatar) -> Unit = { hero ->
        pickerTargetHero = hero
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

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
                .padding(horizontal = 16.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = maxWidth > maxHeight

            if (isLandscape) {
                // Viewport-fitted two-pane Landscape Menu
                Column(
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .heightIn(max = 460.dp)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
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

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UpdateIconButton(
                                hasUpdate = updateStatus is UpdateStatus.UpdateAvailable,
                                onClick = onOpenUpdateDialog
                            )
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
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Pane: Yusuf & Saliha Photo Cards with Gallery Face Cropper button
                        Row(
                            modifier = Modifier
                                .weight(1.02f)
                                .fillMaxHeight()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeroCard(
                                hero = HeroAvatar.YUSUF,
                                isSelected = selectedHero == HeroAvatar.YUSUF,
                                customFaceVersion = progress.yusufCustomFaceVersion,
                                onClick = { onSelectHero(HeroAvatar.YUSUF) },
                                onPickPhoto = { launchGalleryPicker(HeroAvatar.YUSUF) },
                                onResetPhoto = { onResetCustomFace(HeroAvatar.YUSUF) },
                                compact = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("hero_card_yusuf")
                            )
                            HeroCard(
                                hero = HeroAvatar.SALIHA,
                                isSelected = selectedHero == HeroAvatar.SALIHA,
                                customFaceVersion = progress.salihaCustomFaceVersion,
                                onClick = { onSelectHero(HeroAvatar.SALIHA) },
                                onPickPhoto = { launchGalleryPicker(HeroAvatar.SALIHA) },
                                onResetPhoto = { onResetCustomFace(HeroAvatar.SALIHA) },
                                compact = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("hero_card_saliha")
                            )
                        }

                        // Right Pane: Costume Picker + Level Selector + Play CTA
                        Column(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                        ) {
                            CostumeSelectorCard(
                                selectedCostume = selectedCostume,
                                onSelectCostume = onSelectCostume,
                                compact = true
                            )

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.94f),
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = stringResource(R.string.select_level),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SkyBlueDark
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onStartGame,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = selectedHero.primaryColor,
                                        contentColor = Color.White
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = 48.dp)
                                        .testTag("play_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${stringResource(selectedHero.nameResId)} • ${stringResource(R.string.play_now)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = onOpenBoxing,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFDC2626),
                                        contentColor = Color.White
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_boxing_mode")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SportsMma,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.boxing_mode_cta),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UpdateIconButton(
                                hasUpdate = updateStatus is UpdateStatus.UpdateAvailable,
                                onClick = onOpenUpdateDialog
                            )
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
                    }

                    Spacer(modifier = Modifier.height(12.dp))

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

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroCard(
                            hero = HeroAvatar.YUSUF,
                            isSelected = selectedHero == HeroAvatar.YUSUF,
                            customFaceVersion = progress.yusufCustomFaceVersion,
                            onClick = { onSelectHero(HeroAvatar.YUSUF) },
                            onPickPhoto = { launchGalleryPicker(HeroAvatar.YUSUF) },
                            onResetPhoto = { onResetCustomFace(HeroAvatar.YUSUF) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_card_yusuf")
                        )
                        HeroCard(
                            hero = HeroAvatar.SALIHA,
                            isSelected = selectedHero == HeroAvatar.SALIHA,
                            customFaceVersion = progress.salihaCustomFaceVersion,
                            onClick = { onSelectHero(HeroAvatar.SALIHA) },
                            onPickPhoto = { launchGalleryPicker(HeroAvatar.SALIHA) },
                            onResetPhoto = { onResetCustomFace(HeroAvatar.SALIHA) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_card_saliha")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    CostumeSelectorCard(
                        selectedCostume = selectedCostume,
                        onSelectCostume = onSelectCostume,
                        compact = false
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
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

                    Spacer(modifier = Modifier.height(16.dp))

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

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onOpenBoxing,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFDC2626),
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 360.dp)
                            .heightIn(min = 48.dp)
                            .testTag("btn_boxing_mode")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsMma,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.boxing_mode_cta),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // Processing overlay pill when ML Kit crops the face
        AnimatedVisibility(
            visible = isProcessingFace,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = DeepSlate.copy(alpha = 0.92f),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = SunnyGold,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.face_processing),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }

        // Face crop result banner
        AnimatedVisibility(
            visible = !isProcessingFace && faceStatusMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = DeepSlate.copy(alpha = 0.94f),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .clickable(onClick = onDismissFaceStatus)
            ) {
                Text(
                    text = faceStatusMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        if (showUpdateDialog) {
            UpdateSystemDialog(
                initialRepo = progress.updateRepoSlug,
                updateStatus = updateStatus,
                onCheckUpdate = onCheckUpdate,
                onDismiss = onCloseUpdateDialog
            )
        }
    }
}

@Composable
private fun UpdateIconButton(
    hasUpdate: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (hasUpdate) MeadowGreen else Color.White.copy(alpha = 0.9f),
        shadowElevation = 4.dp
    ) {
        Box {
            IconButton(
                onClick = onClick,
                modifier = Modifier.testTag("btn_check_update")
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = stringResource(R.string.update_button_cd),
                    tint = if (hasUpdate) Color.White else SkyBlueDark
                )
            }
            if (hasUpdate) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(SunnyGold)
                )
            }
        }
    }
}

@Composable
private fun UpdateSystemDialog(
    initialRepo: String,
    updateStatus: UpdateStatus,
    onCheckUpdate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var repoText by rememberSaveable(initialRepo) { mutableStateOf(initialRepo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = SkyBlueDark)
                Text(
                    text = stringResource(R.string.update_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.update_current_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.labelLarge,
                    color = DeepSlate
                )

                OutlinedTextField(
                    value = repoText,
                    onValueChange = { repoText = it },
                    label = { Text(stringResource(R.string.update_repo_label)) },
                    placeholder = { Text(stringResource(R.string.update_repo_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                when (updateStatus) {
                    UpdateStatus.Idle, UpdateStatus.NoRepoConfigured -> {
                        Text(
                            text = stringResource(R.string.update_need_repo),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF475569)
                        )
                    }
                    UpdateStatus.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = stringResource(R.string.update_checking),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    is UpdateStatus.UpToDate -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MeadowGreen.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.update_up_to_date),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF166534),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is UpdateStatus.UpdateAvailable -> {
                        val info = updateStatus.info
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(1.5.dp, SunnyGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.update_available_title, info.versionTag),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepSlate
                                )
                                if (info.changelog.isNotBlank()) {
                                    Text(
                                        text = info.changelog,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF334155),
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl))
                                        context.startActivity(intent)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_download_update")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.update_download_install))
                                }
                            }
                        }
                    }
                    is UpdateStatus.Error -> {
                        Text(
                            text = updateStatus.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDC2626)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCheckUpdate(repoText) },
                enabled = updateStatus !is UpdateStatus.Checking,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.update_check_now))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.update_close))
            }
        }
    )
}

@Composable
private fun HeroCard(
    hero: HeroAvatar,
    isSelected: Boolean,
    customFaceVersion: Int,
    onClick: () -> Unit,
    onPickPhoto: () -> Unit,
    onResetPhoto: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customBitmap = remember(hero, customFaceVersion) {
        if (customFaceVersion > 0 && CustomFaceStore.hasCustomFace(context, hero)) {
            BitmapFactory.decodeFile(CustomFaceStore.cardFile(context, hero).absolutePath)?.asImageBitmap()
        } else null
    }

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
                if (customBitmap != null) {
                    Image(
                        bitmap = customBitmap,
                        contentDescription = stringResource(hero.contentDescResId),
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = hero.cardDrawableResId),
                        contentDescription = stringResource(hero.contentDescResId),
                        contentScale = ContentScale.Crop,
                        alignment = BiasAlignment(0f, if (hero == HeroAvatar.SALIHA) -0.28f else -0.10f),
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (customFaceVersion > 0) {
                    IconButton(
                        onClick = onResetPhoto,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .testTag("btn_reset_face_${hero.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = DeepSlate.copy(alpha = 0.78f),
                            shadowElevation = 3.dp
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = stringResource(R.string.cd_reset_face_photo),
                                tint = Color.White,
                                modifier = Modifier.padding(5.dp).size(16.dp)
                            )
                        }
                    }
                }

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

                // Gallery Auto Face Cropper Trigger (>= 48.dp touch target)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.5.dp, hero.primaryColor),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onPickPhoto)
                        .testTag("btn_upload_face_${hero.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddAPhoto,
                            contentDescription = stringResource(R.string.cd_upload_face_photo),
                            tint = hero.primaryColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.upload_face_photo),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepSlate,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))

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
        }
    }
}

@Composable
private fun CostumeSelectorCard(
    selectedCostume: HeroCostume,
    onSelectCostume: (HeroCostume) -> Unit,
    compact: Boolean
) {
    Surface(
        shape = RoundedCornerShape(if (compact) 18.dp else 24.dp),
        color = Color.White.copy(alpha = 0.94f),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = if (compact) 7.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.select_costume),
                style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleLarge,
                color = SkyBlueDark
            )
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HeroCostume.entries.forEach { costume ->
                    val active = costume == selectedCostume
                    val icon: ImageVector = when (costume) {
                        HeroCostume.ORIGINAL -> Icons.Filled.Checkroom
                        HeroCostume.LABUBU -> Icons.Filled.Pets
                        HeroCostume.SPIDER -> Icons.Filled.BugReport
                        HeroCostume.IRON_ARMOR -> Icons.Filled.Shield
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectCostume(costume) }
                            .testTag("costume_chip_${costume.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) costume.badgeColor else Color(0xFFF1F5F9),
                        border = if (active) null else BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = stringResource(costume.fullNameResId),
                                tint = if (active) Color.White else costume.badgeColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(costume.shortNameResId),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else DeepSlate,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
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
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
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
                        modifier = Modifier.size(14.dp)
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
    icon: ImageVector,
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

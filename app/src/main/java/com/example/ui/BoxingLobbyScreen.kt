package com.example.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomFaceStore
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import com.example.network.DiscoveredLanRoom
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SunnyGold

@Composable
fun BoxingLobbyScreen(
    selectedHero: HeroAvatar,
    selectedCostume: HeroCostume,
    yusufFaceVersion: Int,
    salihaFaceVersion: Int,
    localIp: String,
    isHosting: Boolean,
    discoveredRooms: List<DiscoveredLanRoom>,
    lanError: String?,
    onSwitchHero: () -> Unit,
    onCycleCostume: () -> Unit,
    onStartBotMatch: () -> Unit,
    onHostLanRoom: () -> Unit,
    onCancelHosting: () -> Unit,
    onJoinLanRoom: (DiscoveredLanRoom) -> Unit,
    onJoinByIp: (String) -> Unit,
    onRefreshNetwork: () -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var manualIp by rememberSaveable { mutableStateOf("") }
    val faceVersion = if (selectedHero == HeroAvatar.YUSUF) yusufFaceVersion else salihaFaceVersion

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF312E81))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("btn_boxing_lobby_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_to_menu),
                                tint = Color.White
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.boxing_lobby_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.boxing_your_ip, localIp),
                            style = MaterialTheme.typography.labelMedium,
                            color = SunnyGold
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    IconButton(onClick = onRefreshNetwork) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Yenile",
                            tint = Color.White
                        )
                    }
                }
            }

            if (lanError != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF991B1B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDismissError)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lanError,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White)
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 560.dp

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Left Pane: Fighter & Match Actions
                        FighterSetupPane(
                            selectedHero = selectedHero,
                            selectedCostume = selectedCostume,
                            faceVersion = faceVersion,
                            isHosting = isHosting,
                            localIp = localIp,
                            onSwitchHero = onSwitchHero,
                            onCycleCostume = onCycleCostume,
                            onStartBotMatch = onStartBotMatch,
                            onHostLanRoom = onHostLanRoom,
                            onCancelHosting = onCancelHosting,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        // Right Pane: LAN Discovery + IP Connect
                        LanRoomsPane(
                            discoveredRooms = discoveredRooms,
                            manualIp = manualIp,
                            onManualIpChange = { manualIp = it },
                            onJoinRoom = onJoinLanRoom,
                            onJoinByIp = { onJoinByIp(manualIp) },
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FighterSetupPane(
                            selectedHero = selectedHero,
                            selectedCostume = selectedCostume,
                            faceVersion = faceVersion,
                            isHosting = isHosting,
                            localIp = localIp,
                            onSwitchHero = onSwitchHero,
                            onCycleCostume = onCycleCostume,
                            onStartBotMatch = onStartBotMatch,
                            onHostLanRoom = onHostLanRoom,
                            onCancelHosting = onCancelHosting,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LanRoomsPane(
                            discoveredRooms = discoveredRooms,
                            manualIp = manualIp,
                            onManualIpChange = { manualIp = it },
                            onJoinRoom = onJoinLanRoom,
                            onJoinByIp = { onJoinByIp(manualIp) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterSetupPane(
    selectedHero: HeroAvatar,
    selectedCostume: HeroCostume,
    faceVersion: Int,
    isHosting: Boolean,
    localIp: String,
    onSwitchHero: () -> Unit,
    onCycleCostume: () -> Unit,
    onStartBotMatch: () -> Unit,
    onHostLanRoom: () -> Unit,
    onCancelHosting: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Boxer identity strip with quick hero & costume swap
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LobbyHeroThumb(
                    hero = selectedHero,
                    faceVersion = faceVersion,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .border(3.dp, selectedHero.primaryColor, CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(selectedHero.nameResId),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = selectedHero.primaryColor
                    )
                    Text(
                        text = stringResource(selectedCostume.fullNameResId),
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepSlate
                    )
                }

                OutlinedButton(
                    onClick = onSwitchHero,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = onCycleCostume,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Checkroom, contentDescription = null, tint = selectedCostume.badgeColor, modifier = Modifier.size(18.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStartBotMatch,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = selectedHero.primaryColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("btn_boxing_vs_bot")
                ) {
                    Icon(Icons.Filled.SmartToy, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.boxing_vs_bot),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!isHosting) {
                    Button(
                        onClick = onHostLanRoom,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("btn_boxing_host_lan")
                    ) {
                        Icon(Icons.Filled.WifiTethering, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.boxing_host_lan),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFEF3C7),
                        border = BorderStroke(2.dp, SunnyGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                CircularProgressIndicator(
                                    color = SkyBlueDark,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.boxing_waiting_opponent),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepSlate
                                    )
                                    Text(
                                        text = "IP: $localIp",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SkyBlueDark
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onCancelHosting,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_boxing_cancel_host")
                            ) {
                                Text(stringResource(R.string.boxing_cancel))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanRoomsPane(
    discoveredRooms: List<DiscoveredLanRoom>,
    manualIp: String,
    onManualIpChange: (String) -> Unit,
    onJoinRoom: (DiscoveredLanRoom) -> Unit,
    onJoinByIp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Lan, contentDescription = null, tint = SkyBlueDark)
                Text(
                    text = stringResource(R.string.boxing_rooms_found),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SkyBlueDark
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (discoveredRooms.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsMma,
                                contentDescription = null,
                                tint = SkyBlueDark.copy(alpha = 0.5f),
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.boxing_no_rooms),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(discoveredRooms, key = { "${it.hostIp}:${it.port}" }) { room ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.5.dp, room.hostHero.primaryColor.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = room.roomName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepSlate
                                        )
                                        Text(
                                            text = "${stringResource(room.hostHero.nameResId)} • ${stringResource(room.hostCostume.shortNameResId)} (${room.hostIp})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                    Button(
                                        onClick = { onJoinRoom(room) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.boxing_join_lan))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Direct IP entry fallback for routers that block broadcast UDP
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = manualIp,
                    onValueChange = onManualIpChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.boxing_ip_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DeepSlate,
                        unfocusedTextColor = DeepSlate
                    ),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onJoinByIp,
                    enabled = manualIp.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBlueDark),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_boxing_connect_ip")
                ) {
                    Text(stringResource(R.string.boxing_connect_ip))
                }
            }
        }
    }
}

@Composable
private fun LobbyHeroThumb(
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

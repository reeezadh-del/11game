package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.UserPreferences
import com.example.game.data.ViceStrings
import com.example.game.engine.GameSimulation
import com.example.game.model.GameCatalog
import com.example.game.model.GameHudState
import com.example.game.render.ViceGLRenderer
import com.example.game.render.ViceGameSurface
import com.example.game.ui.components.AnalogJoystick
import com.example.game.ui.components.SpeedometerCluster
import com.example.game.ui.components.TouchPedalButton
import com.example.game.ui.components.ViceRadarMinimap
import com.example.game.ui.components.WantedStarsRow
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ViceCrimson
import com.example.ui.theme.ViceCyan
import com.example.ui.theme.ViceEmerald
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceMagenta
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceSurface

@Composable
fun GameplayScreen(
    renderer: ViceGLRenderer,
    simulation: GameSimulation,
    hud: GameHudState,
    prefs: UserPreferences,
    strings: ViceStrings,
    radioIndex: Int,
    isPaused: Boolean,
    onTogglePause: () -> Unit,
    onCycleCamera: () -> Unit,
    onCycleRadio: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onRepairVehicle: () -> Unit,
    onAbortMission: () -> Unit,
    onExitToTitle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isPersian = prefs.isPersian
    val station = GameCatalog.radioStations[radioIndex.coerceIn(0, GameCatalog.radioStations.lastIndex)]

    BackHandler {
        onTogglePause()
    }

    Box(modifier = Modifier.fillMaxSize().background(ViceObsidian)) {
        // Real-time 3D OpenGL ES 3.0 Viewport
        ViceGameSurface(
            renderer = renderer,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle red/blue border glow when Wanted Stars > 0
        if (hud.wantedStars > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(3.dp, ViceCrimson.copy(alpha = 0.45f))
            )
        }

        // HUD Overlay (always LTR layout for consistent left-stick / right-pedals ergonomics!)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                // TOP HUD BAR
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Top-Left: Radar Minimap + District & Radio Pill
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        ViceRadarMinimap(
                            hud = hud,
                            contentDesc = stringResource(id = R.string.cd_minimap),
                            sizeDp = 110.dp
                        )
                        Surface(
                            color = ViceObsidian.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ViceCyan.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = if (isPersian) hud.districtNameFa else hud.districtNameEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = ViceObsidian.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ViceMagenta.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .testTag("radio_cycle_button")
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCycleRadio()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Filled.Radio, contentDescription = null, tint = ViceMagenta, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (isPersian) station.nameFa else station.nameEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ViceMagenta
                                )
                            }
                        }
                    }

                    // Top-Center: Active Mission + Banner + Drift Chain
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        hud.activeMission?.let { mission ->
                            Surface(
                                color = ViceObsidian.copy(alpha = 0.84f),
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, ViceCyan)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isPersian) mission.titleFa else mission.titleEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ViceCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${hud.missionProgress}/${hud.missionTarget}  •  ${hud.missionTimerSec.toInt()}s",
                                        fontFamily = OrbitronFontFamily,
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (hud.currentDriftChain > 15) {
                            Surface(
                                color = ViceMagenta.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "${strings.drift} +${hud.currentDriftChain}",
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = hud.bannerMessageEn != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            val msg = if (isPersian) hud.bannerMessageFa else hud.bannerMessageEn
                            if (msg != null) {
                                Surface(
                                    color = ViceObsidian.copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, ViceGold.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ViceGold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Top-Right: Cash, Wanted Stars, FPS & Quick Actions
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = ViceObsidian.copy(alpha = 0.80f),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, ViceEmerald.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "$${hud.cash}",
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = ViceEmerald,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                color = ViceObsidian.copy(alpha = 0.80f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "${hud.fps} FPS",
                                    fontFamily = OrbitronFontFamily,
                                    fontSize = 11.sp,
                                    color = ViceCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }

                        WantedStarsRow(stars = hud.wantedStars)

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HudIconButton(
                                icon = Icons.Filled.CameraAlt,
                                contentDesc = stringResource(R.string.cd_camera_switch),
                                testTagName = "hud_camera_button",
                                tint = ViceCyan,
                                onClick = onCycleCamera
                            )
                            HudIconButton(
                                icon = Icons.Filled.DirectionsCar,
                                contentDesc = stringResource(R.string.cd_garage_open),
                                testTagName = "hud_garage_button",
                                tint = ViceMagenta,
                                onClick = onOpenGarage
                            )
                            HudIconButton(
                                icon = Icons.Filled.Flag,
                                contentDesc = stringResource(R.string.cd_missions_open),
                                testTagName = "hud_missions_button",
                                tint = ViceGold,
                                onClick = onOpenMissions
                            )
                            HudIconButton(
                                icon = Icons.Filled.Pause,
                                contentDesc = stringResource(R.string.cd_pause_menu),
                                testTagName = "hud_pause_button",
                                tint = Color.White,
                                onClick = onTogglePause
                            )
                        }
                    }
                }

                // BOTTOM CONTROLS CLUSTER (Landscape-ergonomic: Left Stick + Speedometer, Right Pedals)
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Bottom-Left: Analog Joystick + Speedometer side-by-side in landscape
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnalogJoystick(
                            contentDesc = stringResource(id = R.string.cd_joystick),
                            onMove = { x, y ->
                                simulation.input.steerX = x
                                simulation.input.walkY = y
                            },
                            sizeDp = 122.dp
                        )
                        if (!hud.isOnFoot) {
                            SpeedometerCluster(
                                speedKmh = hud.speedKmh,
                                nitroLevel = hud.nitroLevel,
                                healthPercent = hud.healthPercent,
                                isNitroActive = hud.isNitroActive,
                                speedUnit = strings.speedUnit,
                                nitroLabel = strings.nitro
                            )
                        }
                    }

                    // Bottom-Right: Enter/Exit Car + Pedals (Gas, Drift, Nitro)
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val showEnterExit = !hud.isOnFoot || hud.nearbyVehicleNameEn != null
                        if (showEnterExit) {
                            FilledTonalButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    simulation.input.toggleEnterExitRequested = true
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("enter_exit_vehicle_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = ViceObsidian.copy(alpha = 0.86f),
                                    contentColor = if (hud.isOnFoot) ViceEmerald else ViceGold
                                )
                            ) {
                                Icon(
                                    imageVector = if (hud.isOnFoot) Icons.Filled.DirectionsCar else Icons.Filled.DirectionsWalk,
                                    contentDescription = stringResource(id = R.string.cd_vehicle_toggle),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                val label = if (hud.isOnFoot) {
                                    val carName = if (isPersian) hud.nearbyVehicleNameFa else hud.nearbyVehicleNameEn
                                    "${strings.enterCar} ($carName)"
                                } else {
                                    strings.exitCar
                                }
                                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            if (!hud.isOnFoot) {
                                TouchPedalButton(
                                    label = strings.nitro,
                                    icon = Icons.Filled.Bolt,
                                    accentColor = ViceCyan,
                                    contentDesc = stringResource(id = R.string.cd_nitro_boost),
                                    testTagName = "nitro_button",
                                    onPressedChange = { simulation.input.nitroPressed = it },
                                    sizeDp = 64.dp
                                )
                                TouchPedalButton(
                                    label = strings.drift,
                                    icon = Icons.Filled.StopCircle,
                                    accentColor = ViceCrimson,
                                    contentDesc = stringResource(id = R.string.cd_brake_drift),
                                    testTagName = "brake_drift_button",
                                    onPressedChange = { simulation.input.brakeDrift = if (it) 1f else 0f },
                                    sizeDp = 68.dp
                                )
                                TouchPedalButton(
                                    label = if (isPersian) "گاز" else "GAS",
                                    icon = Icons.Filled.Speed,
                                    accentColor = ViceEmerald,
                                    contentDesc = stringResource(id = R.string.cd_gas_pedal),
                                    testTagName = "gas_button",
                                    onPressedChange = { simulation.input.throttle = if (it) 1f else 0f },
                                    sizeDp = 76.dp
                                )
                            } else {
                                TouchPedalButton(
                                    label = if (isPersian) "دویدن" else "SPRINT",
                                    icon = Icons.Filled.Bolt,
                                    accentColor = ViceCyan,
                                    contentDesc = stringResource(id = R.string.cd_nitro_boost),
                                    testTagName = "sprint_button",
                                    onPressedChange = { simulation.input.nitroPressed = it },
                                    sizeDp = 70.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // PAUSE MODAL OVERLAY
        AnimatedVisibility(
            visible = isPaused,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ViceObsidian.copy(alpha = 0.82f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = ViceSurface,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, ViceMagenta.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.pause,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = if (isPersian) hud.currentVehicleNameFa else hud.currentVehicleNameEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ViceCyan
                        )

                        Button(
                            onClick = onTogglePause,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_resume_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ViceMagenta)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(strings.resume, fontWeight = FontWeight.Bold)
                        }

                        if (!hud.isOnFoot && hud.healthPercent < 0.99f) {
                            FilledTonalButton(
                                onClick = onRepairVehicle,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Build, contentDescription = null, tint = ViceEmerald)
                                Spacer(Modifier.size(8.dp))
                                Text(strings.repairCar)
                            }
                        }

                        if (hud.activeMission != null) {
                            OutlinedButton(
                                onClick = onAbortMission,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, ViceCrimson)
                            ) {
                                Text(strings.cancelMission, color = ViceCrimson)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onOpenGarage,
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(strings.garage, maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(strings.graphicsSettings, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = onExitToTitle,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(strings.mainMenu)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    testTagName: String,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(ViceObsidian.copy(alpha = 0.78f))
            .border(1.dp, tint.copy(alpha = 0.5f), CircleShape)
            .testTag(testTagName)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

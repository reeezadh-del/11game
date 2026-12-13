package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.data.ViceStrings
import com.example.game.model.GameCatalog
import com.example.game.model.MissionSpec
import com.example.game.model.MissionType
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ViceCrimson
import com.example.ui.theme.ViceCyan
import com.example.ui.theme.ViceEmerald
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceMagenta
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceSurface

@Composable
fun MissionsScreen(
    strings: ViceStrings,
    isPersian: Boolean,
    activeMission: MissionSpec?,
    onStartMission: (MissionSpec) -> Unit,
    onAbortMission: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(ViceObsidian)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 720.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ViceSurface)
                        .testTag("missions_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.resume, tint = Color.White)
                }
                Text(
                    text = strings.missionsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(GameCatalog.missions, key = { it.id }) { mission ->
                    val isActive = activeMission?.id == mission.id
                    val icon = when (mission.type) {
                        MissionType.CHECKPOINT_RUN -> Icons.Filled.Flag
                        MissionType.DRIFT_KING -> Icons.Filled.Speed
                        MissionType.HEAT_ESCAPE -> Icons.Filled.LocalPolice
                        MissionType.TURBO_TOUR -> Icons.Filled.Explore
                    }
                    val accent = when (mission.type) {
                        MissionType.CHECKPOINT_RUN -> ViceCyan
                        MissionType.DRIFT_KING -> ViceMagenta
                        MissionType.HEAT_ESCAPE -> ViceCrimson
                        MissionType.TURBO_TOUR -> ViceGold
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isActive) 2.dp else 1.dp,
                                color = if (isActive) accent else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(20.dp)
                            ),
                        shape = RoundedCornerShape(20.dp),
                        color = ViceSurface
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = accent)
                                    }
                                    Column {
                                        Text(
                                            text = if (isPersian) mission.titleFa else mission.titleEn,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${mission.timeLimitSec.toInt()}s  •  ${strings.reward}: $${mission.rewardCash}",
                                            fontFamily = OrbitronFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ViceEmerald
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (isPersian) mission.descFa else mission.descEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.82f)
                            )

                            if (isActive) {
                                OutlinedButton(
                                    onClick = onAbortMission,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, ViceCrimson)
                                ) {
                                    Text(strings.cancelMission, color = ViceCrimson, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = { onStartMission(mission) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("start_mission_${mission.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = ViceObsidian
                                    )
                                ) {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.startMission, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

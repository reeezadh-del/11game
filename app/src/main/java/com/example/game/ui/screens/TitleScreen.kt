package com.example.game.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.ViceStrings
import com.example.game.model.GraphicsQuality
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ViceCyan
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceMagenta
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceSurface

@Composable
fun TitleScreen(
    strings: ViceStrings,
    isPersian: Boolean,
    cash: Int,
    graphicsQuality: GraphicsQuality,
    onPlayClick: () -> Unit,
    onGarageClick: () -> Unit,
    onMissionsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(ViceObsidian)) {
        Image(
            painter = painterResource(id = R.drawable.img_vice_hero_1797184683784),
            contentDescription = stringResource(id = R.string.cd_hero_art),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ViceObsidian.copy(alpha = 0.88f),
                            ViceObsidian.copy(alpha = 0.45f),
                            ViceObsidian.copy(alpha = 0.78f)
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            val isLandscape = maxWidth > maxHeight
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = ViceObsidian.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ViceGold.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "$$cash",
                                fontFamily = OrbitronFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = ViceGold,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        Surface(
                            color = ViceObsidian.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ViceCyan.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = if (isPersian) graphicsQuality.labelFa else graphicsQuality.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = ViceCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier.testTag("language_toggle_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ViceMagenta.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ViceObsidian.copy(alpha = 0.78f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isPersian) "EN" else "فارسی", fontWeight = FontWeight.Bold)
                    }
                }

                if (isLandscape) {
                    // Sleek 2-column landscape layout — fits cleanly with zero scrolling!
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f).padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = "LEONIDA COAST • 3D PBR",
                                fontFamily = OrbitronFontFamily,
                                fontSize = 12.sp,
                                letterSpacing = 3.sp,
                                color = ViceCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.titleMain,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White
                            )
                            Text(
                                text = strings.titleSub,
                                style = MaterialTheme.typography.bodyLarge,
                                color = ViceMagenta
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.freeRoamHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.9f)
                                .widthIn(max = 380.dp)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.End
                        ) {
                            TitleActionStack(
                                strings = strings,
                                onPlayClick = onPlayClick,
                                onGarageClick = onGarageClick,
                                onMissionsClick = onMissionsClick,
                                onSettingsClick = onSettingsClick
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .verticalScroll(rememberScrollState())
                            .align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = "LEONIDA COAST • 3D PBR",
                            fontFamily = OrbitronFontFamily,
                            fontSize = 12.sp,
                            letterSpacing = 3.sp,
                            color = ViceCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.titleMain,
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White
                        )
                        Text(
                            text = strings.titleSub,
                            style = MaterialTheme.typography.bodyLarge,
                            color = ViceMagenta
                        )
                        Spacer(Modifier.height(18.dp))
                        TitleActionStack(
                            strings = strings,
                            onPlayClick = onPlayClick,
                            onGarageClick = onGarageClick,
                            onMissionsClick = onMissionsClick,
                            onSettingsClick = onSettingsClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleActionStack(
    strings: ViceStrings,
    onPlayClick: () -> Unit,
    onGarageClick: () -> Unit,
    onMissionsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onPlayClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("play_now_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ViceMagenta,
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.size(8.dp))
            Text(
                text = strings.playNow,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onGarageClick,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("title_garage_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = ViceSurface.copy(alpha = 0.90f),
                    contentColor = ViceCyan
                )
            ) {
                Icon(Icons.Filled.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings.openGarage, maxLines = 1)
            }

            FilledTonalButton(
                onClick = onMissionsClick,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("title_missions_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = ViceSurface.copy(alpha = 0.90f),
                    contentColor = ViceGold
                )
            ) {
                Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings.missionsTitle, maxLines = 1)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ViceSurface.copy(alpha = 0.82f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
        ) {
            OutlinedButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("title_settings_button"),
                shape = RoundedCornerShape(14.dp),
                border = null,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = ViceMagenta, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(strings.graphicsSettings)
            }
        }
    }
}

package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.game.model.GameCatalog
import com.example.game.model.VehicleSpec
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ViceCyan
import com.example.ui.theme.ViceEmerald
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceMagenta
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceSurface
import com.example.ui.theme.ViceSurfaceElevated

@Composable
fun GarageScreen(
    strings: ViceStrings,
    isPersian: Boolean,
    cash: Int,
    unlockedIds: Set<String>,
    selectedId: String,
    onSelectAndDrive: (VehicleSpec) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(ViceObsidian)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 860.dp)
                .align(Alignment.Center)
        ) {
            // Hero Garage Header Banner
            Box(modifier = Modifier.fillMaxWidth().height(118.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_garage_banner_1797184684688),
                    contentDescription = stringResource(id = R.string.cd_garage_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(ViceObsidian.copy(alpha = 0.45f), ViceObsidian)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ViceObsidian.copy(alpha = 0.75f))
                            .testTag("garage_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.resume, tint = Color.White)
                    }
                    Surface(
                        color = ViceObsidian.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ViceEmerald)
                    ) {
                        Text(
                            text = "$$cash",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = ViceEmerald,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = strings.openGarage,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = strings.selectCar,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ViceCyan
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(GameCatalog.vehicles, key = { it.id }) { car ->
                    val unlocked = unlockedIds.contains(car.id)
                    val active = car.id == selectedId
                    val primaryCol = Color(car.primaryColor[0], car.primaryColor[1], car.primaryColor[2])
                    val underglowCol = Color(car.underglowColor[0], car.underglowColor[1], car.underglowColor[2])

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) ViceCyan else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(20.dp)
                            ),
                        shape = RoundedCornerShape(20.dp),
                        color = ViceSurface
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(primaryCol.copy(alpha = 0.25f))
                                            .border(2.dp, underglowCol, RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = primaryCol, modifier = Modifier.size(26.dp))
                                    }
                                    Column {
                                        Text(
                                            text = if (isPersian) car.nameFa else car.nameEn,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (isPersian) car.subtitleFa else car.subtitleEn,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                                if (active) {
                                    Surface(
                                        color = ViceCyan.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = strings.selectedBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ViceCyan,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            StatRow(strings.speedStat, (car.maxSpeed / 68f).coerceIn(0f, 1f), ViceMagenta)
                            StatRow(strings.accelStat, (car.acceleration / 38f).coerceIn(0f, 1f), ViceCyan)
                            StatRow(strings.handlingStat, (car.handling / 3.8f).coerceIn(0f, 1f), ViceGold)

                            Button(
                                onClick = { onSelectAndDrive(car) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("drive_car_${car.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (unlocked) ViceMagenta else ViceSurfaceElevated,
                                    contentColor = Color.White
                                )
                            ) {
                                if (!unlocked) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp), tint = ViceGold)
                                    Spacer(Modifier.size(6.dp))
                                    Text("${strings.unlockCar} — $${car.unlockCost}", color = ViceGold, fontWeight = FontWeight.Bold)
                                } else {
                                    Text(strings.driveThisCar, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, progress: Float, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
            modifier = Modifier.widthIn(min = 96.dp)
        )
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = Color.White.copy(alpha = 0.12f),
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

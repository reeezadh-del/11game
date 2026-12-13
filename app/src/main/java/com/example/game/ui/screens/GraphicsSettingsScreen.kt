package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.data.UserPreferences
import com.example.game.data.ViceStrings
import com.example.game.model.CameraMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.TimeOfDayMode
import com.example.game.model.WeatherMode
import com.example.ui.theme.ViceCyan
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceMagenta
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraphicsSettingsScreen(
    strings: ViceStrings,
    prefs: UserPreferences,
    onSelectGraphics: (GraphicsQuality) -> Unit,
    onSelectTimeOfDay: (TimeOfDayMode) -> Unit,
    onSelectWeather: (WeatherMode) -> Unit,
    onSelectCamera: (CameraMode) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isPersian = prefs.isPersian

    Box(modifier = Modifier.fillMaxSize().background(ViceObsidian)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 700.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        .testTag("settings_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.resume, tint = Color.White)
                }
                Text(
                    text = strings.graphicsSettings,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
            }

            // Graphics Quality
            SettingSectionCard(title = strings.graphicsPreset, accent = ViceCyan) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GraphicsQuality.entries.forEach { q ->
                        ViceChoiceChip(
                            label = if (isPersian) q.labelFa else q.labelEn,
                            selected = prefs.graphicsQuality == q,
                            accent = ViceCyan,
                            onClick = { onSelectGraphics(q) }
                        )
                    }
                }
            }

            // Time of Day
            SettingSectionCard(title = strings.timeOfDay, accent = ViceMagenta) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeOfDayMode.entries.forEach { t ->
                        ViceChoiceChip(
                            label = if (isPersian) t.labelFa else t.labelEn,
                            selected = prefs.timeOfDayMode == t,
                            accent = ViceMagenta,
                            onClick = { onSelectTimeOfDay(t) }
                        )
                    }
                }
            }

            // Weather
            SettingSectionCard(title = strings.weather, accent = ViceGold) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeatherMode.entries.forEach { w ->
                        ViceChoiceChip(
                            label = if (isPersian) w.labelFa else w.labelEn,
                            selected = prefs.weatherMode == w,
                            accent = ViceGold,
                            onClick = { onSelectWeather(w) }
                        )
                    }
                }
            }

            // Camera Angle
            SettingSectionCard(title = strings.camera, accent = ViceCyan) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CameraMode.entries.forEach { c ->
                        ViceChoiceChip(
                            label = if (isPersian) c.labelFa else c.labelEn,
                            selected = prefs.cameraMode == c,
                            accent = ViceCyan,
                            onClick = { onSelectCamera(c) }
                        )
                    }
                }
            }

            // Audio & Language Toggles
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ViceSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.soundFx, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Switch(
                            checked = prefs.soundEnabled,
                            onCheckedChange = onToggleSound,
                            colors = SwitchDefaults.colors(checkedTrackColor = ViceMagenta)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        ViceChoiceChip(
                            label = if (isPersian) "فارسی (FA)" else "English (EN)",
                            selected = true,
                            accent = ViceCyan,
                            onClick = onToggleLanguage
                        )
                    }
                }
            }

            Text(
                text = strings.controlsHint,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingSectionCard(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ViceSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun ViceChoiceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.26f) else ViceObsidian.copy(alpha = 0.65f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

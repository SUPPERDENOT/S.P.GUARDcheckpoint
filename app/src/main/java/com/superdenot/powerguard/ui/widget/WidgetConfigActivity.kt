package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class WidgetConfigActivity : ComponentActivity() {\n    companion object { const val EXTRA_REOPEN = "com.superdenot.powerguard.widget.REOPEN" }
    private val widgetStore by lazy { WidgetConfigStore(this) }
    private val snapshotStore by lazy { WidgetSnapshotStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider
        val supportedProviders = setOf(
            ComponentName(this, PrecisionTelemetryWidgetProvider::class.java),
            ComponentName(this, TacticalHudWidgetProvider::class.java),
            ComponentName(this, BentoDeckWidgetProvider::class.java)
        )
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID ||
            provider == null || provider !in supportedProviders
        ) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        val widgetName = when (provider.className) {
            PrecisionTelemetryWidgetProvider::class.java.name -> "2×2 Precision Telemetry"
            TacticalHudWidgetProvider::class.java.name -> "4×1 Tactical HUD"
            else -> "4×2 Bento Diagnostic Deck"
        }
        setContent {
            var config by remember { mutableStateOf(WidgetConfig()) }
            var snapshot by remember { mutableStateOf(snapshotStore.readSnapshot()) }
            LaunchedEffect(widgetId) {
                widgetStore.observe(widgetId).collect { config = it }
            }
            LaunchedEffect(widgetId) {
                snapshotStore.observeSnapshot().collect { snapshot = it }
            }
            MaterialTheme(
                colorScheme = MaterialTheme.colorScheme.copy(
                    primary = Color(0xFF22D3EE),
                    onPrimary = Color(0xFF07111D),
                    background = Color(0xFF0E1420),
                    surface = Color(0xFF172231),
                    onSurface = Color(0xFFF4F7FB),
                    outline = Color(0xFF34465A)
                )
            ) {
                WidgetConfigScreen(
                    widgetName = widgetName,
                    config = config,
                    snapshot = snapshot,
                    onConfigChange = { config = it },
                    onSave = {
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) { widgetStore.save(widgetId, config) }
                            val update = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                                .setComponent(provider)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
                            sendBroadcast(update)
                            setResult(
                                RESULT_OK,
                                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            )
                            finish()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    widgetName: String,
    config: WidgetConfig,
    snapshot: StoredWidgetSnapshot,
    onConfigChange: (WidgetConfig) -> Unit,
    onSave: () -> Unit
) {
    val style = WidgetStyleResolver.resolve(config, snapshot.palette, snapshot.telemetry.temperatureCelsius)
    Column(
        Modifier.fillMaxSize().background(Color(0xFF0E1420)),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SUPERD POWER GUARD", color = Color(0xFF22D3EE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Widget Instrument Setup", color = Color(0xFFF4F7FB), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(widgetName, color = Color(0xFF9EADBE), fontSize = 13.sp)
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LIVE PREVIEW", color = Color(0xFF22D3EE), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (style.requiresDualWallpaperPreview) {
                        Text(
                            "Periksa kontras teks pada wallpaper terang dan gelap sebelum menyimpan.",
                            color = Color(0xFFB8C4D4), fontSize = 12.sp
                        )
                        WidgetPreviewCard(config, snapshot, WidgetStyleResolver.LIGHT_WALLPAPER_BACKDROP, "LIGHT WALLPAPER")
                        WidgetPreviewCard(config, snapshot, WidgetStyleResolver.DARK_WALLPAPER_BACKDROP, "DARK WALLPAPER")
                    } else {
                        WidgetPreviewCard(config, snapshot, style.palette.background, "SPG INSTRUMENT")
                    }
                }
            }
            item {
                ConfigSection("BRIGHTNESS / TEXT POLARITY") {
                    WidgetBrightnessMode.values().forEach { mode ->
                        ConfigChoice(mode.name.replace('_', ' '), config.brightnessMode == mode) {
                            onConfigChange(config.copy(brightnessMode = mode))
                        }
                    }
                }
            }
            item {
                ConfigSection("ACCENT PALETTE") {
                    WidgetAccentPalette.values().forEach { palette ->
                        ConfigChoice(palette.name.replace('_', ' '), config.accentPalette == palette) {
                            onConfigChange(config.copy(accentPalette = palette))
                        }
                    }
                }
            }
            item {
                ConfigSection("BACKGROUND OPACITY · ${config.backgroundOpacityPercent}%") {
                    Slider(
                        value = config.backgroundOpacityPercent.toFloat(),
                        onValueChange = { onConfigChange(config.copy(backgroundOpacityPercent = it.toInt().coerceIn(0, 100))) },
                        valueRange = 0f..100f
                    )
                    Text(
                        if (config.backgroundOpacityPercent <= 10) "Bezel luar disembunyikan pada transparansi ini."
                        else "Polarity teks tidak berubah saat opacity disesuaikan.",
                        color = Color(0xFF9EADBE), fontSize = 11.sp
                    )
                }
            }
            item {
                ConfigSection("METRIC ORDER · ↑ / ↓") {
                    config.metricOrder.forEachIndexed { index, metric ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(metric.label, Modifier.weight(1f), color = Color(0xFFF4F7FB), fontSize = 13.sp)
                            Button(
                                onClick = {
                                    if (index > 0) {
                                        val list = config.metricOrder.toMutableList()
                                        val item = list.removeAt(index)
                                        list.add(index - 1, item)
                                        onConfigChange(config.copy(metricOrder = list))
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier.size(width = 48.dp, height = 40.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                            ) { Text("↑") }
                            Spacer(Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    if (index < config.metricOrder.lastIndex) {
                                        val list = config.metricOrder.toMutableList()
                                        val item = list.removeAt(index)
                                        list.add(index + 1, item)
                                        onConfigChange(config.copy(metricOrder = list))
                                    }
                                },
                                enabled = index < config.metricOrder.lastIndex,
                                modifier = Modifier.size(width = 48.dp, height = 40.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                            ) { Text("↓") }
                        }
                    }
                }
            }
            item {
                ConfigSection("2×2 PRIMARY SPARKLINE") {
                    listOf(
                        WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W,
                        WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V
                    ).forEach { metric ->
                        ConfigChoice(metric.label, config.primarySparklineMetric == metric) {
                            onConfigChange(config.copy(primarySparklineMetric = metric))
                        }
                    }
                }
            }
            item {
                ConfigSection("CARD TAP ACTION") {
                    WidgetCardTapAction.values().forEach { action ->
                        ConfigChoice(action.label, config.cardTapAction == action) {
                            onConfigChange(config.copy(cardTapAction = action))
                        }
                    }
                }
            }
        }
        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22D3EE), contentColor = Color(0xFF07111D))
        ) {
            Text("Simpan", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ConfigSection(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Color(0xFF172231), RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = Color(0xFF22D3EE), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun ConfigChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp) },
        modifier = Modifier.padding(end = 5.dp)
    )
}

@Composable
private fun WidgetPreviewCard(
    config: WidgetConfig,
    snapshot: StoredWidgetSnapshot,
    wallpaper: Int,
    caption: String
) {
    val style = WidgetStyleResolver.resolve(config, snapshot.palette, snapshot.telemetry.temperatureCelsius)
    val background = Color(style.palette.background).copy(alpha = style.backgroundAlpha / 255f)
    Column(
        Modifier.fillMaxWidth().background(Color(wallpaper), RoundedCornerShape(14.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(caption, color = Color(0xFF64748B), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Card(
            modifier = Modifier.fillMaxWidth().border(
                if (style.showOuterBezel) 1.dp else 0.dp,
                Color(style.palette.outline).copy(alpha = style.backgroundAlpha / 255f),
                RoundedCornerShape(12.dp)
            ),
            colors = CardDefaults.cardColors(containerColor = background),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("SPG · INSTRUMENT", color = Color(style.palette.accent), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(WidgetTelemetryFormatter.current(snapshot.telemetry.currentMa), color = Color(style.palette.foreground), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(WidgetTelemetryFormatter.power(snapshot.telemetry.powerWatt), color = Color(style.palette.foreground), fontSize = 13.sp)
                }
                Text(
                    "${WidgetTelemetryFormatter.temperature(snapshot.telemetry.temperatureCelsius)} · ${WidgetTelemetryFormatter.voltage(snapshot.telemetry.voltageMv)} · SOH ${WidgetTelemetryFormatter.sohValue(snapshot.telemetry.sohPercent)}",
                    color = Color(style.palette.secondary), fontSize = 11.sp
                )
                Text("SLEEP ${snapshot.telemetry.sleepPercent?.takeIf { it.isFinite() && it in 0f..100f }?.let { String.format(Locale.US, "%.0f%%", it) } ?: "--%"}", color = Color(style.palette.secondary), fontSize = 10.sp)
            }
        }
    }
}

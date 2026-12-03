package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.widget.FrameLayout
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class WidgetConfigActivity : ComponentActivity() {
    companion object { const val EXTRA_REOPEN = "com.superdenot.powerguard.widget.REOPEN" }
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
                    primary = Color(WidgetStyleResolver.ELECTRIC_CYAN),
                    onPrimary = Color(WidgetStyleResolver.DEEP_GRAPHITE_FOREGROUND),
                    background = Color(WidgetStyleResolver.DARK_GRAPHITE),
                    surface = Color(WidgetStyleResolver.SURFACE_GRAPHITE),
                    onSurface = Color(WidgetStyleResolver.TEXT_LIGHT),
                    outline = Color(WidgetStyleResolver.OUTLINE_GRAPHITE)
                )
            ) {
                WidgetConfigScreen(
                    widgetName = widgetName,
                    widgetId = widgetId,
                    provider = provider,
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
    widgetId: Int,
    provider: ComponentName,
    config: WidgetConfig,
    snapshot: StoredWidgetSnapshot,
    onConfigChange: (WidgetConfig) -> Unit,
    onSave: () -> Unit
) {
    val style = WidgetStyleResolver.resolve(config, snapshot.palette, snapshot.telemetry.temperatureCelsius)
    Column(
        Modifier.fillMaxSize().background(Color(WidgetStyleResolver.DARK_GRAPHITE)),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SUPERD POWER GUARD", color = Color(WidgetStyleResolver.ELECTRIC_CYAN), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Widget Instrument Setup", color = Color(WidgetStyleResolver.TEXT_LIGHT), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(widgetName, color = Color(WidgetStyleResolver.TEXT_MUTED), fontSize = 13.sp)
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LIVE PREVIEW", color = Color(WidgetStyleResolver.ELECTRIC_CYAN), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (style.requiresDualWallpaperPreview) {
                        Text(
                            "Periksa kontras teks pada wallpaper terang dan gelap sebelum menyimpan.",
                            color = Color(WidgetStyleResolver.TEXT_SECONDARY), fontSize = 12.sp
                        )
                        WidgetPreviewCard(config, snapshot, WidgetStyleResolver.LIGHT_WALLPAPER_BACKDROP, "LIGHT WALLPAPER", provider, widgetId)
                        WidgetPreviewCard(config, snapshot, WidgetStyleResolver.DARK_WALLPAPER_BACKDROP, "DARK WALLPAPER", provider, widgetId)
                    } else {
                        WidgetPreviewCard(config, snapshot, style.palette.background, "SPG INSTRUMENT", provider, widgetId)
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
                        color = Color(WidgetStyleResolver.TEXT_MUTED), fontSize = 11.sp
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
                            Text(metric.label, Modifier.weight(1f), color = Color(WidgetStyleResolver.TEXT_LIGHT), fontSize = 13.sp)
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
            colors = ButtonDefaults.buttonColors(containerColor = Color(WidgetStyleResolver.ELECTRIC_CYAN), contentColor = Color(WidgetStyleResolver.DEEP_GRAPHITE_FOREGROUND))
        ) {
            Text("Simpan", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ConfigSection(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Color(WidgetStyleResolver.SURFACE_GRAPHITE), RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = Color(WidgetStyleResolver.ELECTRIC_CYAN), fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
    caption: String,
    provider: ComponentName,
    widgetId: Int
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val remoteViews = remember(config, snapshot, provider, widgetId) {
        when (provider.className) {
            PrecisionTelemetryWidgetProvider::class.java.name ->
                PrecisionTelemetryWidgetProvider().createRemoteViews(context, snapshot, widgetId, config)
            TacticalHudWidgetProvider::class.java.name ->
                TacticalHudWidgetProvider().createRemoteViews(context, snapshot, widgetId, config)
            else -> BentoDeckWidgetProvider().createRemoteViews(context, snapshot, widgetId, config)
        }
    }
    val previewHeight = when (provider.className) {
        PrecisionTelemetryWidgetProvider::class.java.name -> 140.dp
        TacticalHudWidgetProvider::class.java.name -> 72.dp
        else -> 164.dp
    }
    Column(
        Modifier.fillMaxWidth().background(Color(wallpaper), RoundedCornerShape(14.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(caption, color = Color(WidgetStyleResolver.TEXT_SLATE), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(previewHeight),
            factory = { FrameLayout(context) },
            update = { host ->
                host.removeAllViews()
                host.addView(remoteViews.apply(context, host))
            }
        )
    }
}

package com.superdenot.powerguard.ui.widget

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WidgetConfigActivity : ComponentActivity() {
    companion object { const val EXTRA_REOPEN = "com.superdenot.powerguard.widget.REOPEN"; private const val REQUEST_BLUETOOTH_CONNECT = 7301 }
    private val widgetStore by lazy { WidgetConfigStore(this) }
    private val snapshotStore by lazy { WidgetSnapshotStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider
        val supportedProviders = setOf(
            ComponentName(this, PrecisionTelemetryWidgetProvider::class.java),
            ComponentName(this, TacticalHudWidgetProvider::class.java),
            ComponentName(this, BentoDeckWidgetProvider::class.java),
            ComponentName(this, TelemetryMatrixWidgetProvider::class.java)
        )
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID || provider == null || provider !in supportedProviders) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        val widgetTitle = when (provider.className) {
            PrecisionTelemetryWidgetProvider::class.java.name -> "Setelan Widget · 2×2 Telemetry"
            TacticalHudWidgetProvider::class.java.name -> "Setelan Widget · 4×1 Status Strip"
            TelemetryMatrixWidgetProvider::class.java.name -> "Setelan Widget · 2×2 Telemetry Matrix"
            else -> "Setelan Widget · 4×2 Device & TWS Hub"
        }
        if (provider.className == BentoDeckWidgetProvider::class.java.name &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), REQUEST_BLUETOOTH_CONNECT)
        }
        setContent {
            var config by remember { mutableStateOf(WidgetConfig()) }
            var snapshot by remember { mutableStateOf(snapshotStore.readSnapshot()) }
            LaunchedEffect(widgetId) { widgetStore.observe(widgetId).collect { config = it } }
            LaunchedEffect(widgetId) { snapshotStore.observeSnapshot().collect { snapshot = it } }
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
                    title = widgetTitle,
                    widgetId = widgetId,
                    provider = provider,
                    config = config,
                    snapshot = snapshot,
                    onBack = { finish() },
                    onConfigChange = { config = it },
                    onSave = {
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) { widgetStore.save(widgetId, config) }
                            val update = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                                .setComponent(provider)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
                            sendBroadcast(update)
                            val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            setResult(Activity.RESULT_OK, resultIntent)
                            finishAndRemoveTask()
                        }
                    }
                )
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_BLUETOOTH_CONNECT) {
            sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(ComponentName(this, BentoDeckWidgetProvider::class.java)).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, BentoDeckWidgetProvider::class.java))))
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    title: String,
    widgetId: Int,
    provider: ComponentName,
    config: WidgetConfig,
    snapshot: StoredWidgetSnapshot,
    onBack: () -> Unit,
    onConfigChange: (WidgetConfig) -> Unit,
    onSave: () -> Unit
) {
    val style = WidgetStyleResolver.resolve(config, snapshot.palette, snapshot.telemetry.temperatureCelsius)
    val isPrecision = provider.className == PrecisionTelemetryWidgetProvider::class.java.name
    val metricSnackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(Color(WidgetStyleResolver.DARK_GRAPHITE))) {
        Row(
            Modifier.fillMaxWidth().height(42.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color(WidgetStyleResolver.TEXT_LIGHT))
            }
            Text(title, color = Color(WidgetStyleResolver.TEXT_LIGHT), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }

        // Preview is deliberately outside the LazyColumn: settings scroll without moving the preview.
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (style.requiresDualWallpaperPreview) {
                WidgetPreviewCard(config, snapshot, WidgetStyleResolver.LIGHT_WALLPAPER_BACKDROP, "LIGHT WALLPAPER", provider, widgetId)
                WidgetPreviewCard(config, snapshot, WidgetStyleResolver.DARK_WALLPAPER_BACKDROP, "DARK WALLPAPER", provider, widgetId)
            } else {
                WidgetPreviewCard(config, snapshot, style.palette.background, "", provider, widgetId)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                ConfigSection("SKIN PRESETS") {
                    val presets = WidgetSkinPreset.values().map { preset ->
                        preset.label to (config.brightnessMode == preset.brightness &&
                            config.accentPalette == preset.accent && config.backgroundOpacityPercent == preset.opacityPercent)
                    }
                    ChoiceGrid(presets, onSelect = { index ->
                        onConfigChange(WidgetSkinPreset.values()[index].applyTo(config))
                    })
                }
            }
            item {
                ConfigSection("BRIGHTNESS / TEXT POLARITY") {
                    ChoiceGrid(
                        items = WidgetBrightnessMode.values().map { it.name.replace('_', ' ') to (config.brightnessMode == it) },
                        onSelect = { index -> onConfigChange(config.copy(brightnessMode = WidgetBrightnessMode.values()[index])) }
                    )
                }
            }
            item {
                ConfigSection("ACCENT PALETTE") {
                    ChoiceGrid(
                        items = WidgetAccentPalette.values().map { it.name.replace('_', ' ') to (config.accentPalette == it) },
                        onSelect = { index -> onConfigChange(config.copy(accentPalette = WidgetAccentPalette.values()[index])) }
                    )
                }
            }
            item {
                ConfigSection("BACKGROUND OPACITY · ${config.backgroundOpacityPercent}%") {
                    Slider(
                        value = config.backgroundOpacityPercent.toFloat(),
                        onValueChange = { onConfigChange(config.copy(backgroundOpacityPercent = it.toInt().coerceIn(0, 100))) },
                        valueRange = 0f..100f
                    )
                    if (config.backgroundOpacityPercent < 50) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Transparansi rendah dapat mengurangi kontras teks.", Modifier.weight(1f), color = Color(WidgetStyleResolver.TEXT_MUTED), fontSize = 11.sp)
                            Button(
                                onClick = { onConfigChange(config.copy(brightnessMode = WidgetBrightnessMode.LIGHT)) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("Pakai Teks Gelap", fontSize = 10.sp, maxLines = 1) }
                        }
                    } else {
                        Text("Polarity teks tidak berubah saat opacity disesuaikan.", color = Color(WidgetStyleResolver.TEXT_MUTED), fontSize = 11.sp)
                    }
                }
            }
            item {
                ConfigSection("URUTAN & TAMPILAN METRIK") {
                    val activeOrder = config.metricOrder.filter { it in WidgetMetric.activeMetrics }
                    activeOrder.forEachIndexed { index, metric ->
                        val visible = metric in config.visibleMetrics
                        val isLastActive = visible && config.visibleMetrics.count { it in WidgetMetric.activeMetrics } == 1
                        val toggleMetric = {
                            if (isLastActive) {
                                scope.launch {
                                    metricSnackbar.showSnackbar(
                                        message = "Minimal satu metrik harus tetap aktif",
                                        duration = SnackbarDuration.Short
                                    )
                                }
                            } else {
                                val next = if (visible) config.visibleMetrics - metric else config.visibleMetrics + metric
                                onConfigChange(config.copy(visibleMetrics = next))
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(8.dp))
                                .toggleable(value = visible, role = Role.Checkbox, onValueChange = { toggleMetric() }).padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = visible,
                                enabled = !isLastActive,
                                onCheckedChange = null,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(metric.label, Modifier.weight(1f), color = Color(WidgetStyleResolver.TEXT_LIGHT), fontSize = 12.sp, maxLines = 1)
                            if (isLastActive) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Satu metrik wajib aktif", tint = Color(WidgetStyleResolver.TEXT_MUTED), modifier = Modifier.size(16.dp).padding(end = 2.dp))
                            }
                            MetricOrderButton(enabled = index > 0, description = "Naikkan ${metric.label}", up = true) {
                                val list = activeOrder.toMutableList()
                                val item = list.removeAt(index)
                                list.add(index - 1, item)
                                onConfigChange(config.copy(metricOrder = list + config.metricOrder.filter { it !in WidgetMetric.activeMetrics }))
                            }
                            MetricOrderButton(enabled = index < activeOrder.lastIndex, description = "Turunkan ${metric.label}", up = false) {
                                val list = activeOrder.toMutableList()
                                val item = list.removeAt(index)
                                list.add(index + 1, item)
                                onConfigChange(config.copy(metricOrder = list + config.metricOrder.filter { it !in WidgetMetric.activeMetrics }))
                            }
                        }
                    }
                    WidgetMetric.upcomingMetrics.forEach { metric ->
                        Row(Modifier.fillMaxWidth().height(42.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(metric.label, Modifier.weight(1f), color = Color(WidgetStyleResolver.TEXT_MUTED), fontSize = 11.sp)
                            Text("Segera Hadir", color = Color(WidgetStyleResolver.TEXT_MUTED), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Text("Minimal satu metrik harus tetap aktif.", color = Color(WidgetStyleResolver.TEXT_MUTED), fontSize = 10.sp)
                }
            }
            if (isPrecision) {
                item {
                    ConfigSection("2×2 PRIMARY SPARKLINE") {
                        val options = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V)
                        ChoiceGrid(
                            items = options.map { it.label to (config.primarySparklineMetric == it) },
                            onSelect = { index -> onConfigChange(config.copy(primarySparklineMetric = options[index])) }
                        )
                    }
                }
            }
            item {
                ConfigSection("CARD TAP ACTION") {
                    ChoiceGrid(
                        items = WidgetCardTapAction.values().map { it.label to (config.cardTapAction == it) },
                        onSelect = { index -> onConfigChange(config.copy(cardTapAction = WidgetCardTapAction.values()[index])) }
                    )
                }
            }
        }
        SnackbarHost(hostState = metricSnackbar, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(WidgetStyleResolver.ELECTRIC_CYAN),
                contentColor = Color(WidgetStyleResolver.DEEP_GRAPHITE_FOREGROUND)
            )
        ) { Text("Simpan", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun ChoiceGrid(items: List<Pair<String, Boolean>>, onSelect: (Int) -> Unit) {
    items.chunked(2).forEachIndexed { rowIndex, rowItems ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            rowItems.forEachIndexed { columnIndex, item ->
                val index = rowIndex * 2 + columnIndex
                FilterChip(
                    selected = item.second,
                    onClick = { onSelect(index) },
                    label = { Text(item.first, fontSize = 11.sp, maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricOrderButton(enabled: Boolean, description: String, up: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp)) {
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(7.dp))
                .background(Color(WidgetStyleResolver.SURFACE_GRAPHITE))
                .border(1.dp, Color(WidgetStyleResolver.OUTLINE_GRAPHITE), RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (up) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = description,
                tint = if (enabled) Color(WidgetStyleResolver.ELECTRIC_CYAN) else Color(WidgetStyleResolver.TEXT_MUTED),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ConfigSection(title: String, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth()
            .shadow(3.dp, shape)
            .clip(shape)
            .background(Color(WidgetStyleResolver.SURFACE_GRAPHITE))
            .border(1.dp, Color(WidgetStyleResolver.OUTLINE_GRAPHITE), shape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = Color(WidgetStyleResolver.ELECTRIC_CYAN), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        content()
    }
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
            PrecisionTelemetryWidgetProvider::class.java.name -> PrecisionTelemetryWidgetProvider().createRemoteViews(context, snapshot, widgetId, config)
            TacticalHudWidgetProvider::class.java.name -> TacticalHudWidgetProvider().createRemoteViews(context, snapshot, widgetId, config)
            TelemetryMatrixWidgetProvider::class.java.name -> TelemetryMatrixWidgetProvider().createRemoteViews(context, snapshot, widgetId, config)
            else -> BentoDeckWidgetProvider().createRemoteViews(context, snapshot, widgetId, config)
        }
    }
    val previewHeight = when (provider.className) {
        PrecisionTelemetryWidgetProvider::class.java.name -> 140.dp
        TacticalHudWidgetProvider::class.java.name -> 72.dp
        TelemetryMatrixWidgetProvider::class.java.name -> 140.dp
        else -> 164.dp
    }
    Column(
        Modifier.fillMaxWidth().background(Color(wallpaper), RoundedCornerShape(10.dp)).padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (caption.isNotBlank()) Text(caption, color = Color(WidgetStyleResolver.TEXT_SLATE), fontSize = 9.sp, fontWeight = FontWeight.Bold)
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

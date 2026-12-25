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
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val MATRIX_DUAL_PREVIEW_HEIGHT_DP = 150

internal fun widgetPreviewHeightDp(providerClassName: String): Int = when (providerClassName) {
    PrecisionTelemetryWidgetProvider::class.java.name -> 132
    TacticalHudWidgetProvider::class.java.name -> 48
    TelemetryMatrixWidgetProvider::class.java.name -> MATRIX_DUAL_PREVIEW_HEIGHT_DP
    else -> 148
}

internal fun tacticalHudConfigTitle(widthDp: Int): String = when (TacticalHudTierResolver.resolve(widthDp)) {
    TacticalHudTier.COMPACT_2X1 -> "Setelan Widget · 2×1 Status Strip"
    TacticalHudTier.MEDIUM_3X1 -> "Setelan Widget · 3×1 Status Strip"
    TacticalHudTier.FULL_4X1 -> "Setelan Widget · 4×1 Status Strip"
}

internal data class WidgetConfigTarget(val appWidgetId: Int, val provider: ComponentName)

internal fun resolveWidgetConfigTarget(
    context: android.content.Context,
    sourceIntent: Intent,
    providerLookup: (Int) -> ComponentName? = { widgetId ->
        AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId)?.provider
    }
): WidgetConfigTarget? {
    val widgetId = sourceIntent.getIntExtra(
        AppWidgetManager.EXTRA_APPWIDGET_ID,
        AppWidgetManager.INVALID_APPWIDGET_ID
    )
    if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
    val provider = providerLookup(widgetId) ?: return null
    val supportedProviders = setOf(
        ComponentName(context, PrecisionTelemetryWidgetProvider::class.java),
        ComponentName(context, TacticalHudWidgetProvider::class.java),
        ComponentName(context, BentoDeckWidgetProvider::class.java),
        ComponentName(context, TelemetryMatrixWidgetProvider::class.java)
    )
    if (provider !in supportedProviders) return null
    return WidgetConfigTarget(widgetId, provider)
}

class WidgetConfigActivity : ComponentActivity() {
    companion object { const val EXTRA_REOPEN = "com.superdenot.powerguard.widget.REOPEN" }
    private val widgetStore by lazy { WidgetConfigStore(this) }
    private val snapshotStore by lazy { WidgetSnapshotStore(this) }
    private var activeAppWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var saveToast: Toast? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderConfiguration(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        renderConfiguration(intent)
    }

    override fun onStop() {
        saveToast?.cancel()
        saveToast = null
        super.onStop()
    }

    private fun renderConfiguration(sourceIntent: Intent) {
        val target = resolveWidgetConfigTarget(this, sourceIntent)
        if (target == null) {
            setResult(RESULT_CANCELED)
            finishAndRemoveTask()
            return
        }
        activeAppWidgetId = target.appWidgetId
        val widgetId = activeAppWidgetId
        val provider = target.provider
        val widgetTitle = when (provider.className) {
            PrecisionTelemetryWidgetProvider::class.java.name -> "Setelan Widget • 2×2 Precision Telemetry"
            TacticalHudWidgetProvider::class.java.name -> tacticalHudConfigTitle(
                TacticalHudTierResolver.resolveWidthDp(this, widgetId, 250)
            )
            TelemetryMatrixWidgetProvider::class.java.name -> DiagnosticWidgetSizeResolver.title(this, widgetId)
            else -> "Setelan Widget · 2×3 Bento Deck Aksesori"
        }
        BluetoothWidgetSync.refresh(this)
        setContent {
            var config by remember(widgetId, provider.className) { mutableStateOf(WidgetConfig().forProvider(provider.className)) }
            var snapshot by remember { mutableStateOf(snapshotStore.readSnapshot()) }
            LaunchedEffect(widgetId, provider.className) {
                widgetStore.observe(widgetId).collect { config = it.forProvider(provider.className) }
            }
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
                    onBack = { finishAndRemoveTask() },
                    onConfigChange = { config = it },
                    onSave = {
                        touchWidgetSnapshotForConfigSave(this@WidgetConfigActivity)
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) { widgetStore.save(widgetId, config) }
                            val update = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                                .setComponent(provider)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
                            sendBroadcast(update)
                            val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            setResult(Activity.RESULT_OK, resultIntent)
                            saveToast?.cancel()
                            saveToast = Toast.makeText(this@WidgetConfigActivity, "Tersimpan", Toast.LENGTH_SHORT)
                            saveToast?.show()
                            finishAndRemoveTask()
                        }
                    }
                )
            }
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
    val isMatrix = showsCompanionMetricsConfiguration(provider.className)
    val isBento = showsBentoPreviewSimulation(provider.className)
    var bentoPreviewMode by remember(widgetId) { mutableStateOf(BentoDeckPreviewMode.EMPTY) }
    val minimumMetrics = if (isMatrix) 2 else 1
    val maximumMetrics = if (isMatrix) 4 else 2
    val metricSnackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Keep the preview and sticky Save action inside system-safe bounds on edge-to-edge Android.
    Column(
        Modifier.fillMaxSize()
            .background(Color(WidgetStyleResolver.DARK_GRAPHITE))
            .safeDrawingPadding()
    ) {
        Row(
            Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color(WidgetStyleResolver.TEXT_LIGHT))
            }
            Text(title, color = Color(WidgetStyleResolver.TEXT_LIGHT), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }

        // Sticky preview uses a fully opaque surface; settings text must never bleed through it.
        Column(
            Modifier.fillMaxWidth().background(Color(WidgetStyleResolver.DARK_GRAPHITE))
                .padding(horizontal = 12.dp).padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (requiresDualWallpaperPreviews(provider.className, style) ||
                provider.className == TelemetryMatrixWidgetProvider::class.java.name
            ) {
                if (provider.className == TelemetryMatrixWidgetProvider::class.java.name) {
                    Row(
                        Modifier.fillMaxWidth().height(MATRIX_DUAL_PREVIEW_HEIGHT_DP.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetPreviewCard(
                            config, snapshot, WidgetStyleResolver.LIGHT_WALLPAPER_BACKDROP,
                            "LIGHT WALLPAPER", provider, widgetId, bentoPreviewMode,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        WidgetPreviewCard(
                            config, snapshot, WidgetStyleResolver.DARK_WALLPAPER_BACKDROP,
                            "DARK WALLPAPER", provider, widgetId, bentoPreviewMode,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                } else {
                    WidgetPreviewCard(config, snapshot, WidgetStyleResolver.LIGHT_WALLPAPER_BACKDROP, "LIGHT WALLPAPER", provider, widgetId, bentoPreviewMode)
                    WidgetPreviewCard(config, snapshot, WidgetStyleResolver.DARK_WALLPAPER_BACKDROP, "DARK WALLPAPER", provider, widgetId, bentoPreviewMode)
                }
            } else {
                WidgetPreviewCard(config, snapshot, style.palette.background, "", provider, widgetId, bentoPreviewMode)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 84.dp),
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
                    if (config.backgroundOpacityPercent < 40) {
                        Text("Scrim kontras halus aktif saat opacity di bawah 40%.", color = Color(WidgetStyleResolver.TEXT_MUTED), fontSize = 11.sp)
                    } else {
                        Text("Polarity teks tetap deterministik saat opacity disesuaikan.", color = Color(WidgetStyleResolver.TEXT_MUTED), fontSize = 11.sp)
                    }
                }
            }
            item {
                if (isMatrix) ConfigSection("METRIK PENDAMPING · PILIH 2–4") {
                    val allowedMetrics = WidgetMetric.activeMetrics
                    val activeOrder = config.metricOrder.filter { it in allowedMetrics }
                    val activeCount = config.visibleMetrics.count { it in allowedMetrics }
                    activeOrder.forEachIndexed { index, metric ->
                        val visible = metric in config.visibleMetrics
                        val cannotDisable = visible && activeCount <= minimumMetrics
                        val cannotEnable = !visible && activeCount >= maximumMetrics
                        val toggleMetric = {
                            when {
                                cannotDisable -> scope.launch {
                                    metricSnackbar.showSnackbar(
                                        message = "Minimal $minimumMetrics metrik harus tetap aktif",
                                        duration = SnackbarDuration.Short
                                    )
                                }
                                cannotEnable -> scope.launch {
                                    metricSnackbar.showSnackbar(
                                        message = "Maksimal $maximumMetrics metrik untuk widget ini",
                                        duration = SnackbarDuration.Short
                                    )
                                }
                                else -> {
                                    val next = if (visible) config.visibleMetrics - metric else config.visibleMetrics + metric
                                    onConfigChange(config.copy(visibleMetrics = next))
                                }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(8.dp))
                                .toggleable(value = visible, role = Role.Checkbox, onValueChange = { toggleMetric() }).padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = visible,
                                enabled = !cannotDisable,
                                onCheckedChange = null,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(metric.label, Modifier.weight(1f), color = Color(WidgetStyleResolver.TEXT_LIGHT), fontSize = 12.sp, maxLines = 1)
                            if (cannotDisable) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Jumlah minimum metrik tercapai", tint = Color(WidgetStyleResolver.TEXT_MUTED), modifier = Modifier.size(16.dp).padding(end = 2.dp))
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
                    Text(
                        "Pilih 2–4 metrik pendamping yang benar-benar ingin ditampilkan.",
                        color = Color(WidgetStyleResolver.TEXT_MUTED), fontSize = 10.sp
                    )
                }
            }
            item {
                ConfigSection("BINGKAI") {
                    ChoiceGrid(
                        items = listOf(
                            "List Tipis" to (config.frameStyle == WidgetFrameStyle.THEME_RIM),
                            "List Ganda" to (config.frameStyle == WidgetFrameStyle.DOUBLE_RIM),
                            "List Gradasi" to (config.frameStyle == WidgetFrameStyle.GRADIENT_RIM),
                            "Tanpa List" to (config.frameStyle == WidgetFrameStyle.NONE)
                        ),
                        onSelect = { index ->
                            val style = listOf(WidgetFrameStyle.THEME_RIM, WidgetFrameStyle.DOUBLE_RIM, WidgetFrameStyle.GRADIENT_RIM, WidgetFrameStyle.NONE)[index]
                            onConfigChange(config.copy(frameStyle = style))
                        }
                    )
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
            if (isBento) item {
                ConfigSection("SIMULASI PRATINJAU") {
                    ChoiceGrid(
                        items = BentoDeckPreviewMode.values().map { it.label to (bentoPreviewMode == it) },
                        onSelect = { index -> bentoPreviewMode = BentoDeckPreviewMode.values()[index] }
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
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
    widgetId: Int,
    bentoPreviewMode: BentoDeckPreviewMode,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val darkWallpaperPreview = caption == "DARK WALLPAPER" && config.brightnessMode == WidgetBrightnessMode.LIGHT
    val lightWallpaperPreview = caption == "LIGHT WALLPAPER" && config.backgroundOpacityPercent < WidgetStyleResolver.LOW_OPACITY_THRESHOLD_PERCENT
    val previewConfig = when {
        darkWallpaperPreview -> config.copy(brightnessMode = WidgetBrightnessMode.FOLLOW_APP)
        lightWallpaperPreview -> config.copy(brightnessMode = WidgetBrightnessMode.LIGHT)
        else -> config
    }
    val previewSnapshot = when {
        darkWallpaperPreview -> snapshot.copy(palette = snapshot.palette.copy(
            background = WidgetStyleResolver.DARK_GRAPHITE, surface = WidgetStyleResolver.SURFACE_GRAPHITE,
            foreground = WidgetStyleResolver.TEXT_LIGHT, secondary = WidgetStyleResolver.TEXT_SECONDARY, isDark = true
        ))
        lightWallpaperPreview -> snapshot.copy(palette = snapshot.palette.copy(
            background = WidgetStyleResolver.LIGHT_WALLPAPER_BACKDROP, surface = 0xFFFFFFFF.toInt(),
            foreground = WidgetStyleResolver.TEXT_DARK, secondary = WidgetStyleResolver.TEXT_SECONDARY_LIGHT, isDark = false
        ))
        else -> snapshot
    }
    val remoteViews = remember(previewConfig, previewSnapshot, provider, widgetId, bentoPreviewMode) {
        val widgetProvider = when (provider.className) {
            PrecisionTelemetryWidgetProvider::class.java.name -> PrecisionTelemetryWidgetProvider()
            TacticalHudWidgetProvider::class.java.name -> TacticalHudWidgetProvider()
            TelemetryMatrixWidgetProvider::class.java.name -> TelemetryMatrixWidgetProvider()
            else -> BentoDeckWidgetProvider()
        }
        val views = when (provider.className) {
            BentoDeckWidgetProvider::class.java.name ->
                (widgetProvider as BentoDeckWidgetProvider).createPreviewRemoteViews(
                    context, previewSnapshot, widgetId, previewConfig, bentoPreviewMode
                )
            TelemetryMatrixWidgetProvider::class.java.name ->
                (widgetProvider as TelemetryMatrixWidgetProvider).createPreviewRemoteViews(
                    context, previewSnapshot, widgetId, previewConfig
                )
            else -> widgetProvider.createRemoteViews(context, previewSnapshot, widgetId, previewConfig)
        }
        widgetProvider.applyPreviewResizeScale(context, widgetId, views)
        views
    }
    val isDiagnostic = provider.className == TelemetryMatrixWidgetProvider::class.java.name
    val matrixDimensions = if (isDiagnostic) DiagnosticWidgetSizeResolver.dimensions(context, widgetId) else null
    val previewHeight = widgetPreviewHeightDp(provider.className).dp
    Column(
        modifier.fillMaxWidth().background(Color(wallpaper), RoundedCornerShape(10.dp)).padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (caption.isNotBlank()) Text(caption, color = Color(WidgetStyleResolver.TEXT_SLATE), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        if (isDiagnostic) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val dimensions = requireNotNull(matrixDimensions)
                val resolvedHeight = maxWidth *
                    (dimensions.heightDp.toFloat() / dimensions.widthDp.coerceAtLeast(1))
                Box(Modifier.fillMaxWidth().height(resolvedHeight)) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { FrameLayout(context) },
                        update = { host ->
                            host.removeAllViews()
                            host.addView(remoteViews.apply(context, host))
                        }
                    )
                    DiagnosticDividerPreview(
                        config = previewConfig,
                        snapshot = previewSnapshot,
                        widgetId = widgetId,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxWidth().height(previewHeight)) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { FrameLayout(context) },
                    update = { host ->
                        host.removeAllViews()
                        host.addView(remoteViews.apply(context, host))
                    }
                )
            }
        }
    }
}


@Composable
private fun DiagnosticDividerPreview(
    config: WidgetConfig,
    snapshot: StoredWidgetSnapshot,
    widgetId: Int,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val dimensions = DiagnosticWidgetSizeResolver.dimensions(context, widgetId)
    val footprint = DiagnosticWidgetSizeResolver.footprint(dimensions.widthDp)
    val metrics = config.orderedVisibleMetrics().take(4)
    val colors = DiagnosticWidgetStyleResolver.resolve(
        config, snapshot.palette, snapshot.telemetry.temperatureCelsius
    )
    val visible = config.frameStyle != WidgetFrameStyle.NONE
    Canvas(modifier.alpha(if (visible) 1f else 0f)) {
        val doubleRim = config.frameStyle == WidgetFrameStyle.DOUBLE_RIM
        val topInset = if (doubleRim) 4.dp.toPx() else 0f
        val bottomInset = if (doubleRim) 6.dp.toPx() else 0f
        val horizontalInset = if (doubleRim) 4.dp.toPx() else 0f
        val outerMargin = 8.dp.toPx()
        val top = topInset + 22.dp.toPx() + 9.dp.toPx()
        val bottom = size.height - bottomInset - 22.dp.toPx() - 9.dp.toPx()
        val contentHeight = (bottom - top).coerceAtLeast(0f)
        val stroke = 1.dp.toPx()
        diagnosticDividerSegments(footprint, metrics.size).forEach { segment ->
            val tint = Color(colors.dividerColor)
            if (segment.vertical) {
                val x = size.width / 2f
                val startY = top + contentHeight * segment.startFraction
                val endY = top + contentHeight * segment.endFraction
                drawLine(
                    color = tint,
                    start = Offset(x, startY),
                    end = Offset(x, endY),
                    strokeWidth = stroke,
                    cap = StrokeCap.Butt
                )
            } else {
                val y = top + contentHeight * segment.startFraction
                drawLine(
                    color = tint,
                    start = Offset(outerMargin + horizontalInset + segment.insetStartDp.dp.toPx(), y),
                    end = Offset(size.width - outerMargin - horizontalInset - segment.insetEndDp.dp.toPx(), y),
                    strokeWidth = stroke,
                    cap = StrokeCap.Butt
                )
            }
        }
    }
}

/** Touches both timestamp stores consumed by the three footer-bearing widget renderers. */
internal fun touchWidgetSnapshotForConfigSave(context: android.content.Context): StoredWidgetSnapshot {
    val now = System.currentTimeMillis()
    WidgetSnapshotStore(context).touchSnapshotTimestamp(now)
    BluetoothAccessorySnapshotStore(context).touchSnapshotTimestamp(now)
    return WidgetSnapshotStore(context).readSnapshot()
}

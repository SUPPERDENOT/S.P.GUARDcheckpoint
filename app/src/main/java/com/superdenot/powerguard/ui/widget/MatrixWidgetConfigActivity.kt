package com.superdenot.powerguard.ui.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.superdenot.powerguard.data.ThemePreferences
import com.superdenot.powerguard.ui.widget.MatrixWidgetConfig.Companion.REQUIRED_METRICS

class MatrixWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }

        val store = MatrixWidgetConfigStore(this)
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val appPalette = WidgetPalette.fromTheme(ThemePreferences(this).read(), systemDark)
        setContent {
            MatrixWidgetConfigScreen(
                initial = store.read(widgetId),
                appPalette = appPalette,
                onCancel = {
                    setResult(Activity.RESULT_CANCELED)
                    finish()
                },
                onSave = { config ->
                    store.save(widgetId, config)
                    val appContext = this@MatrixWidgetConfigActivity
                    val snapshot = WidgetSnapshotStore(appContext).readSnapshot()
                    AppWidgetManager.getInstance(appContext).updateAppWidget(
                        widgetId,
                        TelemetryMatrixWidgetProvider().createRemoteViews(appContext, snapshot, widgetId)
                    )
                    setResult(
                        Activity.RESULT_OK,
                        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    )
                    finish()
                }
            )
        }
    }
}

@Composable
private fun MatrixWidgetConfigScreen(
    initial: MatrixWidgetConfig,
    appPalette: WidgetPalette,
    onCancel: () -> Unit,
    onSave: (MatrixWidgetConfig) -> Unit
) {
    var theme by remember { mutableStateOf(initial.theme) }
    var preset by remember { mutableStateOf(initial.preset) }
    var metrics by remember { mutableStateOf(initial.normalized().visibleMetrics) }
    val palette = MatrixWidgetStyleResolver.resolve(theme, appPalette)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = Color(palette.accent),
            onPrimary = Color(palette.accentForeground),
            background = Color(palette.background),
            onBackground = Color(palette.foreground),
            surface = Color(palette.surface),
            onSurface = Color(palette.foreground),
            outline = Color(palette.outline)
        )
    } else {
        lightColorScheme(
            primary = Color(palette.accent),
            onPrimary = Color(palette.accentForeground),
            background = Color(palette.background),
            onBackground = Color(palette.foreground),
            surface = Color(palette.surface),
            onSurface = Color(palette.foreground),
            outline = Color(palette.outline)
        )
    }

    MaterialTheme(colorScheme = colorScheme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(palette.background))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Konfigurasi Telemetry Matrix", style = MaterialTheme.typography.titleLarge, color = Color(palette.foreground))
            Text(
                "Pilih permukaan dan metrik. Status Baterai serta Arus Baterai selalu dipertahankan.",
                color = Color(palette.secondary)
            )

            Text("Tema / permukaan", style = MaterialTheme.typography.titleMedium, color = Color(palette.foreground))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MatrixWidgetTheme.values().toList().chunked(2).forEach { options ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { option ->
                            FilterChip(
                                selected = theme == option,
                                onClick = { theme = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            }

            Text("Preset metrik", style = MaterialTheme.typography.titleMedium, color = Color(palette.foreground))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = preset == MatrixWidgetPreset.TWO,
                    onClick = {
                        preset = MatrixWidgetPreset.TWO
                        metrics = REQUIRED_METRICS
                    }
                )
                Text("2 metrik", color = Color(palette.foreground))
                Spacer(Modifier.width(8.dp))
                RadioButton(
                    selected = preset == MatrixWidgetPreset.THREE_TO_FOUR,
                    onClick = {
                        preset = MatrixWidgetPreset.THREE_TO_FOUR
                        if (metrics.size < 3) metrics = metrics + MatrixMetric.TEMPERATURE_C
                    }
                )
                Text("3–4 metrik", color = Color(palette.foreground))
            }

            if (preset == MatrixWidgetPreset.THREE_TO_FOUR) {
                Text("Metrik tambahan", style = MaterialTheme.typography.titleMedium, color = Color(palette.foreground))
                MatrixMetric.values().filterNot { it in REQUIRED_METRICS }.forEach { metric ->
                    val checked = metric in metrics
                    val enabled = if (checked) metrics.size > 3 else metrics.size < 4
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            enabled = enabled,
                            onCheckedChange = { selected ->
                                val next = if (selected) metrics + metric else metrics - metric
                                if (next.size in 3..4) metrics = next
                            }
                        )
                        Text(metric.label, color = Color(palette.foreground))
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(palette.surface),
                contentColor = Color(palette.foreground),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(palette.outline))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("PRATINJAU", style = MaterialTheme.typography.labelMedium, color = Color(palette.secondary))
                    MatrixMetric.values().filter { it in metrics }.forEach { metric ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(metric.label, color = Color(palette.secondary))
                            Text("—", color = Color(palette.foreground))
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Batal") }
                Button(
                    onClick = { onSave(MatrixWidgetConfig(theme, preset, metrics).normalized()) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Simpan") }
            }
        }
    }
}

package com.superdenot.powerguard.ui.benchmark

import android.app.Activity
import android.content.ContextWrapper
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.superdenot.powerguard.data.repository.ChargerProfile
import com.superdenot.powerguard.data.repository.ChargerProfileStore
import com.superdenot.powerguard.domain.benchmark.CHARGER_BENCHMARK_DURATION_MS
import com.superdenot.powerguard.domain.benchmark.CHARGER_BENCHMARK_SAMPLE_INTERVAL_MS
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkAbortReason
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkEvaluator
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkLifecycle
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkLifecycleState
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkPhase
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkSample
import com.superdenot.powerguard.domain.benchmark.ChargerBenchmarkResult
import com.superdenot.powerguard.domain.model.LiveBatteryState
import com.superdenot.powerguard.ui.components.infoLongPress
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChargerBenchmarkEntryCard(
    topProfile: ChargerProfile?,
    onOpen: () -> Unit,
    onInfo: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .infoLongPress(onLongPress = onInfo),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Benchmark Charger & Kabel",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "Uji & bandingkan performa charger",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.96f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "benchmarkStartPressScale"
                )
                val actionShape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                        .clip(actionShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            role = Role.Button,
                            onClick = onOpen
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(30.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(actionShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                            .border(1.dp, MaterialTheme.colorScheme.primary, actionShape)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Mulai",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            if (topProfile != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("#1", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        Text(topProfile.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Sustained " + "%.2f W · Peak %.2f W".format(Locale.US, topProfile.sustainedPowerW, topProfile.peakPowerW), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ChargerBenchmarkSheet(
    visible: Boolean,
    initialState: LiveBatteryState,
    readSnapshot: suspend () -> LiveBatteryState,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val profiles by ChargerProfileStore.observe(context).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var phaseState by remember { mutableStateOf(ChargerBenchmarkLifecycleState()) }
    val latestFlowState by rememberUpdatedState(initialState)
    var latestState by remember { mutableStateOf(initialState) }
    var startingSoc by remember { mutableStateOf(initialState.level) }
    val samples = remember { mutableStateListOf<ChargerBenchmarkSample>() }
    var result by remember { mutableStateOf<ChargerBenchmarkResult?>(null) }
    var elapsedMs by remember { mutableStateOf(0L) }
    var showInfo by remember { mutableStateOf(false) }
    var showSave by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<ChargerProfile?>(null) }
    var previousCharging by remember { mutableStateOf(initialState.isCharging) }
    var settlingTransitionElapsedMs by remember { mutableStateOf(0L) }

    fun sampleFrom(state: LiveBatteryState, elapsed: Long) = ChargerBenchmarkSample(
        elapsedMs = elapsed,
        currentMa = if (state.isCurrentAvailable) state.currentMa else 0,
        voltageMv = if (state.isVoltageAvailable) state.voltageMv else 0,
        temperatureCelsius = state.tempCelsius.takeIf { state.isTemperatureAvailable },
        isCharging = state.isChargingStatusAvailable && state.isCharging
    )

    fun startTest(state: LiveBatteryState) {
        samples.clear()
        result = null
        elapsedMs = 0L
        startingSoc = if (state.isLevelAvailable) state.level else 0
        phaseState = ChargerBenchmarkLifecycle.start(ChargerBenchmarkLifecycleState(), SystemClock.elapsedRealtime())
        settlingTransitionElapsedMs = if (previousCharging) -3_000L else 0L
        sampleFrom(state, 0L).let { if (ChargerBenchmarkEvaluator.shouldRecord(it, settlingTransitionElapsedMs)) samples += it }
        previousCharging = state.isCharging
    }

    val armed = phaseState.phase == ChargerBenchmarkPhase.IDLE && !latestState.isCharging
    val running = phaseState.phase == ChargerBenchmarkPhase.RUNNING
    val ready = phaseState.phase == ChargerBenchmarkPhase.IDLE && latestState.isCharging
    val keepScreenOn = armed || running
    val view = LocalView.current
    DisposableEffect(keepScreenOn, view) {
        val activity = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull()
        val window = activity?.window
        val wasAlreadySet = (window?.attributes?.flags?.and(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) ?: 0) != 0
        if (keepScreenOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            if (keepScreenOn && !wasAlreadySet) window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(lifecycleOwner, phaseState.phase) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && phaseState.phase == ChargerBenchmarkPhase.RUNNING) {
                phaseState = ChargerBenchmarkLifecycle.appStopped(phaseState)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(phaseState.phase, visible) {
        while (visible && (phaseState.phase == ChargerBenchmarkPhase.IDLE || phaseState.phase == ChargerBenchmarkPhase.RUNNING)) {
            val snapshot = runCatching { readSnapshot() }.getOrElse { latestFlowState }
            latestState = snapshot
            val now = SystemClock.elapsedRealtime()
            when (phaseState.phase) {
                ChargerBenchmarkPhase.IDLE -> {
                    if (ChargerBenchmarkLifecycle.shouldAutoStart(previousCharging, snapshot.isChargingStatusAvailable && snapshot.isCharging)) {
                        startTest(snapshot)
                    } else if (snapshot.isChargingStatusAvailable) {
                        previousCharging = snapshot.isCharging
                    }
                }
                ChargerBenchmarkPhase.RUNNING -> {
                    val started = phaseState.startedAtElapsedMs ?: now
                    val elapsed = (now - started).coerceAtLeast(0L)
                    elapsedMs = elapsed.coerceAtMost(CHARGER_BENCHMARK_DURATION_MS)
                    if (elapsed >= CHARGER_BENCHMARK_DURATION_MS) {
                        val evaluated = ChargerBenchmarkEvaluator.evaluate(samples.toList(), startingSoc)
                        result = evaluated
                        phaseState = ChargerBenchmarkLifecycle.complete(phaseState, now, evaluated)
                        break
                    }
                    if (!snapshot.isChargingStatusAvailable || !snapshot.isCharging) {
                        phaseState = ChargerBenchmarkLifecycle.observeCharging(phaseState, false)
                        break
                    }
                    sampleFrom(snapshot, elapsed).let { if (ChargerBenchmarkEvaluator.shouldRecord(it, settlingTransitionElapsedMs)) samples += it }
                }
                else -> break
            }
            delay(CHARGER_BENCHMARK_SAMPLE_INTERVAL_MS)
        }
    }

    val remainingSeconds = ((CHARGER_BENCHMARK_DURATION_MS - elapsedMs).coerceAtLeast(0L) / 1_000L).toInt()
    val scrollState = rememberScrollState()
    Dialog(
        onDismissRequest = { if (!running) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = !running, dismissOnBackPress = !running)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 0.dp
        ) {
            Column(Modifier.fillMaxWidth().heightIn(max = 760.dp)) {
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 10.dp, end = 8.dp, bottom = 8.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Benchmark Charger & Kabel",
                                modifier = Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showInfo = true
                                    }
                                    .semantics {
                                        contentDescription = "Informasi benchmark"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                InfoGlyphBadge()
                            }
                        }
                        Text(
                            "Pengukuran daya dan arus pada sisi baterai",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(scrollState).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when {
                        armed -> {
                            Text("Siaga Colok · Auto-Start", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Menunggu Kabel Dicolok...", style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), maxLines = 1, softWrap = false)
                            }
                        }
                        ready -> Button(
                            onClick = { startTest(latestState) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Mulai Uji 30 Detik", style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), maxLines = 1, softWrap = false)
                        }
                        running -> {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Pengujian berlangsung", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("%02d dtk".format(remainingSeconds), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { (elapsedMs.toFloat() / CHARGER_BENCHMARK_DURATION_MS).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            InstrumentGrid(
                                listOf(
                                    "Daya Puncak" to "%.2f W".format(Locale.US, samples.maxOfOrNull { it.intakePowerW } ?: 0.0),
                                    "Daya Live" to "%.2f W".format(Locale.US, sampleFrom(latestState, elapsedMs).intakePowerW),
                                    "Arus mA" to if (latestState.isCurrentAvailable) latestState.currentMa.toString() + " mA" else "—",
                                    "Tegangan · Suhu" to (if (latestState.isVoltageAvailable) "%.2f V".format(Locale.US, latestState.voltageMv / 1000.0) else "—") +
                                        " · " + (if (latestState.isTemperatureAvailable) "%.1f°C".format(Locale.US, latestState.tempCelsius) else "—")
                                )
                            )
                            OutlinedButton(
                                onClick = { phaseState = phaseState.copy(phase = ChargerBenchmarkPhase.ABORTED, abortReason = ChargerBenchmarkAbortReason.USER_CANCELLED) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Batalkan Uji", style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), maxLines = 1, softWrap = false)
                            }
                        }
                        phaseState.phase == ChargerBenchmarkPhase.ABORTED -> {
                            val reason = when (phaseState.abortReason) {
                                ChargerBenchmarkAbortReason.CHARGER_DISCONNECTED -> "Pengujian Dihentikan · Charger Terlepas"
                                ChargerBenchmarkAbortReason.USER_CANCELLED -> "Pengujian Dibatalkan"
                                else -> "Pengujian Dihentikan · Aplikasi Ditinggalkan"
                            }
                            Text(reason, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Button(
                                onClick = {
                                    phaseState = ChargerBenchmarkLifecycle.retry()
                                    samples.clear()
                                    result = null
                                    previousCharging = latestState.isCharging
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Coba Lagi", style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), maxLines = 1, softWrap = false)
                            }
                        }
                        phaseState.phase == ChargerBenchmarkPhase.COMPLETED && result != null -> {
                            Text(result!!.verdict.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            InstrumentGrid(
                                listOf(
                                    "Sustained / Peak" to "%.2f / %.2f W".format(Locale.US, result!!.sustainedPowerW, result!!.peakPowerW),
                                    "Arus" to result!!.sustainedCurrentMa.toString() + " / " + result!!.peakCurrentMa + " mA",
                                    "Voltage Spread" to result!!.voltageSpreadMv.toString() + " mV",
                                    "Stabilitas" to result!!.currentStabilityPercent.toString() + "%"
                                )
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        phaseState = ChargerBenchmarkLifecycle.retry()
                                        samples.clear()
                                        result = null
                                        previousCharging = latestState.isCharging
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text("Uji Ulang", style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), maxLines = 1, softWrap = false)
                                }
                                Button(
                                    onClick = { showSave = true; saveName = "" },
                                    enabled = !phaseState.isSaved,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(if (phaseState.isSaved) "Tersimpan ✓" else "Simpan Profil", style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    if (phaseState.phase == ChargerBenchmarkPhase.IDLE) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Panduan singkat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "1. Siapkan charger dan kabel yang ingin dibandingkan.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp)
                            )
                            Text(
                                "2. Colokkan charger untuk auto-start, atau mulai saat sudah terhubung.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp)
                            )
                            Text(
                                "3. Biarkan pengujian berjalan 30 detik; gunakan charger yang sama untuk perbandingan.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp)
                            )
                        }
                    }
                    Text("Leaderboard · Maksimal 8 profil", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (profiles.isEmpty()) Text("Belum ada profil tersimpan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else profiles.forEachIndexed { index, profile -> ProfileRow(profile, index + 1) { deleteTarget = profile } }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp, end = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, enabled = !running, modifier = Modifier.heightIn(min = 48.dp)) { Text("Tutup") }
                }
            }
        }
    }

    if (showInfo) AlertDialog(
        onDismissRequest = { showInfo = false },
        title = { Text("Tentang Benchmark") },
        text = { Text("Peak menangkap lonjakan awal. Sustained adalah trimmed mean yang mengurangi pengaruh 15% sampel tertinggi dan terendah. Untuk perbandingan lebih adil, mulai di bawah 50% SoC dan gunakan charger yang sama. Layar aktif selama pengujian dapat menambah beban dan panas; label suhu adalah indikasi, bukan bukti throttling Android.") },
        confirmButton = { TextButton(onClick = { showInfo = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Mengerti") } }
    )

    if (showSave && result != null) AlertDialog(
        onDismissRequest = { showSave = false },
        title = { Text("Simpan Profil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Charger Utama", "Kabel Cadangan", "Powerbank").forEach { quick ->
                        AssistChip(onClick = { saveName = quick }, label = { Text(quick, maxLines = 1) })
                    }
                }
                OutlinedTextField(
                    value = saveName,
                    onValueChange = { saveName = it.take(ChargerProfileStore.MAX_NAME_LENGTH) },
                    label = { Text("Nama profil") },
                    singleLine = true,
                    supportingText = { Text(saveName.length.toString() + "/28") }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = saveName.isNotBlank(),
                onClick = {
                    val finalResult = result ?: return@TextButton
                    scope.launch {
                        ChargerProfileStore.save(context, saveName, finalResult)
                        phaseState = ChargerBenchmarkLifecycle.markSaved(phaseState)
                        showSave = false
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = { showSave = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Batal") } }
    )

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Konfirmasi Penghapusan") },
            text = { Text("Hapus profil “" + target.name + "”? Tindakan ini tidak dapat dibatalkan.") },
            confirmButton = {
                TextButton(
                    onClick = { scope.launch { ChargerProfileStore.delete(context, target.id); deleteTarget = null } },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Ya, Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Batal") } }
        )
    }
}

@Composable
private fun InstrumentGrid(items: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { (label, value) ->
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileRow(profile: ChargerProfile, rank: Int, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("#" + rank, modifier = Modifier.width(26.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(profile.name, modifier = Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (profile.startingSocPercent > 50) "SoC " + profile.startingSocPercent + "% · Terbatas PMIC"
                        else "SoC " + profile.startingSocPercent + "%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (profile.startingSocPercent > 50) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "S %.2f W / P %.2f W · %d / %d mA".format(Locale.US, profile.sustainedPowerW, profile.peakPowerW, profile.sustainedCurrentMa, profile.peakCurrentMa),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "ΔV %d mV · Stabil %d%% · ΔT %+.1f°C".format(Locale.US, profile.voltageSpreadMv, profile.stabilityPercent, profile.temperatureDeltaCelsius),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    profile.verdictLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Delete, contentDescription = "Hapus profil " + profile.name, tint = MaterialTheme.colorScheme.error)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun InfoGlyphBadge(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.size(13.5.dp)) {
        drawCircle(color = primary.copy(alpha = 0.08f))
        drawCircle(
            color = primary.copy(alpha = 0.80f),
            radius = (size.minDimension - 1.dp.toPx()) / 2f,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = primary,
            radius = 0.9.dp.toPx(),
            center = Offset(size.width / 2f, size.height * 0.31f)
        )
        drawLine(
            color = primary,
            start = Offset(size.width / 2f, size.height * 0.47f),
            end = Offset(size.width / 2f, size.height * 0.72f),
            strokeWidth = 1.35.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

package com.example.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.FeelingType
import com.example.data.KegelRoutine
import com.example.data.PracticePhase
import com.example.data.RoutineCatalog
import com.example.i18n.AppStrings
import com.example.i18n.stringsFor
import com.example.ui.components.FeelingSelectorRow
import com.example.ui.components.LotusTrainerCanvas
import com.example.ui.components.SoftCard
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.ceil

@Composable
fun PracticeScreen(
    selectedRoutine: KegelRoutine,
    language: AppLanguage,
    strings: AppStrings,
    showSecondarySubtitle: Boolean,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    isSaving: Boolean,
    onSelectRoutine: (KegelRoutine) -> Unit,
    onToggleSecondarySubtitle: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onSaveSession: (KegelRoutine, Int, Int, FeelingType, String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val secondaryStrings = stringsFor(language.other())
    val haptic = LocalHapticFeedback.current

    var activeRoutine by remember(selectedRoutine.id) { mutableStateOf(selectedRoutine) }
    var customizerOpen by remember { mutableStateOf(false) }

    var phase by remember { mutableStateOf(PracticePhase.READY) }
    var isRunning by remember { mutableStateOf(false) }
    var currentRep by remember { mutableIntStateOf(1) }
    var phaseElapsedMs by remember { mutableLongStateOf(0L) }
    var totalElapsedMs by remember { mutableLongStateOf(0L) }
    var completedReps by remember { mutableIntStateOf(0) }
    var showCompletionDialog by remember { mutableStateOf(false) }

    val toneGenerator = remember {
        try {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 28)
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            try {
                toneGenerator?.release()
            } catch (_: Exception) {
                // Ignore safe release failures
            }
        }
    }

    fun playPhaseCue(newPhase: PracticePhase) {
        if (hapticsEnabled) {
            when (newPhase) {
                PracticePhase.SQUEEZE -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                PracticePhase.HOLD -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                PracticePhase.RELAX -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                PracticePhase.COMPLETE -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                PracticePhase.READY -> Unit
            }
        }
        if (soundEnabled) {
            try {
                when (newPhase) {
                    PracticePhase.SQUEEZE -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
                    PracticePhase.HOLD -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 70)
                    PracticePhase.RELAX -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 120)
                    PracticePhase.COMPLETE -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 200)
                    PracticePhase.READY -> Unit
                }
            } catch (_: Exception) {
                // Safe audio fallback
            }
        }
    }

    fun currentPhaseDurationMs(p: PracticePhase): Long = when (p) {
        PracticePhase.SQUEEZE -> activeRoutine.squeezeSeconds * 1000L
        PracticePhase.HOLD -> activeRoutine.holdSeconds * 1000L
        PracticePhase.RELAX -> activeRoutine.relaxSeconds * 1000L
        else -> 1000L
    }

    fun resetSession(newRoutine: KegelRoutine = activeRoutine) {
        activeRoutine = newRoutine
        isRunning = false
        phase = PracticePhase.READY
        currentRep = 1
        phaseElapsedMs = 0L
        totalElapsedMs = 0L
        completedReps = 0
        showCompletionDialog = false
    }

    fun advancePhase() {
        phaseElapsedMs = 0L
        when (phase) {
            PracticePhase.READY -> {
                phase = PracticePhase.SQUEEZE
                playPhaseCue(PracticePhase.SQUEEZE)
            }
            PracticePhase.SQUEEZE -> {
                if (activeRoutine.holdSeconds > 0) {
                    phase = PracticePhase.HOLD
                    playPhaseCue(PracticePhase.HOLD)
                } else {
                    phase = PracticePhase.RELAX
                    playPhaseCue(PracticePhase.RELAX)
                }
            }
            PracticePhase.HOLD -> {
                phase = PracticePhase.RELAX
                playPhaseCue(PracticePhase.RELAX)
            }
            PracticePhase.RELAX -> {
                completedReps = currentRep
                if (currentRep >= activeRoutine.reps) {
                    phase = PracticePhase.COMPLETE
                    isRunning = false
                    playPhaseCue(PracticePhase.COMPLETE)
                    showCompletionDialog = true
                } else {
                    currentRep += 1
                    phase = PracticePhase.SQUEEZE
                    playPhaseCue(PracticePhase.SQUEEZE)
                }
            }
            PracticePhase.COMPLETE -> {
                isRunning = false
            }
        }
    }

    // Smooth 50ms phase ticker
    LaunchedEffect(isRunning, phase, activeRoutine) {
        if (!isRunning || phase == PracticePhase.READY || phase == PracticePhase.COMPLETE) return@LaunchedEffect
        val tickMs = 50L
        while (isRunning) {
            delay(tickMs)
            phaseElapsedMs += tickMs
            totalElapsedMs += tickMs
            if (phaseElapsedMs >= currentPhaseDurationMs(phase)) {
                advancePhase()
                break
            }
        }
    }

    val phaseDurationMs = currentPhaseDurationMs(phase).coerceAtLeast(1L)
    val phaseProgress = if (phase == PracticePhase.READY) 0f
    else (phaseElapsedMs.toFloat() / phaseDurationMs.toFloat()).coerceIn(0f, 1f)
    val secondsRemaining = ceil((phaseDurationMs - phaseElapsedMs).coerceAtLeast(0L) / 1000.0).toInt()

    val primaryPhaseTitle = when (phase) {
        PracticePhase.READY -> strings.readyTitle
        PracticePhase.SQUEEZE -> strings.squeezePhaseTitle
        PracticePhase.HOLD -> strings.holdPhaseTitle
        PracticePhase.RELAX -> strings.relaxPhaseTitle
        PracticePhase.COMPLETE -> strings.completePhaseTitle
    }
    val primaryPhaseCue = when (phase) {
        PracticePhase.READY -> strings.readyCue
        PracticePhase.SQUEEZE -> strings.squeezeCue
        PracticePhase.HOLD -> strings.holdCue
        PracticePhase.RELAX -> strings.relaxCue
        PracticePhase.COMPLETE -> strings.completeCue
    }
    val secondaryPhaseTitle = when (phase) {
        PracticePhase.READY -> secondaryStrings.readyTitle
        PracticePhase.SQUEEZE -> secondaryStrings.squeezePhaseTitle
        PracticePhase.HOLD -> secondaryStrings.holdPhaseTitle
        PracticePhase.RELAX -> secondaryStrings.relaxPhaseTitle
        PracticePhase.COMPLETE -> secondaryStrings.completePhaseTitle
    }
    val primaryPhasePurpose = when (phase) {
        PracticePhase.READY -> strings.readyPurpose
        PracticePhase.SQUEEZE -> strings.squeezePurpose
        PracticePhase.HOLD -> strings.holdPurpose
        PracticePhase.RELAX -> strings.relaxPurpose
        PracticePhase.COMPLETE -> strings.completePurpose
    }
    val secondaryPhasePurpose = when (phase) {
        PracticePhase.READY -> secondaryStrings.readyPurpose
        PracticePhase.SQUEEZE -> secondaryStrings.squeezePurpose
        PracticePhase.HOLD -> secondaryStrings.holdPurpose
        PracticePhase.RELAX -> secondaryStrings.relaxPurpose
        PracticePhase.COMPLETE -> secondaryStrings.completePurpose
    }
    val activePhaseAccent = when (phase) {
        PracticePhase.READY -> MaterialTheme.colorScheme.secondary
        PracticePhase.SQUEEZE -> MaterialTheme.colorScheme.primary
        PracticePhase.HOLD -> MaterialTheme.colorScheme.tertiary
        PracticePhase.RELAX -> MaterialTheme.colorScheme.secondary
        PracticePhase.COMPLETE -> MaterialTheme.colorScheme.tertiary
    }
    val breathChipText = when (phase) {
        PracticePhase.SQUEEZE -> strings.breathInCue
        PracticePhase.HOLD -> strings.breathSteadyCue
        PracticePhase.RELAX -> strings.breathOutCue
        else -> ""
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.practiceTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = { customizerOpen = !customizerOpen },
                    modifier = Modifier.testTag("toggle_rhythm_customizer")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = strings.customizeRhythm,
                        tint = if (customizerOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Routine quick selector row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoutineCatalog.routines.forEach { routine ->
                    val isSelected = activeRoutine.id == routine.id
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onSelectRoutine(routine)
                            resetSession(routine)
                        },
                        label = {
                            Text(
                                text = routine.title(language),
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("practice_chip_${routine.id}")
                    )
                }
            }

            // Expandable custom rhythm stepper card
            AnimatedVisibility(visible = customizerOpen) {
                SoftCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.customizeRhythm,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            RhythmStepper(
                                label = strings.squeezeLabel,
                                value = "${activeRoutine.squeezeSeconds}${strings.secondsShort}",
                                onMinus = {
                                    if (activeRoutine.squeezeSeconds > 1) {
                                        activeRoutine = activeRoutine.copy(squeezeSeconds = activeRoutine.squeezeSeconds - 1)
                                        if (phase != PracticePhase.READY) resetSession(activeRoutine)
                                    }
                                },
                                onPlus = {
                                    if (activeRoutine.squeezeSeconds < 12) {
                                        activeRoutine = activeRoutine.copy(squeezeSeconds = activeRoutine.squeezeSeconds + 1)
                                        if (phase != PracticePhase.READY) resetSession(activeRoutine)
                                    }
                                }
                            )
                            RhythmStepper(
                                label = strings.holdLabel,
                                value = "${activeRoutine.holdSeconds}${strings.secondsShort}",
                                onMinus = {
                                    if (activeRoutine.holdSeconds > 0) {
                                        activeRoutine = activeRoutine.copy(holdSeconds = activeRoutine.holdSeconds - 1)
                                        if (phase != PracticePhase.READY) resetSession(activeRoutine)
                                    }
                                },
                                onPlus = {
                                    if (activeRoutine.holdSeconds < 12) {
                                        activeRoutine = activeRoutine.copy(holdSeconds = activeRoutine.holdSeconds + 1)
                                        if (phase != PracticePhase.READY) resetSession(activeRoutine)
                                    }
                                }
                            )
                            RhythmStepper(
                                label = strings.relaxLabel,
                                value = "${activeRoutine.relaxSeconds}${strings.secondsShort}",
                                onMinus = {
                                    if (activeRoutine.relaxSeconds > 1) {
                                        activeRoutine = activeRoutine.copy(relaxSeconds = activeRoutine.relaxSeconds - 1)
                                        if (phase != PracticePhase.READY) resetSession(activeRoutine)
                                    }
                                },
                                onPlus = {
                                    if (activeRoutine.relaxSeconds < 12) {
                                        activeRoutine = activeRoutine.copy(relaxSeconds = activeRoutine.relaxSeconds + 1)
                                        if (phase != PracticePhase.READY) resetSession(activeRoutine)
                                    }
                                }
                            )
                            RhythmStepper(
                                label = strings.repsLabel,
                                value = "${activeRoutine.reps}",
                                onMinus = {
                                    if (activeRoutine.reps > 4) {
                                        activeRoutine = activeRoutine.copy(reps = activeRoutine.reps - 1)
                                    }
                                },
                                onPlus = {
                                    if (activeRoutine.reps < 24) {
                                        activeRoutine = activeRoutine.copy(reps = activeRoutine.reps + 1)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Rep progress indicator
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(Locale.US, strings.repProgressLabel, currentRep.coerceAtMost(activeRoutine.reps), activeRoutine.reps),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${activeRoutine.squeezeSeconds}${strings.secondsShort} · ${activeRoutine.holdSeconds}${strings.secondsShort} · ${activeRoutine.relaxSeconds}${strings.secondsShort}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val overallFraction = ((completedReps.toFloat() + if (phase == PracticePhase.SQUEEZE || phase == PracticePhase.HOLD || phase == PracticePhase.RELAX) 0.25f else 0f) / activeRoutine.reps.coerceAtLeast(1)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { overallFraction },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            // Signature Animated Lotus Trainer
            LotusTrainerCanvas(
                phase = phase,
                phaseProgress = phaseProgress,
                secondsRemaining = secondsRemaining,
                centerSubtitle = breathChipText,
                isRunning = isRunning,
                accessibilityLabel = "$primaryPhaseTitle $secondsRemaining"
            )

            // Phase Title + Bilingual Cue Card
            SoftCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = primaryPhaseTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    if (showSecondarySubtitle) {
                        Text(
                            text = secondaryPhaseTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = primaryPhaseCue,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = activePhaseAccent.copy(alpha = 0.11f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.trainsLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = activePhaseAccent
                            )
                            Text(
                                text = primaryPhasePurpose,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            if (showSecondarySubtitle) {
                                Text(
                                    text = secondaryPhasePurpose,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Sensory & Subtitle Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                TogglePill(
                    icon = Icons.Rounded.Vibration,
                    label = strings.hapticsToggle,
                    active = hapticsEnabled,
                    onClick = { onToggleHaptics(!hapticsEnabled) }
                )
                TogglePill(
                    icon = Icons.Rounded.VolumeUp,
                    label = strings.soundToggle,
                    active = soundEnabled,
                    onClick = { onToggleSound(!soundEnabled) }
                )
                TogglePill(
                    icon = Icons.Rounded.Subtitles,
                    label = strings.dualSubtitleToggle,
                    active = showSecondarySubtitle,
                    onClick = { onToggleSecondarySubtitle(!showSecondarySubtitle) }
                )
            }

            // Primary Playback Controls (48dp+ minimum targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(54.dp)
                ) {
                    IconButton(
                        onClick = { resetSession() },
                        modifier = Modifier.testTag("practice_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.restartButton,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = {
                        when (phase) {
                            PracticePhase.READY -> {
                                phase = PracticePhase.SQUEEZE
                                phaseElapsedMs = 0L
                                isRunning = true
                                playPhaseCue(PracticePhase.SQUEEZE)
                            }
                            PracticePhase.COMPLETE -> {
                                resetSession()
                                phase = PracticePhase.SQUEEZE
                                isRunning = true
                                playPhaseCue(PracticePhase.SQUEEZE)
                            }
                            else -> isRunning = !isRunning
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .size(76.dp)
                        .testTag("practice_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isRunning) strings.pauseButton else strings.startButton,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(54.dp)
                ) {
                    IconButton(
                        onClick = { if (phase != PracticePhase.COMPLETE) advancePhase() },
                        modifier = Modifier.testTag("practice_skip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = strings.skipButton,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (totalElapsedMs >= 10_000L && phase != PracticePhase.COMPLETE) {
                OutlinedButton(
                    onClick = {
                        isRunning = false
                        showCompletionDialog = true
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("practice_log_early_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = strings.finishEarlyButton)
                }
            }

            // Step-by-step routine purpose breakdown
            PhasePurposeBreakdownCard(
                routine = activeRoutine,
                activePhase = phase,
                strings = strings,
                secondaryStrings = secondaryStrings,
                showSecondarySubtitle = showSecondarySubtitle
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCompletionDialog) {
        SessionCompletionDialog(
            strings = strings,
            completedReps = completedReps.coerceAtLeast(1),
            durationSeconds = (totalElapsedMs / 1000L).toInt().coerceAtLeast(10),
            isSaving = isSaving,
            onDismiss = {
                showCompletionDialog = false
                if (phase == PracticePhase.COMPLETE) resetSession()
            },
            onSave = { feeling, note ->
                val repsToSave = completedReps.coerceAtLeast(1)
                val secToSave = (totalElapsedMs / 1000L).toInt().coerceAtLeast(10)
                onSaveSession(activeRoutine, repsToSave, secToSave, feeling, note) {
                    showCompletionDialog = false
                    resetSession()
                }
            }
        )
    }
}

@Composable
private fun PhasePurposeBreakdownCard(
    routine: KegelRoutine,
    activePhase: PracticePhase,
    strings: AppStrings,
    secondaryStrings: AppStrings,
    showSecondarySubtitle: Boolean
) {
    data class StepRow(
        val phase: PracticePhase,
        val title: String,
        val durationLabel: String,
        val purpose: String,
        val secondaryPurpose: String,
        val accent: androidx.compose.ui.graphics.Color
    )

    val steps = buildList {
        add(
            StepRow(
                phase = PracticePhase.SQUEEZE,
                title = strings.squeezePhaseTitle,
                durationLabel = "${routine.squeezeSeconds}${strings.secondsShort}",
                purpose = strings.squeezePurpose,
                secondaryPurpose = secondaryStrings.squeezePurpose,
                accent = MaterialTheme.colorScheme.primary
            )
        )
        if (routine.holdSeconds > 0) {
            add(
                StepRow(
                    phase = PracticePhase.HOLD,
                    title = strings.holdPhaseTitle,
                    durationLabel = "${routine.holdSeconds}${strings.secondsShort}",
                    purpose = strings.holdPurpose,
                    secondaryPurpose = secondaryStrings.holdPurpose,
                    accent = MaterialTheme.colorScheme.tertiary
                )
            )
        }
        add(
            StepRow(
                phase = PracticePhase.RELAX,
                title = strings.relaxPhaseTitle,
                durationLabel = "${routine.relaxSeconds}${strings.secondsShort}",
                purpose = strings.relaxPurpose,
                secondaryPurpose = secondaryStrings.relaxPurpose,
                accent = MaterialTheme.colorScheme.secondary
            )
        )
    }

    SoftCard(containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.phaseGuideTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            steps.forEachIndexed { idx, item ->
                val isCurrent = activePhase == item.phase
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) item.accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (isCurrent) BorderStroke(1.dp, item.accent.copy(alpha = 0.5f)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = item.accent.copy(alpha = 0.18f),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = item.accent
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) item.accent else MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = item.accent.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = item.durationLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = item.accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.purpose,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (showSecondarySubtitle) {
                                Text(
                                    text = item.secondaryPurpose,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RhythmStepper(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.primary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
            IconButton(onClick = onMinus) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Decrease $label",
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onPlus) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase $label",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TogglePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SessionCompletionDialog(
    strings: AppStrings,
    completedReps: Int,
    durationSeconds: Int,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (FeelingType, String) -> Unit
) {
    var selectedFeeling by remember { mutableStateOf(FeelingType.RELAXED) }
    var noteText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.sessionCompleteTitle,
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = strings.sessionCompleteSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$completedReps",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = strings.repsLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${durationSeconds}s",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = strings.todayProgressTitle.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = strings.howDidItFeel,
                    style = MaterialTheme.typography.titleSmall
                )
                FeelingSelectorRow(
                    selected = selectedFeeling,
                    strings = strings,
                    onSelect = { selectedFeeling = it }
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 300) noteText = it },
                    placeholder = {
                        Text(
                            text = strings.notePlaceholder,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedFeeling, noteText) },
                enabled = !isSaving,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("save_session_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(strings.saveSessionButton)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(strings.discardButton)
            }
        }
    )
}

package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.FeelingType
import com.example.data.ProgressSummary
import com.example.data.TrainingSession
import com.example.data.UiState
import com.example.i18n.AppStrings
import com.example.ui.components.FeelingSelectorRow
import com.example.ui.components.LanguagePillToggle
import com.example.ui.components.MonthlyHeatmapCalendar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftCard
import com.example.ui.components.WeeklyBarChart
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ProgressScreen(
    displayName: String,
    language: AppLanguage,
    strings: AppStrings,
    dailyGoal: Int,
    showSecondarySubtitle: Boolean,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    sessionsState: UiState<List<TrainingSession>>,
    summary: ProgressSummary,
    onDisplayNameChange: (String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onToggleSecondarySubtitle: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onEditSession: (String, FeelingType, String) -> Unit,
    onDeleteSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayCal = remember { Calendar.getInstance() }
    var shownYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var shownMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDateKey by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(todayCal.time))
    }

    var sessionToDelete by remember { mutableStateOf<TrainingSession?>(null) }
    var sessionToEdit by remember { mutableStateOf<TrainingSession?>(null) }

    val selectedDaySessions = summary.sessionsByDate[selectedDateKey].orEmpty()
    val allSessions = (sessionsState as? UiState.Success)?.data.orEmpty()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    text = strings.progressTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Summary KPI trio
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        value = "${summary.totalSessions}",
                        label = strings.totalSessionsLabel,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        value = "${summary.totalMinutes} ${strings.minUnit}",
                        label = strings.totalMinutesLabel,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        value = if (summary.totalSessions > 0) strings.feelingLabel(summary.dominantFeeling) else "—",
                        label = strings.avgFeelingLabel,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Error notice if stream failed
            if (sessionsState is UiState.Error) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.syncNoticeOffline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Weekly Bar Chart
            item {
                SoftCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.weeklyActivityTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        WeeklyBarChart(
                            days = summary.last7Days,
                            dailyGoal = dailyGoal
                        )
                    }
                }
            }

            // Interactive Monthly Calendar Heatmap
            item {
                SoftCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.monthlyCalendarTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (shownMonth == 0) {
                                            shownMonth = 11
                                            shownYear -= 1
                                        } else {
                                            shownMonth -= 1
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronLeft,
                                        contentDescription = "Previous month"
                                    )
                                }
                                Text(
                                    text = "${strings.monthNames[shownMonth]} $shownYear",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = {
                                        if (shownMonth == 11) {
                                            shownMonth = 0
                                            shownYear += 1
                                        } else {
                                            shownMonth += 1
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Next month"
                                    )
                                }
                            }
                        }

                        MonthlyHeatmapCalendar(
                            year = shownYear,
                            monthZeroIndexed = shownMonth,
                            sessionsByDate = summary.sessionsByDate,
                            selectedDateKey = selectedDateKey,
                            dayNamesShort = strings.dayNamesShort,
                            onSelectDate = { selectedDateKey = it }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                        Text(
                            text = String.format(Locale.US, strings.selectedDaySessionsTitle, selectedDateKey),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (selectedDaySessions.isEmpty()) {
                            Text(
                                text = strings.noSessionsOnDay,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                selectedDaySessions.forEach { s ->
                                    SessionHistoryCard(
                                        session = s,
                                        strings = strings,
                                        onEdit = { sessionToEdit = s },
                                        onDelete = { sessionToDelete = s }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Journal List
            item {
                SectionHeader(title = strings.recentHistoryTitle)
            }

            when (sessionsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                else -> {
                    if (allSessions.isEmpty()) {
                        item {
                            SoftCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = strings.emptyHistoryTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = strings.emptyHistoryDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(allSessions.take(15), key = { "hist_${it.id}" }) { session ->
                            SessionHistoryCard(
                                session = session,
                                strings = strings,
                                onEdit = { sessionToEdit = session },
                                onDelete = { sessionToDelete = session }
                            )
                        }
                    }
                }
            }

            // Preferences & Bilingual Settings
            item {
                SectionHeader(title = strings.preferencesTitle)
            }

            item {
                SoftCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.languageLabel,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            LanguagePillToggle(
                                selected = language,
                                onSelect = onLanguageChange
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.dailyGoalSettingLabel,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (dailyGoal > 1) onDailyGoalChange(dailyGoal - 1) }
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease goal")
                                }
                                Text(
                                    text = "$dailyGoal",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { if (dailyGoal < 10) onDailyGoalChange(dailyGoal + 1) }
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase goal")
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        SettingsSwitchRow(
                            label = strings.dualSubtitleToggle,
                            checked = showSecondarySubtitle,
                            onCheckedChange = onToggleSecondarySubtitle
                        )
                        SettingsSwitchRow(
                            label = strings.hapticsToggle,
                            checked = hapticsEnabled,
                            onCheckedChange = onToggleHaptics
                        )
                        SettingsSwitchRow(
                            label = strings.soundToggle,
                            checked = soundEnabled,
                            onCheckedChange = onToggleSound
                        )
                    }
                }
            }

            // Local Storage & Privacy Card (no login required)
            item {
                var editingName by remember { mutableStateOf(false) }
                var draftName by remember(displayName) { mutableStateOf(displayName) }

                SoftCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.syncedWithCloud,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.localStorageDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        if (editingName) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = draftName,
                                    onValueChange = { if (it.length <= 80) draftName = it },
                                    label = { Text(strings.displayNameLabel) },
                                    placeholder = { Text(strings.displayNamePlaceholder) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        onDisplayNameChange(draftName)
                                        editingName = false
                                    },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(strings.save)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = strings.displayNameLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = displayName.ifBlank { strings.defaultUserGreeting },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        draftName = displayName
                                        editingName = true
                                    },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.editAction)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    sessionToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            title = { Text(strings.deleteSessionTitle) },
            text = { Text(strings.deleteSessionConfirm) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSession(target.id)
                        sessionToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    sessionToEdit?.let { target ->
        EditReflectionDialog(
            session = target,
            strings = strings,
            onDismiss = { sessionToEdit = null },
            onSave = { feeling, note ->
                onEditSession(target.id, feeling, note)
                sessionToEdit = null
            }
        )
    }
}

@Composable
private fun KpiCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    SoftCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SessionHistoryCard(
    session: TrainingSession,
    strings: AppStrings,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    SoftCard(containerColor = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Spa,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = session.routineName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${session.dateKey} · ${session.completedRepsInt} ${strings.repsLabel.lowercase()} · ${session.durationSecondsInt}s",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = strings.feelingLabel(session.feelingType),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (!session.note.isNullOrBlank()) {
                    Text(
                        text = session.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = strings.editAction,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = strings.delete,
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun EditReflectionDialog(
    session: TrainingSession,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (FeelingType, String) -> Unit
) {
    var feeling by remember { mutableStateOf(session.feelingType) }
    var note by remember { mutableStateOf(session.note.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editNoteTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FeelingSelectorRow(
                    selected = feeling,
                    strings = strings,
                    onSelect = { feeling = it }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 300) note = it },
                    placeholder = { Text(strings.notePlaceholder) },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(feeling, note) }) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

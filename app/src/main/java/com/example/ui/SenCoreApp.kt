package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.InsertChartOutlined
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.InsertChart
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.SenCoreRepository
import com.example.data.UiState
import com.example.i18n.stringsFor
import com.example.ui.components.LanguagePillToggle
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ProgressScreen

private enum class SenCoreTab(
    val tag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("nav_home", Icons.Rounded.Home, Icons.Outlined.Home),
    PRACTICE("nav_practice", Icons.Rounded.Spa, Icons.Outlined.Spa),
    LEARN("nav_learn", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    PROGRESS("nav_progress", Icons.Rounded.InsertChart, Icons.Outlined.InsertChartOutlined)
}

@Composable
fun SenCoreApp() {
    val viewModel: SenCoreViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                SenCoreViewModel(repository = SenCoreRepository(app))
            }
        }
    )

    val language by viewModel.activeLanguage.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val selectedRoutine by viewModel.selectedRoutine.collectAsStateWithLifecycle()
    val summary by viewModel.progressSummary.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val dailyGoal = profile?.dailyGoalInt ?: 2
    val showSecondarySubtitle = profile?.showSecondarySubtitle ?: true
    val hapticsEnabled = profile?.hapticsEnabled ?: true
    val soundEnabled = profile?.soundEnabled ?: false
    val displayName = profile?.displayName.orEmpty()

    val strings = stringsFor(language)
    var currentTab by remember { mutableStateOf(SenCoreTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = currentTab != SenCoreTab.HOME) {
        currentTab = SenCoreTab.HOME
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                UserToast.SessionSaved -> strings.sessionSavedToast
                UserToast.SessionDeleted -> strings.sessionDeletedToast
                UserToast.SyncError -> strings.saveFailedToast
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                )
            },
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Spa,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    LanguagePillToggle(
                        selected = language,
                        onSelect = viewModel::updateLanguage
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        SenCoreTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            val label = when (tab) {
                                SenCoreTab.HOME -> strings.navToday
                                SenCoreTab.PRACTICE -> strings.navPractice
                                SenCoreTab.LEARN -> strings.navLearn
                                SenCoreTab.PROGRESS -> strings.navProgress
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        SenCoreTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            val label = when (tab) {
                                SenCoreTab.HOME -> strings.navToday
                                SenCoreTab.PRACTICE -> strings.navPractice
                                SenCoreTab.LEARN -> strings.navLearn
                                SenCoreTab.PROGRESS -> strings.navProgress
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        SenCoreTab.HOME -> HomeScreen(
                            displayName = displayName,
                            language = language,
                            strings = strings,
                            dailyGoal = dailyGoal,
                            summary = summary,
                            onStartRoutine = { routine ->
                                viewModel.selectRoutine(routine)
                                currentTab = SenCoreTab.PRACTICE
                            },
                            onOpenLearn = { currentTab = SenCoreTab.LEARN },
                            onOpenProgress = { currentTab = SenCoreTab.PROGRESS }
                        )
                        SenCoreTab.PRACTICE -> PracticeScreen(
                            selectedRoutine = selectedRoutine,
                            language = language,
                            strings = strings,
                            showSecondarySubtitle = showSecondarySubtitle,
                            hapticsEnabled = hapticsEnabled,
                            soundEnabled = soundEnabled,
                            isSaving = isSaving,
                            onSelectRoutine = viewModel::selectRoutine,
                            onToggleSecondarySubtitle = viewModel::updateSecondarySubtitle,
                            onToggleHaptics = viewModel::updateHaptics,
                            onToggleSound = viewModel::updateSound,
                            onSaveSession = viewModel::logCompletedSession
                        )
                        SenCoreTab.LEARN -> LearnScreen(strings = strings)
                        SenCoreTab.PROGRESS -> ProgressScreen(
                            displayName = displayName,
                            language = language,
                            strings = strings,
                            dailyGoal = dailyGoal,
                            showSecondarySubtitle = showSecondarySubtitle,
                            hapticsEnabled = hapticsEnabled,
                            soundEnabled = soundEnabled,
                            sessionsState = sessionsState,
                            summary = summary,
                            onDisplayNameChange = viewModel::updateDisplayName,
                            onLanguageChange = viewModel::updateLanguage,
                            onDailyGoalChange = viewModel::updateDailyGoal,
                            onToggleSecondarySubtitle = viewModel::updateSecondarySubtitle,
                            onToggleHaptics = viewModel::updateHaptics,
                            onToggleSound = viewModel::updateSound,
                            onEditSession = viewModel::updateSessionReflection,
                            onDeleteSession = viewModel::deleteSession
                        )
                    }
                }
            }
        }
    }
}

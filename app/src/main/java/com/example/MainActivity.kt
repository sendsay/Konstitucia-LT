package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.ConstitutionViewModelFactory
import com.example.ui.components.AutoSizeText
import com.example.ui.components.formatDurationMmSs
import com.example.ui.constitution.ConstitutionScreen
import com.example.ui.constitution.ConstitutionViewModel
import com.example.ui.exam.ExamScreen
import com.example.ui.exam.ExamViewModel
import com.example.ui.markers.MarkerDictionaryScreen
import com.example.ui.markers.MarkerDictionaryViewModel
import com.example.ui.mistakes.MistakesScreen
import com.example.ui.mistakes.MistakesViewModel
import com.example.ui.navigation.AppRoutes
import com.example.ui.navigation.BottomDestination
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.settings.StudyTimerState
import com.example.ui.splash.SplashScreen
import com.example.ui.stats.StatsScreen
import com.example.ui.stats.StatsViewModel
import com.example.ui.terms.TermsTrainerScreen
import com.example.ui.terms.TermsTrainerViewModel
import com.example.ui.theme.KonstitucijaTheme
import com.example.ui.tts.LithuanianTtsManager

class MainActivity : ComponentActivity() {
    private lateinit var ttsManager: LithuanianTtsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as? ConstitutionApp)?.container ?: AppContainer(application)
        val factory = ConstitutionViewModelFactory(container.repository)
        ttsManager = LithuanianTtsManager(applicationContext)

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(factory = factory)
            val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            KonstitucijaTheme(
                colorThemeId = settingsState.settings.colorThemeId,
                fontFamilyId = settingsState.settings.fontFamilyId
            ) {
                Crossfade(
                    targetState = showSplash,
                    label = "splash_transition"
                ) { isSplash ->
                    if (isSplash) {
                        SplashScreen(onContinue = { showSplash = false })
                    } else {
                        KonstitucijaRootScreen(
                            factory = factory,
                            settingsViewModel = settingsViewModel,
                            ttsManager = ttsManager
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (::ttsManager.isInitialized) {
            ttsManager.shutdown()
        }
        super.onDestroy()
    }
}

@Composable
fun KonstitucijaRootScreen(
    factory: ConstitutionViewModelFactory,
    settingsViewModel: SettingsViewModel,
    ttsManager: LithuanianTtsManager
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BottomDestination.Constitution.route
    val isSettingsRoute = currentRoute == AppRoutes.SETTINGS
    val isSubRoute = isSettingsRoute || currentRoute == AppRoutes.MARKER_DICTIONARY
    val context = LocalContext.current

    val constitutionViewModel: ConstitutionViewModel = viewModel(factory = factory)
    val markerDictionaryViewModel: MarkerDictionaryViewModel = viewModel(factory = factory)
    val examViewModel: ExamViewModel = viewModel(factory = factory)
    val termsViewModel: TermsTrainerViewModel = viewModel(factory = factory)
    val mistakesViewModel: MistakesViewModel = viewModel(factory = factory)
    val statsViewModel: StatsViewModel = viewModel(factory = factory)

    val statsState by statsViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val ttsStatus by ttsManager.status.collectAsStateWithLifecycle()
    val isSpeaking by ttsManager.isSpeaking.collectAsStateWithLifecycle()

    val mistakesCount = statsState.stats.activeMistakesCount
    val userSettings = settingsState.settings
    val studyTimer = settingsState.studyTimer
    var lastAutoSpokenCardToken by rememberSaveable { mutableStateOf<String?>(null) }

    if (studyTimer.hasExpired) {
        AlertDialog(
            onDismissRequest = settingsViewModel::dismissStudyTimerExpired,
            icon = {
                Icon(
                    imageVector = Icons.Default.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Время вышло") },
            text = {
                Text("Установленный таймер на ${userSettings.studyTimerMinutes} мин завершён.")
            },
            confirmButton = {
                Button(
                    onClick = settingsViewModel::dismissStudyTimerExpired,
                    modifier = Modifier.testTag("study_timer_expired_ok_button")
                ) {
                    AutoSizeText("Понятно", minFontSize = 10.sp)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = settingsViewModel::startStudyTimer,
                    modifier = Modifier.testTag("study_timer_expired_restart_button")
                ) {
                    AutoSizeText("Запустить снова", minFontSize = 10.sp)
                }
            },
            modifier = Modifier.testTag("study_timer_expired_dialog")
        )
    }

    LaunchedEffect(userSettings.ttsAutoSpeakOnNewCard) {
        if (!userSettings.ttsAutoSpeakOnNewCard) {
            lastAutoSpokenCardToken = null
        }
    }

    val onNavigate: (BottomDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail && !isSubRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        BottomDestination.entries.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onNavigate(destination) },
                                icon = {
                                    DestinationIcon(
                                        destination = destination,
                                        selected = selected,
                                        mistakesCount = mistakesCount
                                    )
                                },
                                label = {
                                    AutoSizeText(
                                        text = destination.labelRu,
                                        minFontSize = 7.sp
                                    )
                                },
                                modifier = Modifier.testTag(destination.testTag)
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
                if (useRail && !isSubRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        BottomDestination.entries.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onNavigate(destination) },
                                icon = {
                                    DestinationIcon(
                                        destination = destination,
                                        selected = selected,
                                        mistakesCount = mistakesCount
                                    )
                                },
                                label = {
                                    AutoSizeText(
                                        text = destination.labelRu,
                                        minFontSize = 8.sp
                                    )
                                },
                                modifier = Modifier.testTag(destination.testTag)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                            )
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppTopBar(
                        currentRoute = currentRoute,
                        isSettingsRoute = isSettingsRoute,
                        isSubRoute = isSubRoute,
                        studyTimerEnabled = userSettings.studyTimerEnabled,
                        studyTimerMinutes = userSettings.studyTimerMinutes,
                        studyTimer = studyTimer,
                        onStartStudyTimer = settingsViewModel::startStudyTimer,
                        onPauseStudyTimer = settingsViewModel::pauseStudyTimer,
                        onResumeStudyTimer = settingsViewModel::resumeStudyTimer,
                        onStopStudyTimer = settingsViewModel::stopStudyTimer,
                        onOpenSettings = {
                            navController.navigate(AppRoutes.SETTINGS) {
                                launchSingleTop = true
                            }
                        },
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = BottomDestination.Constitution.route,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize()
                        ) {
                            composable(BottomDestination.Constitution.route) {
                                ConstitutionScreen(
                                    viewModel = constitutionViewModel,
                                    ttsStatus = ttsStatus,
                                    isSpeaking = isSpeaking,
                                    onSpeakArticle = { article ->
                                        val started = ttsManager.speak(
                                            text = article.textLt,
                                            speechRate = userSettings.ttsSpeechRate,
                                            pitch = userSettings.ttsPitch
                                        )
                                        if (!started) {
                                            Toast.makeText(
                                                context,
                                                "Литовский голос (lt-LT) недоступен. Проверьте в Настройках",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    onStopSpeak = ttsManager::stop,
                                    onOpenMarkerDictionary = {
                                        navController.navigate(AppRoutes.MARKER_DICTIONARY) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                            composable(BottomDestination.Exam.route) {
                                ExamScreen(viewModel = examViewModel)
                            }
                            composable(BottomDestination.Terms.route) {
                                TermsTrainerScreen(
                                    viewModel = termsViewModel,
                                    ttsStatus = ttsStatus,
                                    isSpeaking = isSpeaking,
                                    autoSpeakOnNewCard = userSettings.ttsAutoSpeakOnNewCard,
                                    lastAutoSpokenCardToken = lastAutoSpokenCardToken,
                                    onAutoSpeakTerm = { term, token ->
                                        lastAutoSpokenCardToken = token
                                        val phrase = if (userSettings.ttsSpeakContext) {
                                            "${term.termLt}. ${term.contextLt}"
                                        } else {
                                            term.termLt
                                        }
                                        ttsManager.speak(
                                            text = phrase,
                                            speechRate = userSettings.ttsSpeechRate,
                                            pitch = userSettings.ttsPitch
                                        )
                                    },
                                    onSpeakTerm = { term ->
                                        val phrase = if (userSettings.ttsSpeakContext) {
                                            "${term.termLt}. ${term.contextLt}"
                                        } else {
                                            term.termLt
                                        }
                                        val started = ttsManager.speak(
                                            text = phrase,
                                            speechRate = userSettings.ttsSpeechRate,
                                            pitch = userSettings.ttsPitch
                                        )
                                        if (!started) {
                                            Toast.makeText(
                                                context,
                                                "Литовский голос (lt-LT) недоступен. Проверьте в Настройках",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    onStopSpeak = ttsManager::stop
                                )
                            }
                            composable(BottomDestination.Mistakes.route) {
                                MistakesScreen(viewModel = mistakesViewModel)
                            }
                            composable(BottomDestination.Stats.route) {
                                StatsScreen(viewModel = statsViewModel)
                            }
                            composable(AppRoutes.SETTINGS) {
                                SettingsScreen(
                                    viewModel = settingsViewModel,
                                    ttsStatus = ttsStatus,
                                    isSpeaking = isSpeaking,
                                    onTestSpeak = { phrase, rate, pitch ->
                                        ttsManager.speak(phrase, speechRate = rate, pitch = pitch)
                                    },
                                    onStopSpeak = ttsManager::stop,
                                    onOpenMarkerDictionary = {
                                        navController.navigate(AppRoutes.MARKER_DICTIONARY) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                            composable(AppRoutes.MARKER_DICTIONARY) {
                                MarkerDictionaryScreen(
                                    viewModel = markerDictionaryViewModel,
                                    onSelectFromConstitution = {
                                        constitutionViewModel.setMarkerSelectionMode(true)
                                        onNavigate(BottomDestination.Constitution)
                                    }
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
private fun AppTopBar(
    currentRoute: String,
    isSettingsRoute: Boolean,
    isSubRoute: Boolean,
    studyTimerEnabled: Boolean,
    studyTimerMinutes: Int,
    studyTimer: StudyTimerState,
    onStartStudyTimer: () -> Unit,
    onPauseStudyTimer: () -> Unit,
    onResumeStudyTimer: () -> Unit,
    onStopStudyTimer: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val activeDestination = BottomDestination.entries.firstOrNull { it.route == currentRoute }
    val titleText = when {
        isSettingsRoute -> "Настройки"
        currentRoute == AppRoutes.MARKER_DICTIONARY -> "Словарь маркеров"
        else -> "Konstitucija LT"
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSubRoute) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("subroute_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Назад"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    AutoSizeText(
                        text = if (!isSubRoute && activeDestination != null) {
                            "$titleText · ${activeDestination.labelRu}"
                        } else {
                            titleText
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        minFontSize = 9.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (studyTimerEnabled) {
                        StudyTimerTopAction(
                            configuredMinutes = studyTimerMinutes,
                            timerState = studyTimer,
                            onStart = onStartStudyTimer,
                            onPause = onPauseStudyTimer,
                            onResume = onResumeStudyTimer,
                            onStop = onStopStudyTimer
                        )
                    }

                    if (!isSettingsRoute) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("top_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Настройки",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )
        }
    }
}

@Composable
private fun StudyTimerTopAction(
    configuredMinutes: Int,
    timerState: StudyTimerState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    val remaining = timerState.remainingSeconds
    if (remaining == null) {
        IconButton(
            onClick = onStart,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("study_timer_start_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Timer,
                contentDescription = "Запустить таймер на $configuredMinutes мин",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    } else {
        var menuExpanded by remember { mutableStateOf(false) }
        val isUrgent = remaining < 60
        val containerColor = when {
            isUrgent -> MaterialTheme.colorScheme.errorContainer
            timerState.isPaused -> MaterialTheme.colorScheme.surfaceVariant
            else -> MaterialTheme.colorScheme.primaryContainer
        }
        val contentColor = when {
            isUrgent -> MaterialTheme.colorScheme.onErrorContainer
            timerState.isPaused -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.onPrimaryContainer
        }
        val borderColor = when {
            isUrgent -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            timerState.isPaused -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        }

        Box(modifier = Modifier.minimumInteractiveComponentSize()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { menuExpanded = true }
                    .testTag("study_timer_active_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (timerState.isPaused) Icons.Default.Pause else Icons.Default.Timer,
                        contentDescription = if (timerState.isPaused) "Таймер на паузе" else "Таймер активен",
                        tint = contentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = formatDurationMmSs(remaining),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = contentColor
                    )
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                if (timerState.isRunning) {
                    DropdownMenuItem(
                        text = { Text("Пауза") },
                        leadingIcon = { Icon(Icons.Default.Pause, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onPause()
                        }
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text("Продолжить") },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onResume()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Перезапустить ($configuredMinutes мин)") },
                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onStart()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Остановить") },
                    leadingIcon = { Icon(Icons.Default.Stop, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onStop()
                    }
                )
            }
        }
    }
}

@Composable
private fun DestinationIcon(
    destination: BottomDestination,
    selected: Boolean,
    mistakesCount: Int
) {
    val icon = if (selected) destination.selectedIcon else destination.unselectedIcon
    if (destination == BottomDestination.Mistakes && mistakesCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (mistakesCount > 99) "99+" else mistakesCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = destination.labelRu)
        }
    } else {
        Icon(imageVector = icon, contentDescription = destination.labelRu)
    }
}

package com.gymfiik.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gymfiik.app.data.backup.BackupIntake
import com.gymfiik.app.ui.components.GymFiikBottomBar
import com.gymfiik.app.ui.navigation.AppDestinations.ROUTE_EVOLUCAO
import com.gymfiik.app.ui.navigation.AppDestinations.ROUTE_FICHAS
import com.gymfiik.app.ui.navigation.AppDestinations.ROUTE_PERFIL
import com.gymfiik.app.ui.navigation.AppDestinations.ROUTE_TREINOS
import com.gymfiik.app.ui.screens.backup.AutoBackupScreen
import com.gymfiik.app.ui.screens.backup.BackupScreen
import com.gymfiik.app.ui.screens.body.BodyMetricFormScreen
import com.gymfiik.app.ui.screens.body.BodyMetricsScreen
import com.gymfiik.app.ui.screens.exercises.ExerciseFormScreen
import com.gymfiik.app.ui.screens.exercises.ExercisesScreen
import com.gymfiik.app.ui.screens.history.WorkoutHistoryScreen
import com.gymfiik.app.ui.screens.history.WorkoutSessionDetailScreen
import com.gymfiik.app.ui.screens.profile.SettingsScreen
import com.gymfiik.app.ui.screens.tabs.TreinosTabScreen
import com.gymfiik.app.ui.screens.session.WorkoutSessionScreen
import com.gymfiik.app.ui.screens.tabs.FichasTabScreen
import com.gymfiik.app.ui.screens.tabs.ProfileTabScreen
import com.gymfiik.app.ui.screens.templates.WorkoutTemplateFormScreen
import com.gymfiik.app.ui.screens.tools.OneRmScreen
import com.gymfiik.app.ui.screens.tools.StopwatchScreen

private const val ROUTE_EXERCISES = "exercises"
private const val ROUTE_EXERCISE_FORM = "exerciseForm"
private const val ARG_EXERCISE_ID = "exerciseId"
private const val EXERCISE_QUERY_PREFIX = "?$ARG_EXERCISE_ID="
private const val ROUTE_TEMPLATE_FORM = "templateForm"
private const val ARG_TEMPLATE_ID = "templateId"
private const val TEMPLATE_QUERY_PREFIX = "?$ARG_TEMPLATE_ID="
private const val ROUTE_SESSION = "session"
private const val SESSION_QUERY_PREFIX = "?$ARG_TEMPLATE_ID="
private const val ARG_DAY = "day"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_HISTORY_DETAIL = "sessionDetail"
private const val ARG_SESSION_ID = "sessionId"
private const val SESSION_ID_QUERY_PREFIX = "?$ARG_SESSION_ID="
private const val ROUTE_BODY_METRIC_FORM = "bodyMetricForm"
private const val ROUTE_BACKUP = "backup"
private const val ROUTE_AUTO_BACKUP = "backupAuto"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_STOPWATCH = "stopwatch"
private const val ROUTE_ONE_RM = "oneRm"

@Composable
fun AppNavHost(
    openBackupOnStart: Boolean = false,
    onLanguageChange: (com.gymfiik.app.ui.theme.AppLanguage) -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in AppDestinations.bottomTabs.map { it.route }

    // A new revision is published for every ACTION_SEND, including one that
    // arrives while this NavHost (or the backup screen) is already alive.
    val intakeRevision by BackupIntake.revision.collectAsState()
    LaunchedEffect(openBackupOnStart, intakeRevision) {
        if (openBackupOnStart || BackupIntake.hasPending()) {
            navController.navigate(ROUTE_BACKUP) { launchSingleTop = true }
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            if (showBottomBar) {
                GymFiikBottomBar(
                    tabs = AppDestinations.bottomTabs,
                    currentRoute = currentRoute,
                    onTabSelected = { destination -> navController.navigateToTab(destination.route) },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_TREINOS,
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
        ) {
            composable(ROUTE_TREINOS) {
                TreinosTabScreen(
                    onStartWorkout = { templateId, day ->
                        navController.navigateToSession(templateId, day?.value)
                    },
                    onEditTemplate = { templateId -> navController.navigateToTemplateForm(templateId) },
                    onOpenExercises = { navController.navigate(ROUTE_EXERCISES) },
                    onOpenTemplates = { navController.navigateToTab(ROUTE_FICHAS) },
                    onOpenHistory = { navController.navigate(ROUTE_HISTORY) },
                    onOpenBodyMetrics = { navController.navigateToTab(ROUTE_EVOLUCAO) },
                    onOpenStopwatch = { navController.navigate(ROUTE_STOPWATCH) },
                    onOpenOneRm = { navController.navigate(ROUTE_ONE_RM) },
                )
            }
            composable(ROUTE_FICHAS) {
                FichasTabScreen(
                    onAddTemplate = { navController.navigateToTemplateForm(NEW_TEMPLATE_ID) },
                    onEditTemplate = { templateId -> navController.navigateToTemplateForm(templateId) },
                    onStartWorkout = { templateId -> navController.navigateToSession(templateId) },
                )
            }
            composable(ROUTE_PERFIL) {
                ProfileTabScreen(onOpenSettings = { navController.navigate(ROUTE_SETTINGS) })
            }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBackup = { navController.navigate(ROUTE_BACKUP) },
                    onOpenAutoBackup = { navController.navigate(ROUTE_AUTO_BACKUP) },
                    onLanguageChange = onLanguageChange,
                )
            }
            composable(ROUTE_EXERCISES) {
                ExercisesScreen(
                    onBack = { navController.popBackStack() },
                    onAddExercise = { navController.navigateToExerciseForm(NEW_EXERCISE_ID) },
                    onEditExercise = { exerciseId -> navController.navigateToExerciseForm(exerciseId) },
                )
            }
            composable(
                route = "$ROUTE_EXERCISE_FORM$EXERCISE_QUERY_PREFIX{$ARG_EXERCISE_ID}",
                arguments = listOf(
                    navArgument(ARG_EXERCISE_ID) {
                        type = NavType.LongType
                        defaultValue = NEW_EXERCISE_ID
                    }
                ),
            ) { entry ->
                val exerciseId = entry.arguments?.getLong(ARG_EXERCISE_ID) ?: NEW_EXERCISE_ID
                ExerciseFormScreen(
                    exerciseId = exerciseId,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "$ROUTE_TEMPLATE_FORM$TEMPLATE_QUERY_PREFIX{$ARG_TEMPLATE_ID}",
                arguments = listOf(
                    navArgument(ARG_TEMPLATE_ID) {
                        type = NavType.LongType
                        defaultValue = NEW_TEMPLATE_ID
                    }
                ),
            ) { entry ->
                val templateId = entry.arguments?.getLong(ARG_TEMPLATE_ID) ?: NEW_TEMPLATE_ID
                WorkoutTemplateFormScreen(
                    templateId = templateId,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "$ROUTE_SESSION$SESSION_QUERY_PREFIX{$ARG_TEMPLATE_ID}&$ARG_DAY={$ARG_DAY}",
                arguments = listOf(
                    navArgument(ARG_TEMPLATE_ID) {
                        type = NavType.LongType
                        defaultValue = NO_TEMPLATE
                    },
                    navArgument(ARG_DAY) {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                ),
            ) { entry ->
                val templateId = entry.arguments?.getLong(ARG_TEMPLATE_ID) ?: NO_TEMPLATE
                val selectedDayOrdinal = entry.arguments?.getInt(ARG_DAY)?.takeIf { it in 1..7 }
                WorkoutSessionScreen(
                    templateId = templateId,
                    selectedDayOrdinal = selectedDayOrdinal,
                    onBack = { navController.popBackStack() },
                    onWorkoutFinished = {
                        navController.popBackStack()
                        navController.navigate(ROUTE_HISTORY) { launchSingleTop = true }
                    },
                )
            }
            composable(ROUTE_HISTORY) {
                WorkoutHistoryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSession = { sessionId -> navController.navigateToSessionDetail(sessionId) },
                )
            }
            composable(
                route = "$ROUTE_HISTORY_DETAIL$SESSION_ID_QUERY_PREFIX{$ARG_SESSION_ID}",
                arguments = listOf(
                    navArgument(ARG_SESSION_ID) {
                        type = NavType.LongType
                        defaultValue = NO_SESSION
                    }
                ),
            ) { entry ->
                val sessionId = entry.arguments?.getLong(ARG_SESSION_ID) ?: NO_SESSION
                WorkoutSessionDetailScreen(
                    sessionId = sessionId,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(ROUTE_EVOLUCAO) {
                BodyMetricsScreen(
                    onBack = {},
                    onAddEntry = { navController.navigate(ROUTE_BODY_METRIC_FORM) },
                )
            }
            composable(ROUTE_BODY_METRIC_FORM) {
                BodyMetricFormScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(ROUTE_STOPWATCH) {
                StopwatchScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_ONE_RM) {
                OneRmScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_BACKUP) {
                BackupScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(ROUTE_AUTO_BACKUP) {
                AutoBackupScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

private fun NavHostController.navigateToExerciseForm(exerciseId: Long) {
    navigate("$ROUTE_EXERCISE_FORM$EXERCISE_QUERY_PREFIX$exerciseId")
}

private fun NavHostController.navigateToTemplateForm(templateId: Long) {
    navigate("$ROUTE_TEMPLATE_FORM$TEMPLATE_QUERY_PREFIX$templateId")
}

private fun NavHostController.navigateToSession(templateId: Long, dayOrdinal: Int? = null) {
    navigate("$ROUTE_SESSION$SESSION_QUERY_PREFIX$templateId&$ARG_DAY=${dayOrdinal ?: 0}")
}

private fun NavHostController.navigateToSessionDetail(sessionId: Long) {
    navigate("$ROUTE_HISTORY_DETAIL$SESSION_ID_QUERY_PREFIX$sessionId")
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(ROUTE_TREINOS) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private const val NEW_EXERCISE_ID = 0L
private const val NEW_TEMPLATE_ID = 0L
private const val NO_TEMPLATE = 0L
private const val NO_SESSION = 0L

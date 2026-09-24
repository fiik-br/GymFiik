package com.gymfiik.app.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gymfiik.app.ui.screens.body.BodyMetricFormScreen
import com.gymfiik.app.ui.screens.body.BodyMetricsScreen
import com.gymfiik.app.ui.screens.exercises.ExerciseFormScreen
import com.gymfiik.app.ui.screens.exercises.ExercisesScreen
import com.gymfiik.app.ui.screens.history.WorkoutHistoryScreen
import com.gymfiik.app.ui.screens.history.WorkoutSessionDetailScreen
import com.gymfiik.app.ui.screens.session.WorkoutSessionScreen
import com.gymfiik.app.ui.screens.templates.WorkoutTemplateFormScreen
import com.gymfiik.app.ui.screens.templates.WorkoutTemplatesScreen

private const val START_DESTINATION = "home"
private const val ROUTE_EXERCISES = "exercises"
private const val ROUTE_EXERCISE_FORM = "exerciseForm"
private const val ARG_EXERCISE_ID = "exerciseId"
private const val EXERCISE_QUERY_PREFIX = "?$ARG_EXERCISE_ID="
private const val ROUTE_TEMPLATES = "templates"
private const val ROUTE_TEMPLATE_FORM = "templateForm"
private const val ARG_TEMPLATE_ID = "templateId"
private const val TEMPLATE_QUERY_PREFIX = "?$ARG_TEMPLATE_ID="
private const val ROUTE_SESSION = "session"
private const val SESSION_QUERY_PREFIX = "?$ARG_TEMPLATE_ID="
private const val ROUTE_HISTORY = "history"
private const val ROUTE_HISTORY_DETAIL = "sessionDetail"
private const val ARG_SESSION_ID = "sessionId"
private const val SESSION_ID_QUERY_PREFIX = "?$ARG_SESSION_ID="
private const val ROUTE_BODY_METRICS = "bodyMetrics"
private const val ROUTE_BODY_METRIC_FORM = "bodyMetricForm"

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = START_DESTINATION,
    ) {
        composable(START_DESTINATION) {
            // Placeholder until the Home screen (Task 10); the buttons are the
            // minimum wiring that makes the exercise and ficha areas reachable.
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                Text(text = "GymFiik")
                Button(onClick = { navController.navigate(ROUTE_EXERCISES) }) {
                    Text(text = "Exercícios")
                }
                Button(onClick = { navController.navigate(ROUTE_TEMPLATES) }) {
                    Text(text = "Fichas")
                }
                Button(onClick = { navController.navigateToSession(NO_TEMPLATE) }) {
                    Text(text = "Treino")
                }
                Button(onClick = { navController.navigate(ROUTE_HISTORY) }) {
                    Text(text = "Histórico")
                }
                Button(onClick = { navController.navigate(ROUTE_BODY_METRICS) }) {
                    Text(text = "Corpo")
                }
            }
        }
        composable(ROUTE_EXERCISES) {
            ExercisesScreen(
                onBack = { navController.popBackStack() },
                onAddExercise = { navController.navigateToExerciseForm(NEW_EXERCISE_ID) },
                onEditExercise = { exerciseId -> navController.navigateToExerciseForm(exerciseId) },
            )
        }
        composable(
            route = "$ROUTE_EXERCISE_FORM${EXERCISE_QUERY_PREFIX}{$ARG_EXERCISE_ID}",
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
        composable(ROUTE_TEMPLATES) {
            WorkoutTemplatesScreen(
                onBack = { navController.popBackStack() },
                onAddTemplate = { navController.navigateToTemplateForm(NEW_TEMPLATE_ID) },
                onEditTemplate = { templateId -> navController.navigateToTemplateForm(templateId) },
                onStartWorkout = { templateId -> navController.navigateToSession(templateId) },
            )
        }
        composable(
            route = "$ROUTE_TEMPLATE_FORM${TEMPLATE_QUERY_PREFIX}{$ARG_TEMPLATE_ID}",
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
            route = "$ROUTE_SESSION$SESSION_QUERY_PREFIX{$ARG_TEMPLATE_ID}",
            arguments = listOf(
                navArgument(ARG_TEMPLATE_ID) {
                    type = NavType.LongType
                    defaultValue = NO_TEMPLATE
                }
            ),
        ) { entry ->
            val templateId = entry.arguments?.getLong(ARG_TEMPLATE_ID) ?: NO_TEMPLATE
            WorkoutSessionScreen(
                templateId = templateId,
                onBack = { navController.popBackStack() },
                onWorkoutFinished = {
                    // Leaving the session entry destroys its ViewModel, so
                    // the finished flag can never loop the navigation; the
                    // history opens with the just-finished session on top.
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
        composable(ROUTE_BODY_METRICS) {
            BodyMetricsScreen(
                onBack = { navController.popBackStack() },
                onAddEntry = { navController.navigate(ROUTE_BODY_METRIC_FORM) },
            )
        }
        composable(ROUTE_BODY_METRIC_FORM) {
            BodyMetricFormScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}

private fun NavHostController.navigateToExerciseForm(exerciseId: Long) {
    navigate("$ROUTE_EXERCISE_FORM$EXERCISE_QUERY_PREFIX$exerciseId")
}

private fun NavHostController.navigateToTemplateForm(templateId: Long) {
    navigate("$ROUTE_TEMPLATE_FORM$TEMPLATE_QUERY_PREFIX$templateId")
}

private fun NavHostController.navigateToSession(templateId: Long) {
    navigate("$ROUTE_SESSION$SESSION_QUERY_PREFIX$templateId")
}

private fun NavHostController.navigateToSessionDetail(sessionId: Long) {
    navigate("$ROUTE_HISTORY_DETAIL$SESSION_ID_QUERY_PREFIX$sessionId")
}

private const val NEW_EXERCISE_ID = 0L
private const val NEW_TEMPLATE_ID = 0L
private const val NO_TEMPLATE = 0L
private const val NO_SESSION = 0L

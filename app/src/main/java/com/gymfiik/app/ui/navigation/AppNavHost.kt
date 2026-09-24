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
import com.gymfiik.app.ui.screens.exercises.ExerciseFormScreen
import com.gymfiik.app.ui.screens.exercises.ExercisesScreen

private const val START_DESTINATION = "home"
private const val ROUTE_EXERCISES = "exercises"
private const val ROUTE_EXERCISE_FORM = "exerciseForm"
private const val ARG_EXERCISE_ID = "exerciseId"
private const val QUERY_PREFIX = "?$ARG_EXERCISE_ID="

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = START_DESTINATION,
    ) {
        composable(START_DESTINATION) {
            // Placeholder until the Home screen (Task 10); the button is the
            // minimum wiring that makes the exercise area reachable.
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                Text(text = "GymFiik")
                Button(onClick = { navController.navigate(ROUTE_EXERCISES) }) {
                    Text(text = "Exercícios")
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
            route = "$ROUTE_EXERCISE_FORM${QUERY_PREFIX}{$ARG_EXERCISE_ID}",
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
    }
}

private fun NavHostController.navigateToExerciseForm(exerciseId: Long) {
    navigate("$ROUTE_EXERCISE_FORM$QUERY_PREFIX$exerciseId")
}

private const val NEW_EXERCISE_ID = 0L

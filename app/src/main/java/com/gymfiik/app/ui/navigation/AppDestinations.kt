package com.gymfiik.app.ui.navigation

import androidx.annotation.DrawableRes
import com.gymfiik.app.R

data class AppTabDestination(
    val route: String,
    val label: String,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int,
)

object AppDestinations {
    const val ROUTE_TREINOS = "treinos"
    const val ROUTE_FICHAS = "fichas"
    const val ROUTE_EVOLUCAO = "evolucao"
    const val ROUTE_PERFIL = "perfil"
    const val ROUTE_METRICAS = ROUTE_EVOLUCAO
    const val ROUTE_EU = ROUTE_PERFIL

    val bottomTabs = listOf(
        AppTabDestination(
            route = ROUTE_TREINOS,
            label = "Treinos",
            icon = R.drawable.ms_exercise,
            selectedIcon = R.drawable.ms_exercise_filled,
        ),
        AppTabDestination(
            route = ROUTE_FICHAS,
            label = "Fichas",
            icon = R.drawable.ms_assignment,
            selectedIcon = R.drawable.ms_assignment_filled,
        ),
        AppTabDestination(
            route = ROUTE_EVOLUCAO,
            label = "Evolução",
            icon = R.drawable.ms_monitoring,
            selectedIcon = R.drawable.ms_monitoring,
        ),
        AppTabDestination(
            route = ROUTE_PERFIL,
            label = "Perfil",
            icon = R.drawable.ms_person,
            selectedIcon = R.drawable.ms_person_filled,
        ),
    )
}

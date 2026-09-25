package com.gymfiik.app.ui.navigation

data class AppTabDestination(
    val route: String,
    val label: String,
)

object AppDestinations {
    const val ROUTE_TREINOS = "treinos"
    const val ROUTE_METRICAS = "bodyMetrics"
    const val ROUTE_EU = "eu"

    val bottomTabs = listOf(
        AppTabDestination(route = ROUTE_TREINOS, label = "Treinos"),
        AppTabDestination(route = ROUTE_METRICAS, label = "Métricas"),
        AppTabDestination(route = ROUTE_EU, label = "Eu"),
    )
}

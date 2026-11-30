package com.gymfiik.app.ui.navigation

data class AppTabDestination(
    val route: String,
    val label: String,
)

object AppDestinations {
    const val ROUTE_TREINOS = "treinos"
    const val ROUTE_FICHAS = "fichas"
    const val ROUTE_EVOLUCAO = "evolucao"
    const val ROUTE_PERFIL = "perfil"
    const val ROUTE_METRICAS = ROUTE_EVOLUCAO
    const val ROUTE_EU = ROUTE_PERFIL

    val bottomTabs = listOf(
        AppTabDestination(route = ROUTE_TREINOS, label = "Treinos"),
        AppTabDestination(route = ROUTE_FICHAS, label = "Fichas"),
        AppTabDestination(route = ROUTE_EVOLUCAO, label = "Evolução"),
        AppTabDestination(route = ROUTE_PERFIL, label = "Perfil"),
    )
}

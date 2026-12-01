package com.gymfiik.app.ui.screens.tools

internal fun oneRmEpley(weightKg: Double, reps: Int): Double {
    require(weightKg > 0) { "A carga deve ser maior que zero" }
    require(reps in 1..30) { "As repetições devem estar entre 1 e 30" }
    return weightKg * (1 + reps / 30.0)
}

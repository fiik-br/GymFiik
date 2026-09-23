package com.gymfiik.app.domain.model

/**
 * Domain view of one exercise line inside a workout template (ficha),
 * mirroring the spec's `WorkoutTemplateExercise` model.
 *
 * Target sets/reps and rest are optional guidance shown during the
 * workout; [notes] is free-form per-exercise guidance. [orderIndex]
 * is the stable position of the exercise inside the template
 * ("ordem única e estável", normalized by the repository).
 */
data class WorkoutTemplateExercise(
    val id: Long = 0,
    val templateId: Long = 0,
    val exerciseId: Long,
    val orderIndex: Int = 0,
    val targetSets: Int? = null,
    val targetRepsMin: Int? = null,
    val targetRepsMax: Int? = null,
    val restSeconds: Int? = null,
    val notes: String? = null
)

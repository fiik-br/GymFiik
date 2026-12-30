package com.gymfiik.app.ui.screens.session

import androidx.annotation.StringRes
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.WorkoutSetType

/**
 * Reações do companheiro durante a sessão de treino. Cada reação tem
 * um id crescente para que a UI reinicie animação e balão de fala
 * mesmo quando duas reações seguidas são do mesmo tipo.
 */
enum class PetReactionKind {
    SET_LOGGED,
    SET_FIRST,
    SET_WARMUP,
    SET_BACKOFF,
    SET_FAILURE,
    SET_MILESTONE,
    REST_HALF,
    REST_DONE,
    TAP,
    RESET,
    FINISH,
}

data class PetReaction(
    val id: Long,
    val kind: PetReactionKind,
    val variant: Int = 0,
)

internal const val PET_SET_LOGGED_VARIANT_COUNT = 3
internal const val PET_TAP_VARIANT_COUNT = 3

/** Tempo que o balão de fala fica visível depois de cada reação. */
internal fun petReactionDurationMillis(kind: PetReactionKind): Long = when (kind) {
    PetReactionKind.SET_LOGGED,
    PetReactionKind.SET_FIRST,
    PetReactionKind.SET_WARMUP,
    PetReactionKind.SET_BACKOFF,
    PetReactionKind.SET_FAILURE,
    PetReactionKind.SET_MILESTONE,
    -> 2_600L

    PetReactionKind.FINISH -> 3_200L
    PetReactionKind.REST_HALF,
    PetReactionKind.REST_DONE,
    -> 2_400L

    PetReactionKind.TAP -> 2_200L
    PetReactionKind.RESET -> 2_000L
}

/** Reação escolhida ao registrar uma série, considerando o tipo e o total da sessão. */
internal fun petReactionKindForSet(
    setType: WorkoutSetType,
    completedSetsInSession: Int,
): PetReactionKind = when {
    setType == WorkoutSetType.WARMUP -> PetReactionKind.SET_WARMUP
    setType == WorkoutSetType.FAILURE -> PetReactionKind.SET_FAILURE
    setType == WorkoutSetType.BACKOFF -> PetReactionKind.SET_BACKOFF
    completedSetsInSession == 1 -> PetReactionKind.SET_FIRST
    completedSetsInSession > 0 && completedSetsInSession % 5 == 0 -> PetReactionKind.SET_MILESTONE
    else -> PetReactionKind.SET_LOGGED
}

/** Variante da fala das séries genéricas (rotaciona sem repetir em seguida). */
internal fun petReactionVariantForSet(
    kind: PetReactionKind,
    completedSetsInSession: Int,
): Int = if (kind == PetReactionKind.SET_LOGGED) {
    (completedSetsInSession - 1).coerceAtLeast(0) % PET_SET_LOGGED_VARIANT_COUNT
} else {
    0
}

/** `celebrate` solta faísca; `cheer` é só o pulinho. */
internal fun petReactionUsesCelebrate(kind: PetReactionKind): Boolean = when (kind) {
    PetReactionKind.SET_LOGGED,
    PetReactionKind.SET_FIRST,
    PetReactionKind.SET_WARMUP,
    PetReactionKind.SET_BACKOFF,
    PetReactionKind.SET_FAILURE,
    PetReactionKind.SET_MILESTONE,
    PetReactionKind.FINISH,
    -> true

    PetReactionKind.REST_HALF,
    PetReactionKind.REST_DONE,
    PetReactionKind.TAP,
    PetReactionKind.RESET,
    -> false
}

@StringRes
internal fun petReactionMessageRes(reaction: PetReaction): Int = when (reaction.kind) {
    PetReactionKind.SET_LOGGED -> when (reaction.variant.normalizedMod(PET_SET_LOGGED_VARIANT_COUNT)) {
        0 -> R.string.pet_cheer_set
        1 -> R.string.pet_set_generic_2
        else -> R.string.pet_set_generic_3
    }
    PetReactionKind.SET_FIRST -> R.string.pet_set_first
    PetReactionKind.SET_WARMUP -> R.string.pet_set_warmup
    PetReactionKind.SET_BACKOFF -> R.string.pet_set_backoff
    PetReactionKind.SET_FAILURE -> R.string.pet_set_failure
    PetReactionKind.SET_MILESTONE -> R.string.pet_set_milestone
    PetReactionKind.REST_HALF -> R.string.pet_rest_half
    PetReactionKind.REST_DONE -> R.string.pet_rest_done
    PetReactionKind.TAP -> when (reaction.variant.normalizedMod(PET_TAP_VARIANT_COUNT)) {
        0 -> R.string.pet_tap_1
        1 -> R.string.pet_tap_2
        else -> R.string.pet_tap_3
    }
    PetReactionKind.RESET -> R.string.pet_reset
    PetReactionKind.FINISH -> R.string.pet_cheer_finish
}

private fun Int.normalizedMod(modulus: Int): Int = ((this % modulus) + modulus) % modulus

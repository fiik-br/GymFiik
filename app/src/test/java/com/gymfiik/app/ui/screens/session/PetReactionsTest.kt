package com.gymfiik.app.ui.screens.session

import com.gymfiik.app.R
import com.gymfiik.app.domain.model.WorkoutSetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetReactionsTest {

    @Test
    fun setTypeTakesPriorityOverCount() {
        assertEquals(
            PetReactionKind.SET_WARMUP,
            petReactionKindForSet(WorkoutSetType.WARMUP, completedSetsInSession = 5),
        )
        assertEquals(
            PetReactionKind.SET_BACKOFF,
            petReactionKindForSet(WorkoutSetType.BACKOFF, completedSetsInSession = 1),
        )
        assertEquals(
            PetReactionKind.SET_FAILURE,
            petReactionKindForSet(WorkoutSetType.FAILURE, completedSetsInSession = 5),
        )
    }

    @Test
    fun principalSetsReactDifferentlyAlongTheSession() {
        assertEquals(PetReactionKind.SET_FIRST, petReactionKindForSet(WorkoutSetType.PRINCIPAL, 1))
        assertEquals(PetReactionKind.SET_LOGGED, petReactionKindForSet(WorkoutSetType.PRINCIPAL, 2))
        assertEquals(PetReactionKind.SET_LOGGED, petReactionKindForSet(WorkoutSetType.PRINCIPAL, 4))
        assertEquals(PetReactionKind.SET_MILESTONE, petReactionKindForSet(WorkoutSetType.PRINCIPAL, 5))
        assertEquals(PetReactionKind.SET_MILESTONE, petReactionKindForSet(WorkoutSetType.PRINCIPAL, 10))
        assertEquals(PetReactionKind.SET_LOGGED, petReactionKindForSet(WorkoutSetType.PRINCIPAL, 11))
    }

    @Test
    fun genericSetVariantsRotateThroughAllMessages() {
        val variants = (2..4).map {
            petReactionVariantForSet(PetReactionKind.SET_LOGGED, it)
        }
        assertEquals(listOf(1, 2, 0), variants)
        val messages = variants.map {
            petReactionMessageRes(PetReaction(id = 1, kind = PetReactionKind.SET_LOGGED, variant = it))
        }
        assertEquals(3, messages.distinct().size)
        assertEquals(R.string.pet_cheer_set, messages[2])
    }

    @Test
    fun setReactionMessagesAlsoForSpecialTypes() {
        assertEquals(
            R.string.pet_set_warmup,
            petReactionMessageRes(PetReaction(1, PetReactionKind.SET_WARMUP)),
        )
        assertEquals(
            R.string.pet_set_backoff,
            petReactionMessageRes(PetReaction(1, PetReactionKind.SET_BACKOFF)),
        )
        assertEquals(
            R.string.pet_set_failure,
            petReactionMessageRes(PetReaction(1, PetReactionKind.SET_FAILURE)),
        )
        assertEquals(
            R.string.pet_set_milestone,
            petReactionMessageRes(PetReaction(1, PetReactionKind.SET_MILESTONE)),
        )
        assertEquals(
            R.string.pet_set_first,
            petReactionMessageRes(PetReaction(1, PetReactionKind.SET_FIRST)),
        )
    }

    @Test
    fun petInteractionMessagesCoverRestTapAndReset() {
        assertEquals(R.string.pet_rest_half, petReactionMessageRes(PetReaction(1, PetReactionKind.REST_HALF)))
        assertEquals(R.string.pet_rest_done, petReactionMessageRes(PetReaction(1, PetReactionKind.REST_DONE)))
        assertEquals(R.string.pet_reset, petReactionMessageRes(PetReaction(1, PetReactionKind.RESET)))
        assertEquals(R.string.pet_cheer_finish, petReactionMessageRes(PetReaction(1, PetReactionKind.FINISH)))

        val tapMessages = (0 until PET_TAP_VARIANT_COUNT).map {
            petReactionMessageRes(PetReaction(1, PetReactionKind.TAP, variant = it))
        }
        assertEquals(PET_TAP_VARIANT_COUNT, tapMessages.distinct().size)
        assertNotEquals(tapMessages[0], tapMessages[1])
    }

    @Test
    fun setMessagesStayVisibleLongEnoughToRead() {
        val setKinds = listOf(
            PetReactionKind.SET_LOGGED,
            PetReactionKind.SET_FIRST,
            PetReactionKind.SET_WARMUP,
            PetReactionKind.SET_BACKOFF,
            PetReactionKind.SET_FAILURE,
            PetReactionKind.SET_MILESTONE,
        )
        assertTrue(setKinds.all { petReactionDurationMillis(it) >= 2_400L })
        assertTrue(petReactionDurationMillis(PetReactionKind.FINISH) >= petReactionDurationMillis(PetReactionKind.SET_LOGGED))
        assertTrue(petReactionDurationMillis(PetReactionKind.REST_DONE) >= 2_000L)
        assertTrue(petReactionDurationMillis(PetReactionKind.TAP) >= 2_000L)
    }

    @Test
    fun setAndFinishCelebrateWhileRestTapResetOnlyHop() {
        assertTrue(petReactionUsesCelebrate(PetReactionKind.SET_LOGGED))
        assertTrue(petReactionUsesCelebrate(PetReactionKind.SET_MILESTONE))
        assertTrue(petReactionUsesCelebrate(PetReactionKind.FINISH))
        assertFalse(petReactionUsesCelebrate(PetReactionKind.REST_HALF))
        assertFalse(petReactionUsesCelebrate(PetReactionKind.REST_DONE))
        assertFalse(petReactionUsesCelebrate(PetReactionKind.TAP))
        assertFalse(petReactionUsesCelebrate(PetReactionKind.RESET))
    }
}

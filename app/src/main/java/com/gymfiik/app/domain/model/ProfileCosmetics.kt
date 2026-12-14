package com.gymfiik.app.domain.model

import androidx.compose.ui.graphics.Color

/**
 * Cosméticos desbloqueáveis pelas divisões do ranking: molduras de
 * perfil, títulos exibidos e cores especiais do app. São só visuais —
 * nada afeta treino, XP ou backup além da escolha salva.
 */

/** Moldura do avatar, uma por faixa (Bronze I desbloqueia a primeira). */
data class ProfileFrame(
    val tierIndex: Int,
    val name: String,
    val color: Color,
    val requiredLevelIndex: Int,
)

/** Título exibido sob o nome no Perfil. */
data class ProfileTitle(
    val id: String,
    val label: String,
    val requiredLevelIndex: Int,
)

/** Cor especial do app, desbloqueada ao chegar no nível pedido. */
data class SpecialAccent(
    val id: String,
    val label: String,
    val argb: Int,
    val requiredLevelIndex: Int,
)

val PROFILE_FRAMES: List<ProfileFrame> = RankTier.entries.mapIndexed { index, tier ->
    val color = when (tier) {
        RankTier.BRONZE -> Color(0xFFB08D57)
        RankTier.PRATA -> Color(0xFF9AA3B2)
        RankTier.OURO -> Color(0xFFE3B341)
        RankTier.PLATINA -> Color(0xFF8AD8D0)
        RankTier.DIAMANTE -> Color(0xFF7CC4FF)
    }
    ProfileFrame(
        tierIndex = index,
        name = "Moldura ${tier.label}",
        color = color,
        requiredLevelIndex = index * 5,
    )
}

val PROFILE_TITLES: List<ProfileTitle> = listOf(
    ProfileTitle("iniciante", "Iniciante", 0),
    ProfileTitle("constante", "Constante", 2),
    ProfileTitle("retorno", "Retorno Forte", 5),
    ProfileTitle("em-chamas", "Em Chamas", 9),
    ProfileTitle("dedicado", "Dedicado", 14),
    ProfileTitle("lendario", "Lendário", 24),
)

val SPECIAL_ACCENTS: List<SpecialAccent> = listOf(
    SpecialAccent("forja-dourada", "FORJA Dourada", 0xFFFFC94D.toInt(), 4),
    SpecialAccent("prata-viva", "Prata Viva", 0xFFC7D2FE.toInt(), 9),
    SpecialAccent("platina", "Platina", 0xFF67E8F9.toInt(), 14),
    SpecialAccent("diamante", "Diamante", 0xFF7CC4FF.toInt(), 24),
)

/** Moldura desbloqueada conforme o nível atual. */
fun unlockedFrameFor(levelIndex: Int): ProfileFrame? =
    PROFILE_FRAMES.lastOrNull { levelIndex >= it.requiredLevelIndex }

fun frameByTierIndex(tierIndex: Int): ProfileFrame? =
    PROFILE_FRAMES.firstOrNull { it.tierIndex == tierIndex }

fun titleById(id: String?): ProfileTitle? =
    PROFILE_TITLES.firstOrNull { it.id == id }

/** Um título só é exibível se o nível atual já o desbloqueou. */
fun canShowTitle(title: ProfileTitle, levelIndex: Int): Boolean =
    levelIndex >= title.requiredLevelIndex

/** A moldura está liberada neste nível? */
fun isFrameUnlocked(frame: ProfileFrame, levelIndex: Int): Boolean =
    levelIndex >= frame.requiredLevelIndex

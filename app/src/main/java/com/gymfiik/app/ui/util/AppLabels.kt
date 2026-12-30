package com.gymfiik.app.ui.util

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.Achievement
import com.gymfiik.app.domain.model.ChallengeType
import com.gymfiik.app.domain.model.CompanionStage
import com.gymfiik.app.domain.model.ProfileFrame
import com.gymfiik.app.domain.model.ProfileTitle
import com.gymfiik.app.domain.model.RankTier
import com.gymfiik.app.domain.model.RankingLevel
import com.gymfiik.app.domain.model.RankingReward
import com.gymfiik.app.domain.model.Sex
import com.gymfiik.app.domain.model.SpecialAccent
import com.gymfiik.app.domain.model.WeeklyChest
import com.gymfiik.app.ui.screens.body.BodyMetricKind
import com.gymfiik.app.ui.screens.tabs.ChartBucket
import com.gymfiik.app.ui.screens.tabs.ChartPeriod
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.ThemeMode
import java.time.DayOfWeek
import java.time.Month
import java.util.Locale

/** Localized string for optional contexts (Canvas/non-composable helpers). */
internal fun Context?.appString(
    @StringRes id: Int,
    fallback: String,
    vararg args: Any,
): String = when {
    this != null -> getString(id, *args)
    args.isEmpty() -> fallback
    else -> String.format(Locale.forLanguageTag("pt-BR"), fallback, *args)
}

private val ROMAN_DIVISIONS = listOf("I", "II", "III", "IV", "V")

private fun romanDivision(division: Int): String =
    ROMAN_DIVISIONS.getOrElse(division - 1) { division.toString() }

private fun themeModeRes(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_mode_system
    ThemeMode.LIGHT -> R.string.theme_mode_light
    ThemeMode.DARK -> R.string.theme_mode_dark
}

@Composable
internal fun themeModeLabel(mode: ThemeMode): String = stringResource(themeModeRes(mode))

private fun accentOptionRes(option: AccentOptions): Int = when (option) {
    AccentOptions.GRAFITE -> R.string.accent_color_graphite
    AccentOptions.FORJA -> R.string.accent_color_forja
    AccentOptions.CYAN -> R.string.accent_color_cyan
    AccentOptions.VIOLET -> R.string.accent_color_violet
    AccentOptions.GREEN -> R.string.accent_color_green
    AccentOptions.ORANGE -> R.string.accent_color_orange
    AccentOptions.PINK -> R.string.accent_color_pink
    AccentOptions.BLUE -> R.string.accent_color_blue
}

@Composable
internal fun accentOptionLabel(option: AccentOptions): String =
    stringResource(accentOptionRes(option))

private fun specialAccentRes(special: SpecialAccent): Int? = when (special.id) {
    "forja-dourada" -> R.string.special_accent_forja_gold
    "prata-viva" -> R.string.special_accent_silver
    "platina" -> R.string.special_accent_platinum
    "diamante" -> R.string.special_accent_diamond
    else -> null
}

@Composable
internal fun specialAccentLabel(special: SpecialAccent): String {
    val res = specialAccentRes(special)
    return if (res != null) stringResource(res) else special.label
}

private fun profileTitleRes(title: ProfileTitle): Int? = when (title.id) {
    "iniciante" -> R.string.profile_title_beginner
    "constante" -> R.string.profile_title_consistent
    "retorno" -> R.string.profile_title_strong_return
    "em-chamas" -> R.string.profile_title_on_fire
    "dedicado" -> R.string.profile_title_dedicated
    "lendario" -> R.string.profile_title_legend
    else -> null
}

@Composable
internal fun profileTitleLabel(title: ProfileTitle): String {
    val res = profileTitleRes(title)
    return if (res != null) stringResource(res) else title.label
}

private fun rankTierRes(tier: RankTier): Int = when (tier) {
    RankTier.BRONZE -> R.string.rank_tier_bronze
    RankTier.PRATA -> R.string.rank_tier_silver
    RankTier.OURO -> R.string.rank_tier_gold
    RankTier.PLATINA -> R.string.rank_tier_platinum
    RankTier.DIAMANTE -> R.string.rank_tier_diamond
}

@Composable
internal fun rankTierLabel(tier: RankTier): String = stringResource(rankTierRes(tier))

internal fun rankTierLabel(context: Context?, tier: RankTier): String =
    context.appString(rankTierRes(tier), tier.label)

/** Short frame color name shown in chips (Bronze, Prata, ...). */
@Composable
internal fun profileFrameTierLabel(frame: ProfileFrame): String {
    val tier = RankTier.entries.getOrNull(frame.tierIndex)
    return if (tier != null) rankTierLabel(tier) else frame.name
}

@Composable
internal fun profileFrameLabel(frame: ProfileFrame): String =
    stringResource(R.string.profile_frame_tier, profileFrameTierLabel(frame))

@Composable
internal fun rankingLevelLabel(level: RankingLevel): String =
    stringResource(
        R.string.ranking_level_label,
        rankTierLabel(level.tier),
        romanDivision(level.division),
    )

internal fun rankingLevelLabel(context: Context?, level: RankingLevel): String {
    if (context == null) return level.label
    return context.getString(
        R.string.ranking_level_label,
        rankTierLabel(context, level.tier),
        romanDivision(level.division),
    )
}

private fun rankingMedalRes(tier: RankTier): Int = when (tier) {
    RankTier.BRONZE -> R.string.ranking_medal_bronze
    RankTier.PRATA -> R.string.ranking_medal_silver
    RankTier.OURO -> R.string.ranking_medal_gold
    RankTier.PLATINA -> R.string.ranking_medal_platinum
    RankTier.DIAMANTE -> R.string.ranking_medal_diamond
}

@Composable
internal fun rankingMedalLabel(reward: RankingReward): String =
    stringResource(rankingMedalRes(reward.level.tier))

private fun rankingPerkRes(tier: RankTier): Int = when (tier) {
    RankTier.BRONZE -> R.string.ranking_perk_bronze
    RankTier.PRATA -> R.string.ranking_perk_silver
    RankTier.OURO -> R.string.ranking_perk_gold
    RankTier.PLATINA -> R.string.ranking_perk_platinum
    RankTier.DIAMANTE -> R.string.ranking_perk_diamond
}

@Composable
internal fun rankingPerkLabel(reward: RankingReward): String =
    stringResource(rankingPerkRes(reward.level.tier))

@Composable
internal fun sexLabel(sex: Sex): String = stringResource(
    when (sex) {
        Sex.HOMEM -> R.string.sex_male
        Sex.MULHER -> R.string.sex_female
        Sex.UNSPECIFIED -> R.string.sex_unspecified
    },
)

@Composable
internal fun companionStageLabel(stage: CompanionStage): String = stringResource(
    when (stage) {
        CompanionStage.SEED -> R.string.companion_seed
        CompanionStage.SPROUT -> R.string.companion_sprout
        CompanionStage.FLAME -> R.string.companion_flame
        CompanionStage.BLAZE -> R.string.companion_blaze
        CompanionStage.LEGEND -> R.string.companion_legend
    },
)

@Composable
internal fun companionAccessoryLabel(accessory: String?): String? {
    if (accessory == null) return null
    val res = when (accessory) {
        "Coroa" -> R.string.companion_accessory_crown
        "Boné" -> R.string.companion_accessory_cap
        "Folha" -> R.string.companion_accessory_leaf
        else -> null
    }
    return if (res != null) stringResource(res) else accessory
}

@Composable
internal fun weeklyChestRewardLabel(rewardLabel: String): String {
    val res = when (rewardLabel) {
        "Baú de Bronze" -> R.string.chest_reward_bronze
        "Baú de Prata" -> R.string.chest_reward_silver
        "Baú de Ouro" -> R.string.chest_reward_gold
        else -> null
    }
    return if (res != null) stringResource(res) else rewardLabel
}

@Composable
internal fun weeklyChestOpenedLabel(chest: WeeklyChest): String =
    stringResource(
        R.string.profile_chest_opened,
        weeklyChestRewardLabel(chest.rewardLabel),
        chest.rewardXp,
    )

@Composable
internal fun challengeTypeLabel(type: ChallengeType): String = stringResource(
    when (type) {
        ChallengeType.SESSIONS -> R.string.challenge_type_sessions
        ChallengeType.WATER_GOAL_DAYS -> R.string.challenge_type_water_days
        ChallengeType.TASKS -> R.string.challenge_type_tasks
        ChallengeType.VOLUME_KG -> R.string.challenge_type_volume
    },
)

@Composable
internal fun chartPeriodLabel(period: ChartPeriod): String = stringResource(
    when (period) {
        ChartPeriod.DIA -> R.string.profile_period_day
        ChartPeriod.SEMANA -> R.string.profile_period_week
        ChartPeriod.MES -> R.string.profile_period_month
        ChartPeriod.ANO -> R.string.profile_period_year
    },
)

@Composable
internal fun metricKindLabel(kind: BodyMetricKind): String = stringResource(
    when (kind) {
        BodyMetricKind.WEIGHT -> R.string.metrics_weight
        BodyMetricKind.BODY_FAT -> R.string.metrics_body_fat
        BodyMetricKind.CHEST -> R.string.metrics_chest
        BodyMetricKind.WAIST -> R.string.metrics_waist
        BodyMetricKind.HIP -> R.string.metrics_hips
        BodyMetricKind.LEFT_ARM -> R.string.metrics_left_arm
        BodyMetricKind.RIGHT_ARM -> R.string.metrics_right_arm
        BodyMetricKind.LEFT_THIGH -> R.string.metrics_left_thigh
        BodyMetricKind.RIGHT_THIGH -> R.string.metrics_right_thigh
    },
)

@Composable
internal fun weekdayShortName(day: DayOfWeek): String = stringResource(
    when (day) {
        DayOfWeek.MONDAY -> R.string.weekday_short_mon
        DayOfWeek.TUESDAY -> R.string.weekday_short_tue
        DayOfWeek.WEDNESDAY -> R.string.weekday_short_wed
        DayOfWeek.THURSDAY -> R.string.weekday_short_thu
        DayOfWeek.FRIDAY -> R.string.weekday_short_fri
        DayOfWeek.SATURDAY -> R.string.weekday_short_sat
        DayOfWeek.SUNDAY -> R.string.weekday_short_sun
    },
)

@Composable
internal fun weekdayShortNames(): Map<DayOfWeek, String> =
    DayOfWeek.entries.associateWith { weekdayShortName(it) }

private val TEMPLATE_FALLBACK_NAME = Regex("^Ficha #(\\d+)$")

/** Translates domain-generated session titles ("Treino livre", "Ficha #N"). */
@Composable
internal fun sessionDisplayTitle(raw: String): String {
    if (raw == "Treino livre") return stringResource(R.string.session_free_workout)
    TEMPLATE_FALLBACK_NAME.matchEntire(raw)?.let { match ->
        return stringResource(R.string.template_fallback_name, match.groupValues[1].toInt())
    }
    return raw
}

private val DURATION_MINUTES = Regex("^(\\d+) min$")

/** Translates domain-generated duration labels ("menos de 1 min", "N min"). */
@Composable
internal fun sessionDurationText(raw: String): String {
    if (raw == "menos de 1 min") return stringResource(R.string.history_less_than_minute)
    DURATION_MINUTES.matchEntire(raw)?.let { match ->
        return stringResource(R.string.history_minutes, match.groupValues[1].toInt())
    }
    return raw
}

private fun weekdayFromServerLabel(label: String): DayOfWeek? = when (label) {
    "Seg" -> DayOfWeek.MONDAY
    "Ter" -> DayOfWeek.TUESDAY
    "Qua" -> DayOfWeek.WEDNESDAY
    "Qui" -> DayOfWeek.THURSDAY
    "Sex" -> DayOfWeek.FRIDAY
    "Sáb" -> DayOfWeek.SATURDAY
    "Dom" -> DayOfWeek.SUNDAY
    else -> null
}

private fun monthFromServerLabel(label: String): Month? = when (label) {
    "Jan" -> Month.JANUARY
    "Fev" -> Month.FEBRUARY
    "Mar" -> Month.MARCH
    "Abr" -> Month.APRIL
    "Mai" -> Month.MAY
    "Jun" -> Month.JUNE
    "Jul" -> Month.JULY
    "Ago" -> Month.AUGUST
    "Set" -> Month.SEPTEMBER
    "Out" -> Month.OCTOBER
    "Nov" -> Month.NOVEMBER
    "Dez" -> Month.DECEMBER
    else -> null
}

private fun monthShortRes(month: Month): Int = when (month) {
    Month.JANUARY -> R.string.month_short_jan
    Month.FEBRUARY -> R.string.month_short_feb
    Month.MARCH -> R.string.month_short_mar
    Month.APRIL -> R.string.month_short_apr
    Month.MAY -> R.string.month_short_may
    Month.JUNE -> R.string.month_short_jun
    Month.JULY -> R.string.month_short_jul
    Month.AUGUST -> R.string.month_short_aug
    Month.SEPTEMBER -> R.string.month_short_sep
    Month.OCTOBER -> R.string.month_short_oct
    Month.NOVEMBER -> R.string.month_short_nov
    Month.DECEMBER -> R.string.month_short_dec
}

/**
 * Translates the Portuguese domain labels of [ChartBucket] (weekdays,
 * "Sem N", month abbreviations) for display, leaving numeric day-hour
 * labels ("0h", "4h", ...) untouched.
 */
@Composable
internal fun chartBucketLabel(bucket: ChartBucket): String {
    val raw = bucket.label
    weekdayFromServerLabel(raw)?.let { return weekdayShortName(it) }
    monthFromServerLabel(raw)?.let { return stringResource(monthShortRes(it)) }
    val week = Regex("^Sem (\\d+)$").matchEntire(raw)
    if (week != null) return stringResource(R.string.chart_week_bucket, week.groupValues[1].toInt())
    return raw
}

private val LEVEL_UP_TITLE = Regex("^Novo nível: (.+)$")

@Composable
internal fun achievementTitleText(achievement: Achievement): String {
    val title = achievement.title
    LEVEL_UP_TITLE.matchEntire(title)?.let { match ->
        val levelLabel = localizeRankLabel(match.groupValues[1])
        return stringResource(R.string.achievement_level_up_title, levelLabel)
    }
    return when (title) {
        "Primeiro treino concluído" -> stringResource(R.string.achievement_first_workout_title)
        "De volta aos treinos" -> stringResource(R.string.achievement_back_title)
        else -> title
    }
}

@Composable
private fun localizeRankLabel(raw: String): String {
    val tier = RankTier.entries.firstOrNull { raw.startsWith("${it.label} ") }
    val division = if (tier != null) {
        ROMAN_DIVISIONS.indexOf(raw.removePrefix("${tier.label} ")) + 1
    } else 0
    return if (tier != null && division > 0) {
        stringResource(R.string.ranking_level_label, rankTierLabel(tier), romanDivision(division))
    } else raw
}

@Composable
internal fun achievementDetailText(achievement: Achievement): String {
    val detail = achievement.detail
    RankTier.entries.firstOrNull {
        detail == "Medalha e moldura ${it.label} desbloqueadas."
    }?.let { tier ->
        return stringResource(R.string.achievement_level_up_detail, rankTierLabel(tier))
    }
    return when (detail) {
        "O começo da sua história no GymFiik." -> stringResource(R.string.achievement_first_workout_detail)
        "Retorno forte após uma pausa — constância se reconstrói." ->
            stringResource(R.string.achievement_back_detail)
        else -> detail
    }
}

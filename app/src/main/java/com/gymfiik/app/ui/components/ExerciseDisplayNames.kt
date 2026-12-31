package com.gymfiik.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.Exercise

/**
 * Nomes do catálogo seed localizados: o mapa liga o nome em português
 * gravado no banco ao resource do idioma ativo. Exercícios personalizados
 * e itens renomeados pela pessoa NÃO entram no mapa — exibem exatamente o
 * texto que ela digitou. Gerado a partir de SeedExercises.kt; não editar
 * à mão.
 */
internal val SEED_EXERCISE_NAME_RES: Map<String, Int> = mapOf(
    "Supino reto com barra" to R.string.ex_supino_reto_com_barra,
    "Supino inclinado com halteres" to R.string.ex_supino_inclinado_com_halteres,
    "Supino inclinado com barra" to R.string.ex_supino_inclinado_com_barra,
    "Supino com halteres no chão" to R.string.ex_supino_com_halteres_no_chao,
    "Supino horizontal na máquina" to R.string.ex_supino_horizontal_na_maquina,
    "Crucifixo na polia" to R.string.ex_crucifixo_na_polia,
    "Crucifixo inclinado com halteres" to R.string.ex_crucifixo_inclinado_com_halteres,
    "Crucifixo com halteres no banco" to R.string.ex_crucifixo_com_halteres_no_banco,
    "Crucifixo com elástico" to R.string.ex_crucifixo_com_elastico,
    "Máquina de peck" to R.string.ex_maquina_de_peck,
    "Flexão de braço" to R.string.ex_flexao_de_braco,
    "Flexão diamante" to R.string.ex_flexao_diamante,
    "Supino com elástico" to R.string.ex_supino_com_elastico,
    "Supino inclinado na máquina" to R.string.ex_supino_inclinado_na_maquina,
    "Supino unilateral na polia" to R.string.ex_supino_unilateral_na_polia,
    "Crucifixo unilateral na polia" to R.string.ex_crucifixo_unilateral_na_polia,
    "Supino com halteres pegada neutra" to R.string.ex_supino_com_halteres_pegada_neutra,
    "Flexão de braço inclinada" to R.string.ex_flexao_de_braco_inclinada,
    "Puxada frontal na polia" to R.string.ex_puxada_frontal_na_polia,
    "Puxada com pegada aberta" to R.string.ex_puxada_com_pegada_aberta,
    "Puxada assistida na máquina" to R.string.ex_puxada_assistida_na_maquina,
    "Remonto curvado com barra" to R.string.ex_remonto_curvado_com_barra,
    "Remonto na máquina" to R.string.ex_remonto_na_maquina,
    "Remonto cavalinho" to R.string.ex_remonto_cavalinho,
    "Remonto T-bar" to R.string.ex_remonto_t_bar,
    "Remonto unilateral na polia baixa" to R.string.ex_remonto_unilateral_na_polia_baixa,
    "Remonto com haltere" to R.string.ex_remonto_com_haltere,
    "Remonto com elástico" to R.string.ex_remonto_com_elastico,
    "Barra fixa" to R.string.ex_barra_fixa,
    "Pullover na polia" to R.string.ex_pullover_na_polia,
    "Face pull na polia" to R.string.ex_face_pull_na_polia,
    "Puxada alternada (serra)" to R.string.ex_puxada_alternada_serra,
    "Puxada frontal na máquina" to R.string.ex_puxada_frontal_na_maquina,
    "Remonto inclinado na máquina" to R.string.ex_remonto_inclinado_na_maquina,
    "Remonto unilateral na máquina" to R.string.ex_remonto_unilateral_na_maquina,
    "Remonto na polia com pegada neutra" to R.string.ex_remonto_na_polia_com_pegada_neutra,
    "Puxada na barra fixa com pegada aberta" to R.string.ex_puxada_na_barra_fixa_com_pegada_aberta,
    "Face pull com elástico" to R.string.ex_face_pull_com_elastico,
    "Hiperextensão na mesa romana" to R.string.ex_hiperextensao_na_mesa_romana,
    "Hiperextensão com haltere" to R.string.ex_hiperextensao_com_haltere,
    "Ponte lombar no chão" to R.string.ex_ponte_lombar_no_chao,
    "Good morning com barra" to R.string.ex_good_morning_com_barra,
    "Extensão lombar na polia" to R.string.ex_extensao_lombar_na_polia,
    "Hiperextensão com elástico" to R.string.ex_hiperextensao_com_elastico,
    "Desenvolvimento com halteres" to R.string.ex_desenvolvimento_com_halteres,
    "Desenvolvimento com barra" to R.string.ex_desenvolvimento_com_barra,
    "Desenvolvimento na máquina" to R.string.ex_desenvolvimento_na_maquina,
    "Elevação lateral com halteres" to R.string.ex_elevacao_lateral_com_halteres,
    "Elevação lateral na polia" to R.string.ex_elevacao_lateral_na_polia,
    "Elevação lateral caído" to R.string.ex_elevacao_lateral_caido,
    "Elevação frontal com haltere" to R.string.ex_elevacao_frontal_com_haltere,
    "Elevação de ombros com barra" to R.string.ex_elevacao_de_ombros_com_barra,
    "Remada vertical na polia" to R.string.ex_remada_vertical_na_polia,
    "Arnold press" to R.string.ex_arnold_press,
    "Face pull na máquina" to R.string.ex_face_pull_na_maquina,
    "Desenvolvimento com halteres em pé" to R.string.ex_desenvolvimento_com_halteres_em_pe,
    "Elevação lateral no elástico" to R.string.ex_elevacao_lateral_no_elastico,
    "Elevação lateral na máquina" to R.string.ex_elevacao_lateral_na_maquina,
    "Elevação lateral com kettlebell" to R.string.ex_elevacao_lateral_com_kettlebell,
    "Elevação de ombros com halteres" to R.string.ex_elevacao_de_ombros_com_halteres,
    "Remada vertical com halteres" to R.string.ex_remada_vertical_com_halteres,
    "Encolhimento de ombros com halteres" to R.string.ex_encolhimento_de_ombros_com_halteres,
    "Encolhimento de ombros na máquina" to R.string.ex_encolhimento_de_ombros_na_maquina,
    "Remada alta com barra" to R.string.ex_remada_alta_com_barra,
    "Remada alta com haltere" to R.string.ex_remada_alta_com_haltere,
    "Trapézio na polia baixa" to R.string.ex_trapezio_na_polia_baixa,
    "Encolhimento com elástico" to R.string.ex_encolhimento_com_elastico,
    "Rosca direta com barra" to R.string.ex_rosca_direta_com_barra,
    "Rosca alternada com halteres" to R.string.ex_rosca_alternada_com_halteres,
    "Rosca inclineada com halteres" to R.string.ex_rosca_inclineada_com_halteres,
    "Rosca concentrada" to R.string.ex_rosca_concentrada,
    "Rosca na polia baixa" to R.string.ex_rosca_na_polia_baixa,
    "Rosca martelo" to R.string.ex_rosca_martelo,
    "Rosca com elástico" to R.string.ex_rosca_com_elastico,
    "Rosca na máquina" to R.string.ex_rosca_na_maquina,
    "Rosca com kettlebell" to R.string.ex_rosca_com_kettlebell,
    "Rosca com barra EZ" to R.string.ex_rosca_com_barra_ez,
    "Rosca invertida com haltere" to R.string.ex_rosca_invertida_com_haltere,
    "Rosca alternada na polia" to R.string.ex_rosca_alternada_na_polia,
    "Rosca no banco inclinado" to R.string.ex_rosca_no_banco_inclinado,
    "Tríceps na polia (corda)" to R.string.ex_triceps_na_polia_corda,
    "Tríceps na polia com ângulo" to R.string.ex_triceps_na_polia_com_angulo,
    "Tríceps cabeçail com haltere" to R.string.ex_triceps_cabecail_com_haltere,
    "Tríceps testa na polia" to R.string.ex_triceps_testa_na_polia,
    "Tríceps na barra Z" to R.string.ex_triceps_na_barra_z,
    "Tríceps no banco" to R.string.ex_triceps_no_banco,
    "Tríceps mergulho no paralel" to R.string.ex_triceps_mergulho_no_paralel,
    "Tríceps unilateral na polia" to R.string.ex_triceps_unilateral_na_polia,
    "Tríceps na máquina" to R.string.ex_triceps_na_maquina,
    "Tríceps com elástico" to R.string.ex_triceps_com_elastico,
    "Tríceps com kettlebell" to R.string.ex_triceps_com_kettlebell,
    "Tríceps na polia com pegada neutra" to R.string.ex_triceps_na_polia_com_pegada_neutra,
    "Tríceps testa com barra" to R.string.ex_triceps_testa_com_barra,
    "Tríceps no chão" to R.string.ex_triceps_no_chao,
    "Flexão de punho com barra" to R.string.ex_flexao_de_punho_com_barra,
    "Flexão de punho com haltere" to R.string.ex_flexao_de_punho_com_haltere,
    "Extensão de punho com haltere" to R.string.ex_extensao_de_punho_com_haltere,
    "Prónação com haltere" to R.string.ex_pronacao_com_haltere,
    "Supinação com haltere" to R.string.ex_supinacao_com_haltere,
    "Carregamento com kettlebell" to R.string.ex_carregamento_com_kettlebell,
    "Agachamento livre com barra" to R.string.ex_agachamento_livre_com_barra,
    "Agachamento goblet" to R.string.ex_agachamento_goblet,
    "Agachamento na máquina (hack)" to R.string.ex_agachamento_na_maquina_hack,
    "Agachamento na barra Smith" to R.string.ex_agachamento_na_barra_smith,
    "Agachamento sumô com haltere" to R.string.ex_agachamento_sumo_com_haltere,
    "Agachamento búlgaro com halteres" to R.string.ex_agachamento_bulgaro_com_halteres,
    "Afundo com halteres" to R.string.ex_afundo_com_halteres,
    "Leg press 45°" to R.string.ex_leg_press_45,
    "Leg press horizontal" to R.string.ex_leg_press_horizontal,
    "Cadeira extensora" to R.string.ex_cadeira_extensora,
    "Extensão de quadril" to R.string.ex_extensao_de_quadril,
    "Cadeira flexora" to R.string.ex_cadeira_flexora,
    "Stiff" to R.string.ex_stiff,
    "Cadeira adutora" to R.string.ex_cadeira_adutora,
    "Elevação de panturrilha em pé" to R.string.ex_elevacao_de_panturrilha_em_pe,
    "Panturrilha sentado" to R.string.ex_panturrilha_sentado,
    "Agachamento com kettlebell" to R.string.ex_agachamento_com_kettlebell,
    "Agachamento com halter entre as pernas" to R.string.ex_agachamento_com_halter_entre_as_pernas,
    "Leg press unilateral" to R.string.ex_leg_press_unilateral,
    "Cadeira extensora unilateral" to R.string.ex_cadeira_extensora_unilateral,
    "Cadeira flexora unilateral" to R.string.ex_cadeira_flexora_unilateral,
    "Elevação de panturrilha com elástico" to R.string.ex_elevacao_de_panturrilha_com_elastico,
    "Hip thrust com barra" to R.string.ex_hip_thrust_com_barra,
    "Hip thrust na máquina" to R.string.ex_hip_thrust_na_maquina,
    "Elevação de quadril no chão" to R.string.ex_elevacao_de_quadril_no_chao,
    "Passada com haltere" to R.string.ex_passada_com_haltere,
    "Elevação pontal búlgaro" to R.string.ex_elevacao_pontal_bulgaro,
    "Elevação de quadril na polia" to R.string.ex_elevacao_de_quadril_na_polia,
    "Agachamento com elástico no quadril" to R.string.ex_agachamento_com_elastico_no_quadril,
    "Agachamento lateral com elástico" to R.string.ex_agachamento_lateral_com_elastico,
    "Elevação de quadril com elástico no tornozelo" to R.string.ex_elevacao_de_quadril_com_elastico_no_tornozelo,
    "Abdução de quadril na máquina" to R.string.ex_abducao_de_quadril_na_maquina,
    "Agachamento lateral na máquina" to R.string.ex_agachamento_lateral_na_maquina,
    "Elevação pontal no kettlebell" to R.string.ex_elevacao_pontal_no_kettlebell,
    "Elevação de quadril na barra Smith" to R.string.ex_elevacao_de_quadril_na_barra_smith,
    "Elevação de quadril unilateral" to R.string.ex_elevacao_de_quadril_unilateral,
    "Adução de quadril na polia" to R.string.ex_aducao_de_quadril_na_polia,
    "Adução de quadril deitado" to R.string.ex_aducao_de_quadril_deitado,
    "Adução com elástico" to R.string.ex_aducao_com_elastico,
    "Adutores na máquina sentado" to R.string.ex_adutores_na_maquina_sentado,
    "Agachamento com pernas juntas" to R.string.ex_agachamento_com_pernas_juntas,
    "Passada cruzada com haltere" to R.string.ex_passada_cruzada_com_haltere,
    "Abdução de quadril na polia" to R.string.ex_abducao_de_quadril_na_polia,
    "Abdução de quadril deitado" to R.string.ex_abducao_de_quadril_deitado,
    "Abdução com elástico" to R.string.ex_abducao_com_elastico,
    "Abdutores na máquina sentado" to R.string.ex_abdutores_na_maquina_sentado,
    "Agachamento com faixa nos joelhos" to R.string.ex_agachamento_com_faixa_nos_joelhos,
    "Passada lateral com halteres" to R.string.ex_passada_lateral_com_halteres,
    "Elevação de panturrilha na máquina" to R.string.ex_elevacao_de_panturrilha_na_maquina,
    "Panturrilha na polia" to R.string.ex_panturrilha_na_polia,
    "Panturrilha com haltere sentado" to R.string.ex_panturrilha_com_haltere_sentado,
    "Elevação de panturrilha na barra Smith" to R.string.ex_elevacao_de_panturrilha_na_barra_smith,
    "Pular na ponta dos pés" to R.string.ex_pular_na_ponta_dos_pes,
    "Panturrilha com kettlebell" to R.string.ex_panturrilha_com_kettlebell,
    "Prancha" to R.string.ex_prancha,
    "Prancha lateral" to R.string.ex_prancha_lateral,
    "Abdominal crunch" to R.string.ex_abdominal_crunch,
    "Abdominal na máquina" to R.string.ex_abdominal_na_maquina,
    "Abdominal na polia" to R.string.ex_abdominal_na_polia,
    "Elevação de pernas na polia" to R.string.ex_elevacao_de_pernas_na_polia,
    "Dead bug" to R.string.ex_dead_bug,
    "Bird dog" to R.string.ex_bird_dog,
    "Hollow hold" to R.string.ex_hollow_hold,
    "Mountain climber" to R.string.ex_mountain_climber,
    "Russian twist" to R.string.ex_russian_twist,
    "Abdominal com kettlebell" to R.string.ex_abdominal_com_kettlebell,
    "Abdominal reverso" to R.string.ex_abdominal_reverso,
    "Elevação de pernas deitado" to R.string.ex_elevacao_de_pernas_deitado,
    "Elevação de joelhos na polia" to R.string.ex_elevacao_de_joelhos_na_polia,
    "Prancha com elástico" to R.string.ex_prancha_com_elastico,
    "Dead bug com elástico" to R.string.ex_dead_bug_com_elastico,
)

internal val SEED_MUSCLE_GROUP_RES: Map<String, Int> = mapOf(
    "Peito" to R.string.mg_peito,
    "Dorsais" to R.string.mg_dorsais,
    "Lombar" to R.string.mg_lombar,
    "Ombro" to R.string.mg_ombro,
    "Trapézio" to R.string.mg_trapezio,
    "Bíceps" to R.string.mg_biceps,
    "Tríceps" to R.string.mg_triceps,
    "Antebraço" to R.string.mg_antebraco,
    "Pernas" to R.string.mg_pernas,
    "Glúteos" to R.string.mg_gluteos,
    "Adutores" to R.string.mg_adutores,
    "Abdutores" to R.string.mg_abdutores,
    "Panturrilha" to R.string.mg_panturrilha,
    "Core" to R.string.mg_core,
)

internal val SEED_EQUIPMENT_RES: Map<String, Int> = mapOf(
    "Barra" to R.string.eq_barra,
    "Halter" to R.string.eq_halter,
    "Máquina" to R.string.eq_maquina,
    "Polia" to R.string.eq_polia,
    "Elástico" to R.string.eq_elastico,
    "Barra Smith" to R.string.eq_barra_smith,
    "Kettlebell" to R.string.eq_kettlebell,
    "Peso do corpo" to R.string.eq_peso_do_corpo,
)

/**
 * Nome de exibição de um exercício: catálogo traduzido para o idioma
 * ativo; personalizado/renomeado mantém o texto gravado.
 */
@Composable
fun exerciseDisplayName(exercise: Exercise): String =
    exerciseDisplayName(exercise.name, exercise.custom)

@Composable
fun exerciseDisplayName(name: String, custom: Boolean = false): String {
    if (custom) return name
    val resId = SEED_EXERCISE_NAME_RES[name] ?: return name
    return stringResource(resId)
}

/**
 * Non-composable variant for exports/logs: resolves the catalog name in
 * the active locale through [context] (custom/renamed keeps the typed
 * text). Falls back to the stored name when no context is available.
 */
fun exerciseDisplayNameForContext(
    name: String,
    custom: Boolean = false,
    context: android.content.Context? = null,
): String {
    if (custom) return name
    val resId = SEED_EXERCISE_NAME_RES[name] ?: return name
    return context?.getString(resId) ?: name
}

/** Rótulo localizado de um grupo muscular do catálogo (valor desconhecido = como está). */
@Composable
fun muscleGroupDisplayLabel(value: String?): String? {
    if (value == null) return null
    val resId = SEED_MUSCLE_GROUP_RES[value] ?: return value
    return stringResource(resId)
}

/** Rótulo localizado de um equipamento do catálogo (valor desconhecido = como está). */
@Composable
fun equipmentDisplayLabel(value: String?): String? {
    if (value == null) return null
    val resId = SEED_EQUIPMENT_RES[value] ?: return value
    return stringResource(resId)
}

package com.gymfiik.app.data.seed

/**
 * Áreas do corpo usadas como `primaryMuscleGroup` do catálogo seed.
 * São também as fichas criadas por padrão (duas por área), então a
 * lista é curta de propósito: uma chip de filtro por área.
 */
object SeedMuscleGroups {
    const val PEITO = "Peito"
    const val COSTAS = "Costas"
    const val OMBRO = "Ombro"
    const val BICEPS = "Bíceps"
    const val TRICEPS = "Tríceps"
    const val PERNAS = "Pernas"
    const val GLUTEOS = "Glúteos"
    const val CORE = "Core"
}

/** Equipamentos usados como `equipment` — um termo por tipo de carga. */
object SeedEquipment {
    const val BARRA = "Barra"
    const val HALTER = "Halter"
    const val MAQUINA = "Máquina"
    const val POLIA = "Polia"
    const val ELASTICO = "Elástico"
    const val SMITH = "Barra Smith"
    const val KETTLEBELL = "Kettlebell"
    const val PESO_DO_CORPO = "Peso do corpo"
}

/**
 * Um exercício do catálogo que já vem pronto no app: nome, área do
 * corpo, equipamento e uma dica curta de execução ([notes], opcional).
 *
 * Nenhum exercício tem foto — `photoUri` fica null e o usuário anexa a
 * sua pelo formulário, que copia a imagem para o armazenamento interno.
 */
internal data class SeedExercise(
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val notes: String? = null,
)

/**
 * Catálogo de exercícios que o app cria sozinho no primeiro uso:
 * máquinas, pesos livres e calistenia, agrupados por área do corpo.
 * Serve para o usuário já ter com o que montar a primeira ficha em vez
 * de digitar tudo do zero. Pode editar, desativar ou desativar o que não
 * quiser — o catálogo nunca é apagado fisicamente, então histórico de
 * treino continua válido.
 */
internal val SEED_EXERCISES: List<SeedExercise> = listOf(

    // ---------------------------------------------------------------- Peito
    SeedExercise("Supino reto com barra", SeedMuscleGroups.PEITO, SeedEquipment.BARRA,
        "Escápulas e glúteos apoiados no banco, pés firmes no chão."),
    SeedExercise("Supino inclinado com halteres", SeedMuscleGroups.PEITO, SeedEquipment.HALTER,
        "Banco a 30°, cotovelos a 45° do tronco."),
    SeedExercise("Supino inclinado com barra", SeedMuscleGroups.PEITO, SeedEquipment.BARRA),
    SeedExercise("Supino com halteres no chão", SeedMuscleGroups.PEITO, SeedEquipment.HALTER,
        "Joelhos dobrados e ombros apoiados no chão."),
    SeedExercise("Supino horizontal na máquina", SeedMuscleGroups.PEITO, SeedEquipment.MAQUINA,
        "Ajuste a altura do banco até os punhos ficarem na linha dos ombros."),
    SeedExercise("Crucifixo na polia", SeedMuscleGroups.PEITO, SeedEquipment.POLIA,
        "Cotovelos levemente flexionados; abre no peito, não no ombro."),
    SeedExercise("Crucifixo inclinado com halteres", SeedMuscleGroups.PEITO, SeedEquipment.HALTER),
    SeedExercise("Crucifixo com halteres no banco", SeedMuscleGroups.PEITO, SeedEquipment.HALTER),
    SeedExercise("Crucifixo com elástico", SeedMuscleGroups.PEITO, SeedEquipment.ELASTICO),
    SeedExercise("Máquina de peck", SeedMuscleGroups.PEITO, SeedEquipment.MAQUINA),
    SeedExercise("Flexão de braço", SeedMuscleGroups.PEITO, SeedEquipment.PESO_DO_CORPO,
        "Corpo em linha reta dos ombros aos calcanhares."),
    SeedExercise("Flexão diamante", SeedMuscleGroups.PEITO, SeedEquipment.PESO_DO_CORPO,
        "Mãos em losango, cotovelos rentes ao corpo."),
    SeedExercise("Supino com elástico", SeedMuscleGroups.PEITO, SeedEquipment.ELASTICO,
        "Elástico bem tensionado; a força vem de esticar, não de enrolar."),
    SeedExercise("Supino inclinado na máquina", SeedMuscleGroups.PEITO, SeedEquipment.MAQUINA),
    SeedExercise("Supino unilateral na polia", SeedMuscleGroups.PEITO, SeedEquipment.POLIA,
        "Um braço por vez; o outro descansa na coxa."),
    SeedExercise("Crucifixo unilateral na polia", SeedMuscleGroups.PEITO, SeedEquipment.POLIA),
    SeedExercise("Supino com halteres pegada neutra", SeedMuscleGroups.PEITO, SeedEquipment.HALTER,
        "Palmas viradas para dentro — melhor para ombrosinchados."),
    SeedExercise("Flexão de braço inclinada", SeedMuscleGroups.PEITO, SeedEquipment.PESO_DO_CORPO,
        "Mãos mais altas que os ombros: mais peso no peito."),

    // --------------------------------------------------------------- Costas
    SeedExercise("Puxada frontal na polia", SeedMuscleGroups.COSTAS, SeedEquipment.POLIA,
        "Puxe o peito em direção ao banco, sem balancear o tronco."),
    SeedExercise("Puxada com pegada aberta", SeedMuscleGroups.COSTAS, SeedEquipment.POLIA),
    SeedExercise("Puxada assistida na máquina", SeedMuscleGroups.COSTAS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto curvado com barra", SeedMuscleGroups.COSTAS, SeedEquipment.BARRA,
        "Quadril fixo, tronco a 45°; a barra vem até o abdômen."),
    SeedExercise("Remonto na máquina", SeedMuscleGroups.COSTAS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto cavalinho", SeedMuscleGroups.COSTAS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto T-bar", SeedMuscleGroups.COSTAS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto unilateral na polia baixa", SeedMuscleGroups.COSTAS, SeedEquipment.POLIA),
    SeedExercise("Remonto com haltere", SeedMuscleGroups.COSTAS, SeedEquipment.HALTER,
        "Quadril a 90°, cotovelos colados ao corpo."),
    SeedExercise("Remonto com elástico", SeedMuscleGroups.COSTAS, SeedEquipment.ELASTICO),
    SeedExercise("Barra fixa", SeedMuscleGroups.COSTAS, SeedEquipment.PESO_DO_CORPO,
        "Comece com as pernas flexionadas ou com apoio para amortecer a queda."),
    SeedExercise("Pullover na polia", SeedMuscleGroups.COSTAS, SeedEquipment.POLIA),
    SeedExercise("Face pull na polia", SeedMuscleGroups.COSTAS, SeedEquipment.POLIA,
        "Puxe em direção ao rosto, com os punhos para fora."),
    SeedExercise("Puxada alternada (serra)", SeedMuscleGroups.COSTAS, SeedEquipment.POLIA),
    SeedExercise("Puxada frontal na máquina", SeedMuscleGroups.COSTAS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto inclinado na máquina", SeedMuscleGroups.COSTAS, SeedEquipment.MAQUINA,
        "Peito contra o apoio, para o trapézio não roubar o movimento."),
    SeedExercise("Remonto unilateral na máquina", SeedMuscleGroups.COSTAS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto na polia com pegada neutra", SeedMuscleGroups.COSTAS, SeedEquipment.POLIA,
        "Palmas para dentro, como no remonto com haltere."),
    SeedExercise("Puxada na barra fixa com pegada aberta", SeedMuscleGroups.COSTAS,
        SeedEquipment.PESO_DO_CORPO),
    SeedExercise("Face pull com elástico", SeedMuscleGroups.COSTAS, SeedEquipment.ELASTICO,
        "Elástico na altura do rosto; trabalha o rotador do ombro."),

    // --------------------------------------------------------------- Ombro
    SeedExercise("Desenvolvimento com halteres", SeedMuscleGroups.OMBRO, SeedEquipment.HALTER,
        "Costas no banco, mas não prenda o pescoço."),
    SeedExercise("Desenvolvimento com barra", SeedMuscleGroups.OMBRO, SeedEquipment.BARRA),
    SeedExercise("Desenvolvimento na máquina", SeedMuscleGroups.OMBRO, SeedEquipment.MAQUINA),
    SeedExercise("Elevação lateral com halteres", SeedMuscleGroups.OMBRO, SeedEquipment.HALTER,
        "Sobe até a altura dos ombros, com o cotovelo levemente à frente."),
    SeedExercise("Elevação lateral na polia", SeedMuscleGroups.OMBRO, SeedEquipment.POLIA),
    SeedExercise("Elevação lateral caído", SeedMuscleGroups.OMBRO, SeedEquipment.HALTER,
        "Tronco inclinado à frente; trabalha o ombro posterior."),
    SeedExercise("Elevação frontal com haltere", SeedMuscleGroups.OMBRO, SeedEquipment.HALTER),
    SeedExercise("Elevação de ombros com barra", SeedMuscleGroups.OMBRO, SeedEquipment.BARRA),
    SeedExercise("Remada vertical na polia", SeedMuscleGroups.OMBRO, SeedEquipment.POLIA),
    SeedExercise("Arnold press", SeedMuscleGroups.OMBRO, SeedEquipment.HALTER),
    SeedExercise("Face pull na máquina", SeedMuscleGroups.OMBRO, SeedEquipment.MAQUINA,
        "Fortalece o rotador do ombro — bom para começar."),
    SeedExercise("Desenvolvimento com halteres em pé", SeedMuscleGroups.OMBRO, SeedEquipment.HALTER),
    SeedExercise("Elevação lateral no elástico", SeedMuscleGroups.OMBRO, SeedEquipment.ELASTICO),
    SeedExercise("Elevação lateral na máquina", SeedMuscleGroups.OMBRO, SeedEquipment.MAQUINA),
    SeedExercise("Elevação lateral com kettlebell", SeedMuscleGroups.OMBRO, SeedEquipment.KETTLEBELL),
    SeedExercise("Elevação de ombros com halteres", SeedMuscleGroups.OMBRO, SeedEquipment.HALTER,
        "Suba na diagonal, na direção do bolso da calça."),
    SeedExercise("Remada vertical com halteres", SeedMuscleGroups.OMBRO, SeedEquipment.HALTER),

    // --------------------------------------------------------------- Bíceps
    SeedExercise("Rosca direta com barra", SeedMuscleGroups.BICEPS, SeedEquipment.BARRA),
    SeedExercise("Rosca alternada com halteres", SeedMuscleGroups.BICEPS, SeedEquipment.HALTER),
    SeedExercise("Rosca inclineada com halteres", SeedMuscleGroups.BICEPS, SeedEquipment.HALTER,
        "Braço no banco: alonga a cabeça longa do bíceps."),
    SeedExercise("Rosca concentrada", SeedMuscleGroups.BICEPS, SeedEquipment.HALTER),
    SeedExercise("Rosca na polia baixa", SeedMuscleGroups.BICEPS, SeedEquipment.POLIA),
    SeedExercise("Rosca martelo", SeedMuscleGroups.BICEPS, SeedEquipment.HALTER,
        "Pegada neutra, palmas para dentro."),
    SeedExercise("Rosca com elástico", SeedMuscleGroups.BICEPS, SeedEquipment.ELASTICO),
    SeedExercise("Rosca na máquina", SeedMuscleGroups.BICEPS, SeedEquipment.MAQUINA),
    SeedExercise("Rosca com kettlebell", SeedMuscleGroups.BICEPS, SeedEquipment.KETTLEBELL,
        "Segure a kettlebell pelas extremidades, como um martelo."),
    SeedExercise("Rosca com barra EZ", SeedMuscleGroups.BICEPS, SeedEquipment.BARRA,
        "Barra em zig-zag: mais confortável para os punhos."),
    SeedExercise("Rosca invertida com haltere", SeedMuscleGroups.BICEPS, SeedEquipment.HALTER,
        "Palmas para cima; trabalha a cabeça curta."),
    SeedExercise("Rosca alternada na polia", SeedMuscleGroups.BICEPS, SeedEquipment.POLIA),
    SeedExercise("Rosca no banco inclinado", SeedMuscleGroups.BICEPS, SeedEquipment.HALTER),

    // -------------------------------------------------------------- Tríceps
    SeedExercise("Tríceps na polia (corda)", SeedMuscleGroups.TRICEPS, SeedEquipment.POLIA),
    SeedExercise("Tríceps na polia com ângulo", SeedMuscleGroups.TRICEPS, SeedEquipment.POLIA,
        "Cotovelos apontando para o chão."),
    SeedExercise("Tríceps cabeçail com haltere", SeedMuscleGroups.TRICEPS, SeedEquipment.HALTER),
    SeedExercise("Tríceps testa na polia", SeedMuscleGroups.TRICEPS, SeedEquipment.POLIA),
    SeedExercise("Tríceps na barra Z", SeedMuscleGroups.TRICEPS, SeedEquipment.BARRA),
    SeedExercise("Tríceps no banco", SeedMuscleGroups.TRICEPS, SeedEquipment.HALTER),
    SeedExercise("Tríceps mergulho no paralel", SeedMuscleGroups.TRICEPS, SeedEquipment.PESO_DO_CORPO),
    SeedExercise("Tríceps unilateral na polia", SeedMuscleGroups.TRICEPS, SeedEquipment.POLIA),
    SeedExercise("Tríceps na máquina", SeedMuscleGroups.TRICEPS, SeedEquipment.MAQUINA),
    SeedExercise("Tríceps com elástico", SeedMuscleGroups.TRICEPS, SeedEquipment.ELASTICO),
    SeedExercise("Tríceps com kettlebell", SeedMuscleGroups.TRICEPS, SeedEquipment.KETTLEBELL,
        "Kettlebell nas duas mãos, na nuca; cotovelos apontando para frente."),
    SeedExercise("Tríceps na polia com pegada neutra", SeedMuscleGroups.TRICEPS, SeedEquipment.POLIA),
    SeedExercise("Tríceps testa com barra", SeedMuscleGroups.TRICEPS, SeedEquipment.BARRA),
    SeedExercise("Tríceps no chão", SeedMuscleGroups.TRICEPS, SeedEquipment.PESO_DO_CORPO,
        "Deitado, mãos no chão perto da cintura; cotovelos colados ao corpo."),

    // --------------------------------------------------------------- Pernas
    SeedExercise("Agachamento livre com barra", SeedMuscleGroups.PERNAS, SeedEquipment.BARRA,
        "Desce até a altura do joelho, com o joelho na linha do pé."),
    SeedExercise("Agachamento goblet", SeedMuscleGroups.PERNAS, SeedEquipment.HALTER),
    SeedExercise("Agachamento na máquina (hack)", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Agachamento na barra Smith", SeedMuscleGroups.PERNAS, SeedEquipment.SMITH,
        "A guia estabiliza a barra — ótima para aprender o padrão."),
    SeedExercise("Agachamento sumô com haltere", SeedMuscleGroups.PERNAS, SeedEquipment.HALTER),
    SeedExercise("Agachamento búlgaro com halteres", SeedMuscleGroups.PERNAS, SeedEquipment.HALTER),
    SeedExercise("Afundo com halteres", SeedMuscleGroups.PERNAS, SeedEquipment.HALTER),
    SeedExercise("Leg press 45°", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Leg press horizontal", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Cadeira extensora", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Extensão de quadril", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Cadeira flexora", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Stiff", SeedMuscleGroups.PERNAS, SeedEquipment.BARRA,
        "Joelhos levemente flexionados, barra rente às pernas."),
    SeedExercise("Cadeira adutora", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Elevação de panturrilha em pé", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Panturrilha sentado", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Agachamento com kettlebell", SeedMuscleGroups.PERNAS, SeedEquipment.KETTLEBELL,
        "Kettlebell entre as pernas, como um goblet mas puxando para trás."),
    SeedExercise("Agachamento com halter entre as pernas", SeedMuscleGroups.PERNAS, SeedEquipment.HALTER),
    SeedExercise("Leg press unilateral", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Cadeira extensora unilateral", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Cadeira flexora unilateral", SeedMuscleGroups.PERNAS, SeedEquipment.MAQUINA),
    SeedExercise("Elevação de panturrilha com elástico", SeedMuscleGroups.PERNAS,
        SeedEquipment.ELASTICO,
        "Apoie a ponta do pé no elástico e suba as repetições devagar."),

    // -------------------------------------------------------------- Glúteos
    SeedExercise("Hip thrust com barra", SeedMuscleGroups.GLUTEOS, SeedEquipment.BARRA,
        "Queixo baixo e glúteo contraído no topo; não arqueie as costas."),
    SeedExercise("Hip thrust na máquina", SeedMuscleGroups.GLUTEOS, SeedEquipment.MAQUINA),
    SeedExercise("Elevação de quadril no chão", SeedMuscleGroups.GLUTEOS, SeedEquipment.PESO_DO_CORPO),
    SeedExercise("Passada com haltere", SeedMuscleGroups.GLUTEOS, SeedEquipment.HALTER),
    SeedExercise("Elevação pontal búlgaro", SeedMuscleGroups.GLUTEOS, SeedEquipment.HALTER),
    SeedExercise("Elevação de quadril na polia", SeedMuscleGroups.GLUTEOS, SeedEquipment.POLIA),
    SeedExercise("Agachamento com elástico no quadril", SeedMuscleGroups.GLUTEOS, SeedEquipment.ELASTICO),
    SeedExercise("Agachamento lateral com elástico", SeedMuscleGroups.GLUTEOS, SeedEquipment.ELASTICO),
    SeedExercise("Elevação de quadril com elástico no tornozelo", SeedMuscleGroups.GLUTEOS,
        SeedEquipment.ELASTICO,
        "Afaste a perna contra o elástico sem inclinar o tronco."),
    SeedExercise("Abdução de quadril na máquina", SeedMuscleGroups.GLUTEOS, SeedEquipment.MAQUINA),
    SeedExercise("Agachamento lateral na máquina", SeedMuscleGroups.GLUTEOS, SeedEquipment.MAQUINA),
    SeedExercise("Elevação pontal no kettlebell", SeedMuscleGroups.GLUTEOS,
        SeedEquipment.KETTLEBELL),
    SeedExercise("Elevação de quadril na barra Smith", SeedMuscleGroups.GLUTEOS,
        SeedEquipment.SMITH,
        "Quadril na altura do limitador, joelhos levemente flexionados."),
    SeedExercise("Elevação de quadril unilateral", SeedMuscleGroups.GLUTEOS,
        SeedEquipment.PESO_DO_CORPO,
        "Em pé, na frente do apoio, subindo um quadril por vez."),

    // ----------------------------------------------------------------- Core
    SeedExercise("Prancha", SeedMuscleGroups.CORE, SeedEquipment.PESO_DO_CORPO,
        "Corpo em linha reta, com glúteo e abdômen contraídos."),
    SeedExercise("Prancha lateral", SeedMuscleGroups.CORE, SeedEquipment.PESO_DO_CORPO),
    SeedExercise("Abdominal crunch", SeedMuscleGroups.CORE, SeedEquipment.PESO_DO_CORPO),
    SeedExercise("Abdominal na máquina", SeedMuscleGroups.CORE, SeedEquipment.MAQUINA),
    SeedExercise("Abdominal na polia", SeedMuscleGroups.CORE, SeedEquipment.POLIA),
    SeedExercise("Elevação de pernas na polia", SeedMuscleGroups.CORE, SeedEquipment.POLIA),
    SeedExercise("Dead bug", SeedMuscleGroups.CORE, SeedEquipment.PESO_DO_CORPO,
        "Lombar colada no chão o tempo todo."),
    SeedExercise("Bird dog", SeedMuscleGroups.CORE, SeedEquipment.PESO_DO_CORPO),
    SeedExercise("Hollow hold", SeedMuscleGroups.CORE, SeedEquipment.PESO_DO_CORPO),
    SeedExercise("Mountain climber", SeedMuscleGroups.CORE, SeedEquipment.PESO_DO_CORPO),
    SeedExercise("Russian twist", SeedMuscleGroups.CORE, SeedEquipment.HALTER),
    SeedExercise("Abdominal com kettlebell", SeedMuscleGroups.CORE, SeedEquipment.KETTLEBELL,
        "Kettlebell no peito, como se abraçasse uma bola de futebol."),
    SeedExercise("Abdominal reverso", SeedMuscleGroups.CORE, SeedEquipment.PESO_DO_CORPO,
        "Deitado, joelhos dobrados, levante o quadril devagar."),
    SeedExercise("Elevação de pernas deitado", SeedMuscleGroups.CORE, SeedEquipment.PESO_DO_CORPO,
        "Lombar colada no chão; as pernas descem devagar."),
    SeedExercise("Elevação de joelhos na polia", SeedMuscleGroups.CORE, SeedEquipment.POLIA),
    SeedExercise("Prancha com elástico", SeedMuscleGroups.CORE, SeedEquipment.ELASTICO,
        "Elástico nas mãos, braços esticados à frente."),
    SeedExercise("Dead bug com elástico", SeedMuscleGroups.CORE, SeedEquipment.ELASTICO,
        "Elástico entre as mãos: o braço estica, a perna estende."),
)
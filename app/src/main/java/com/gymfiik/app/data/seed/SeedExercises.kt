package com.gymfiik.app.data.seed

/**
 * Áreas do corpo usadas como `primaryMuscleGroup` do catálogo seed.
 * São 14 valores, também usados nas chips de filtro e nas fichas de
 * exemplo: duas por área original, uma para cada área adicionada na v5
 * e duas fichas de corpo inteiro. O catálogo cobre todas elas.
 */
object SeedMuscleGroups {
    const val PEITO = "Peito"
    const val DORSAIS = "Dorsais"
    const val LOMBAR = "Lombar"
    const val OMBRO = "Ombro"
    const val TRAPEZIO = "Trapézio"
    const val BICEPS = "Bíceps"
    const val TRICEPS = "Tríceps"
    const val ANTEBRACO = "Antebraço"
    const val PERNAS = "Pernas"
    const val GLUTEOS = "Glúteos"
    const val ADUTORES = "Adutores"
    const val ABDUTORES = "Abdutores"
    const val PANTURRILHA = "Panturrilha"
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
        "Palmas viradas para dentro — melhor para ombros inchados."),
    SeedExercise("Flexão de braço inclinada", SeedMuscleGroups.PEITO, SeedEquipment.PESO_DO_CORPO,
        "Mãos mais altas que os ombros: mais peso no peito."),

    // -------------------------------------------------------------- Dorsais
    SeedExercise("Puxada frontal na polia", SeedMuscleGroups.DORSAIS, SeedEquipment.POLIA,
        "Puxe o peito em direção ao banco, sem balancear o tronco."),
    SeedExercise("Puxada com pegada aberta", SeedMuscleGroups.DORSAIS, SeedEquipment.POLIA),
    SeedExercise("Puxada assistida na máquina", SeedMuscleGroups.DORSAIS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto curvado com barra", SeedMuscleGroups.DORSAIS, SeedEquipment.BARRA,
        "Quadril fixo, tronco a 45°; a barra vem até o abdômen."),
    SeedExercise("Remonto na máquina", SeedMuscleGroups.DORSAIS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto cavalinho", SeedMuscleGroups.DORSAIS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto T-bar", SeedMuscleGroups.DORSAIS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto unilateral na polia baixa", SeedMuscleGroups.DORSAIS, SeedEquipment.POLIA),
    SeedExercise("Remonto com haltere", SeedMuscleGroups.DORSAIS, SeedEquipment.HALTER,
        "Quadril a 90°, cotovelos colados ao corpo."),
    SeedExercise("Remonto com elástico", SeedMuscleGroups.DORSAIS, SeedEquipment.ELASTICO),
    SeedExercise("Barra fixa", SeedMuscleGroups.DORSAIS, SeedEquipment.PESO_DO_CORPO,
        "Comece com as pernas flexionadas ou com apoio para amortecer a queda."),
    SeedExercise("Pullover na polia", SeedMuscleGroups.DORSAIS, SeedEquipment.POLIA),
    SeedExercise("Face pull na polia", SeedMuscleGroups.DORSAIS, SeedEquipment.POLIA,
        "Puxe em direção ao rosto, com os punhos para fora."),
    SeedExercise("Puxada alternada (serra)", SeedMuscleGroups.DORSAIS, SeedEquipment.POLIA),
    SeedExercise("Puxada frontal na máquina", SeedMuscleGroups.DORSAIS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto inclinado na máquina", SeedMuscleGroups.DORSAIS, SeedEquipment.MAQUINA,
        "Peito contra o apoio, para o trapézio não roubar o movimento."),
    SeedExercise("Remonto unilateral na máquina", SeedMuscleGroups.DORSAIS, SeedEquipment.MAQUINA),
    SeedExercise("Remonto na polia com pegada neutra", SeedMuscleGroups.DORSAIS, SeedEquipment.POLIA,
        "Palmas para dentro, como no remonto com haltere."),
    SeedExercise("Puxada na barra fixa com pegada aberta", SeedMuscleGroups.DORSAIS,
        SeedEquipment.PESO_DO_CORPO),
    SeedExercise("Face pull com elástico", SeedMuscleGroups.DORSAIS, SeedEquipment.ELASTICO,
        "Elástico na altura do rosto; trabalha o rotador do ombro."),

    // --------------------------------------------------------------- Lombar
    SeedExercise("Hiperextensão na mesa romana", SeedMuscleGroups.LOMBAR, SeedEquipment.MAQUINA,
        "Desça devagar e suba esticando o quadril, sem arquear demais."),
    SeedExercise("Hiperextensão com haltere", SeedMuscleGroups.LOMBAR, SeedEquipment.HALTER,
        "Haltere contra o peito; tronco firme durante o movimento."),
    SeedExercise("Ponte lombar no chão", SeedMuscleGroups.LOMBAR, SeedEquipment.PESO_DO_CORPO,
        "Glúteos e lombar sobem juntos; segure um segundo no topo."),
    SeedExercise("Good morning com barra", SeedMuscleGroups.LOMBAR, SeedEquipment.BARRA,
        "Dobre o quadril com a barra nos ombros, mantendo os joelhos leves."),
    SeedExercise("Extensão lombar na polia", SeedMuscleGroups.LOMBAR, SeedEquipment.POLIA,
        "Puxe o tronco para trás contra a carga, no ritmo do quadril."),
    SeedExercise("Hiperextensão com elástico", SeedMuscleGroups.LOMBAR, SeedEquipment.ELASTICO,
        "Elástico preso no quadril; controle bem a volta."),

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

    // ------------------------------------------------------------- Trapézio
    SeedExercise("Encolhimento de ombros com halteres", SeedMuscleGroups.TRAPEZIO, SeedEquipment.HALTER,
        "Suba os ombros na direção das orelhas e desça devagar."),
    SeedExercise("Encolhimento de ombros na máquina", SeedMuscleGroups.TRAPEZIO, SeedEquipment.MAQUINA,
        "Apoio no peito para o movimento ficar só no trapézio."),
    SeedExercise("Remada alta com barra", SeedMuscleGroups.TRAPEZIO, SeedEquipment.BARRA,
        "Puxe até o peito com os cotovelos bem abertos."),
    SeedExercise("Remada alta com haltere", SeedMuscleGroups.TRAPEZIO, SeedEquipment.HALTER,
        "Um haltere por vez, sem jogar o tronco para trás."),
    SeedExercise("Trapézio na polia baixa", SeedMuscleGroups.TRAPEZIO, SeedEquipment.POLIA,
        "Puxe a polia na diagonal, do lado do corpo até o ombro."),
    SeedExercise("Encolhimento com elástico", SeedMuscleGroups.TRAPEZIO, SeedEquipment.ELASTICO,
        "Elástico sob os pés; segure o topo antes de voltar."),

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

    // ------------------------------------------------------------ Antebraço
    SeedExercise("Flexão de punho com barra", SeedMuscleGroups.ANTEBRACO, SeedEquipment.BARRA,
        "Punhos na borda do banco; suba sem mexer o antebraço."),
    SeedExercise("Flexão de punho com haltere", SeedMuscleGroups.ANTEBRACO, SeedEquipment.HALTER,
        "Banco de apoio, uma mão por vez; punho vai de baixo para cima."),
    SeedExercise("Extensão de punho com haltere", SeedMuscleGroups.ANTEBRACO, SeedEquipment.HALTER,
        "Dorso da mão virado para cima na borda do banco."),
    SeedExercise("Prónação com haltere", SeedMuscleGroups.ANTEBRACO, SeedEquipment.HALTER,
        "Gire o punho devagar, sem virar o ombro."),
    SeedExercise("Supinação com haltere", SeedMuscleGroups.ANTEBRACO, SeedEquipment.HALTER,
        "Cotovelo apoiado na coxa; gire a palma para cima."),
    SeedExercise("Carregamento com kettlebell", SeedMuscleGroups.ANTEBRACO, SeedEquipment.KETTLEBELL,
        "Segure firme e ande com o tronco ereto, sem balançar."),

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

    // ------------------------------------------------------------- Adutores
    SeedExercise("Adução de quadril na polia", SeedMuscleGroups.ADUTORES, SeedEquipment.POLIA,
        "Puxe a perna em direção ao centro com o tronco apoiado."),
    SeedExercise("Adução de quadril deitado", SeedMuscleGroups.ADUTORES, SeedEquipment.PESO_DO_CORPO,
        "Deitado de lado, perna de cima cruza por baixo devagar."),
    SeedExercise("Adução com elástico", SeedMuscleGroups.ADUTORES, SeedEquipment.ELASTICO,
        "Faixa presa nos joelhos; junte as pernas contra a resistência."),
    SeedExercise("Adutores na máquina sentado", SeedMuscleGroups.ADUTORES, SeedEquipment.MAQUINA,
        "Ajuste o banco e feche as pernas sem empurrar com o tronco."),
    SeedExercise("Agachamento com pernas juntas", SeedMuscleGroups.ADUTORES, SeedEquipment.PESO_DO_CORPO,
        "Pés encostados, joelhos alinhados na descida."),
    SeedExercise("Passada cruzada com haltere", SeedMuscleGroups.ADUTORES, SeedEquipment.HALTER,
        "Cruze um pé atrás do outro e desça controlando o quadril."),

    // ------------------------------------------------------------ Abdutores
    SeedExercise("Abdução de quadril na polia", SeedMuscleGroups.ABDUTORES, SeedEquipment.POLIA,
        "Afaste a perna para o lado, voltando sem deixar a carga cair."),
    SeedExercise("Abdução de quadril deitado", SeedMuscleGroups.ABDUTORES, SeedEquipment.PESO_DO_CORPO,
        "Deitado de lado, abra a perna de cima sem girar o quadril."),
    SeedExercise("Abdução com elástico", SeedMuscleGroups.ABDUTORES, SeedEquipment.ELASTICO,
        "Faixa acima dos joelhos; abra e segure um instante."),
    SeedExercise("Abdutores na máquina sentado", SeedMuscleGroups.ABDUTORES, SeedEquipment.MAQUINA,
        "Encosto firme no banco; abra as pernas até a parada da máquina."),
    SeedExercise("Agachamento com faixa nos joelhos", SeedMuscleGroups.ABDUTORES, SeedEquipment.ELASTICO,
        "Faixa leve empurrando os joelhos para dentro; resista na descida."),
    SeedExercise("Passada lateral com halteres", SeedMuscleGroups.ABDUTORES, SeedEquipment.HALTER,
        "Passo lateral longo, quadril baixo e joelho na linha do pé."),

    // ---------------------------------------------------------- Panturrilha
    SeedExercise("Elevação de panturrilha na máquina", SeedMuscleGroups.PANTURRILHA, SeedEquipment.MAQUINA,
        "Suba na ponta dos pés e desça até o calcanhar encostar."),
    SeedExercise("Panturrilha na polia", SeedMuscleGroups.PANTURRILHA, SeedEquipment.POLIA,
        "Ponta do pé no apoio da polia; suba devagar e segure."),
    SeedExercise("Panturrilha com haltere sentado", SeedMuscleGroups.PANTURRILHA, SeedEquipment.HALTER,
        "Haltere sobre os joelhos; calcanhar sobe e desce sem balanço."),
    SeedExercise("Elevação de panturrilha na barra Smith", SeedMuscleGroups.PANTURRILHA, SeedEquipment.SMITH,
        "Barra apoiada nos ombros, ponta dos pés em um degrau."),
    SeedExercise("Pular na ponta dos pés", SeedMuscleGroups.PANTURRILHA, SeedEquipment.PESO_DO_CORPO,
        "Pequenos saltos sem apoiar os calcanhares no chão."),
    SeedExercise("Panturrilha com kettlebell", SeedMuscleGroups.PANTURRILHA, SeedEquipment.KETTLEBELL,
        "Kettlebell preso ao peito; uma perna por vez, se precisar."),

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
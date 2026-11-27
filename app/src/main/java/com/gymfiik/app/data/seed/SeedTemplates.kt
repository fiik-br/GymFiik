package com.gymfiik.app.data.seed

/**
 * Uma linha de uma ficha seed: o exercício é referenciado por nome
 * (o id só existe depois que o catálogo é inserido) e carrega o alvo
 * de séries, reps e descanso que o editor de ficha entende.
 */
internal data class SeedTemplateLine(
    val exerciseName: String,
    val targetSets: Int? = null,
    val targetRepsMin: Int? = null,
    val targetRepsMax: Int? = null,
    val restSeconds: Int? = null,
    val notes: String? = null,
)

/** Uma ficha seed: nome, uma dica curta e as linhas na ordem de execução. */
internal data class SeedTemplate(
    val name: String,
    val notes: String? = null,
    val lines: List<SeedTemplateLine>,
)

/**
 * Fichas que o app cria no primeiro uso: duas por área original (uma
 * mais forte, uma mais leve/máquina), uma para cada área nova da v5 e
 * duas de corpo inteiro. Servem
 * como ponto de partida — dá para renomear, ajustar séries, arquivar ou
 * desativar qualquer uma sem perder o histórico de quem já treinou nelas.
 */
internal val SEED_TEMPLATES: List<SeedTemplate> = listOf(

    // ---------------------------------------------------------------- Peito
    SeedTemplate(
        "Peito A",
        "Foco em força: primeiro os compostos, depois o peitoral isolado.",
        listOf(
            SeedTemplateLine("Supino inclinado com barra", 4, 6, 8, 120),
            SeedTemplateLine("Supino com halteres no chão", 3, 8, 12, 90),
            SeedTemplateLine("Crucifixo na polia", 3, 12, 15, 60),
            SeedTemplateLine("Elevação lateral com halteres", 3, 12, 15, 60),
            SeedTemplateLine("Tríceps na polia (corda)", 3, 10, 12, 60),
        ),
    ),
    SeedTemplate(
        "Peito B",
        "Mais máquinas e abertura de peito — boa opção quando a academia está cheia.",
        listOf(
            SeedTemplateLine("Supino horizontal na máquina", 4, 8, 12, 90),
            SeedTemplateLine("Crucifixo inclinado com halteres", 3, 12, 15, 60),
            SeedTemplateLine("Flexão de braço", 3, 8, 15, 60, notes = "Tente até a falha técnica."),
            SeedTemplateLine("Tríceps testa na polia", 3, 12, 15, 60),
            SeedTemplateLine("Elevação frontal com haltere", 3, 12, 15, 45),
        ),
    ),

    // --------------------------------------------------------------- Costas
    SeedTemplate(
        "Costas A",
        "Puxada + remonto: o básico de costas com barra e polia.",
        listOf(
            SeedTemplateLine("Puxada frontal na polia", 4, 8, 10, 90),
            SeedTemplateLine("Remonto curvado com barra", 4, 8, 10, 120),
            SeedTemplateLine("Remonto unilateral na polia baixa", 3, 10, 12, 60),
            SeedTemplateLine("Rosca direta com barra", 3, 10, 12, 60),
            SeedTemplateLine("Prancha", 3, restSeconds = 45, notes = "Segure 30 a 45 segundos por série."),
        ),
    ),
    SeedTemplate(
        "Costas B",
        "Remaque puxando o próprio peso e mais volume nas máquinas.",
        listOf(
            SeedTemplateLine("Barra fixa", 4, 5, 10, 90, notes = "Use a puxada assistida se ainda não completa."),
            SeedTemplateLine("Remonto cavalinho", 4, 10, 12, 90),
            SeedTemplateLine("Pullover na polia", 3, 12, 15, 60),
            SeedTemplateLine("Remonto com haltere", 3, 10, 12, 60),
            SeedTemplateLine("Abdominal na máquina", 3, 12, 15, 60),
        ),
    ),

    // --------------------------------------------------------------- Ombro
    SeedTemplate(
        "Ombro A",
        "Desenvolvimento e lateral — o par que constrói ombro.",
        listOf(
            SeedTemplateLine("Desenvolvimento com halteres", 4, 8, 10, 90),
            SeedTemplateLine("Elevação lateral com halteres", 4, 12, 15, 60),
            SeedTemplateLine("Elevação frontal com haltere", 3, 12, 15, 45),
            SeedTemplateLine("Tríceps cabeçail com haltere", 3, 10, 12, 60),
            SeedTemplateLine("Rosca martelo", 3, 12, 15, 45),
        ),
    ),
    SeedTemplate(
        "Ombro B",
        "Mais máquinas e um trabalho de rotador para o ombro aguentar a semana.",
        listOf(
            SeedTemplateLine("Desenvolvimento na máquina", 4, 8, 12, 90),
            SeedTemplateLine("Elevação lateral na polia", 4, 12, 15, 60),
            SeedTemplateLine("Face pull na máquina", 3, 15, 20, 45),
            SeedTemplateLine("Elevação de ombros com barra", 3, 10, 12, 60),
            SeedTemplateLine("Elevação lateral caído", 3, 12, 15, 45),
        ),
    ),

    // --------------------------------------------------------------- Bíceps
    SeedTemplate(
        "Bíceps A",
        "Barra para força, inclinado para sentir a cabeça longa.",
        listOf(
            SeedTemplateLine("Rosca direta com barra", 4, 8, 10, 90),
            SeedTemplateLine("Rosca inclineada com halteres", 3, 10, 12, 60),
            SeedTemplateLine("Rosca martelo", 3, 12, 15, 45),
            SeedTemplateLine("Tríceps na barra Z", 3, 10, 12, 60),
            SeedTemplateLine("Remonto na máquina", 3, 10, 12, 60),
        ),
    ),
    SeedTemplate(
        "Bíceps B",
        "Mais repetições, pegada neutra e um puxão para o braço inteiro.",
        listOf(
            SeedTemplateLine("Rosca alternada com halteres", 4, 10, 12, 60),
            SeedTemplateLine("Rosca na polia baixa", 3, 12, 15, 60),
            SeedTemplateLine("Rosca concentrada", 3, 12, 15, 45),
            SeedTemplateLine("Tríceps no banco", 3, 10, 12, 60),
            SeedTemplateLine("Remonto curvado com barra", 3, 10, 12, 90),
        ),
    ),

    // -------------------------------------------------------------- Tríceps
    SeedTemplate(
        "Tríceps A",
        "Polia primeiro, halter depois — o braço cresce rápido aqui.",
        listOf(
            SeedTemplateLine("Tríceps na polia (corda)", 4, 10, 12, 60),
            SeedTemplateLine("Tríceps cabeçail com haltere", 3, 10, 12, 60),
            SeedTemplateLine("Tríceps na barra Z", 3, 8, 10, 60),
            SeedTemplateLine("Rosca direta com barra", 3, 10, 12, 60),
            SeedTemplateLine("Crucifixo inclinado com halteres", 3, 12, 15, 60),
        ),
    ),
    SeedTemplate(
        "Tríceps B",
        "Variações de ângulo no ombro, com peitoral e lateral para fechar.",
        listOf(
            SeedTemplateLine("Tríceps na polia com ângulo", 4, 12, 15, 60),
            SeedTemplateLine("Tríceps testa na polia", 3, 12, 15, 60),
            SeedTemplateLine("Tríceps no banco", 3, 10, 12, 60),
            SeedTemplateLine("Elevação lateral com halteres", 3, 12, 15, 45),
            SeedTemplateLine("Supino inclinado com halteres", 3, 10, 12, 90),
        ),
    ),

    // --------------------------------------------------------------- Pernas
    SeedTemplate(
        "Pernas A",
        "Agachamento, leg press e as cadeiras para quadríceps e posterior.",
        listOf(
            SeedTemplateLine("Agachamento livre com barra", 4, 6, 8, 120),
            SeedTemplateLine("Leg press 45°", 3, 10, 12, 120),
            SeedTemplateLine("Cadeira extensora", 3, 12, 15, 60),
            SeedTemplateLine("Cadeira flexora", 3, 10, 12, 60),
            SeedTemplateLine("Elevação de panturrilha em pé", 4, 12, 15, 45),
        ),
    ),
    SeedTemplate(
        "Pernas B",
        "Menos peso, mais controle: posterior, unilateral e panturrilha sentado.",
        listOf(
            SeedTemplateLine("Stiff", 4, 8, 10, 90),
            SeedTemplateLine("Agachamento goblet", 3, 10, 12, 90),
            SeedTemplateLine("Agachamento búlgaro com halteres", 3, 10, 12, 60),
            SeedTemplateLine("Panturrilha sentado", 3, 15, 20, 45),
            SeedTemplateLine("Prancha", 3, restSeconds = 45, notes = "Segure 30 a 45 segundos por série."),
        ),
    ),

    // -------------------------------------------------------------- Glúteos
    SeedTemplate(
        "Glúteos A",
        "Hip thrust e agachamento: o par que mais força glútea.",
        listOf(
            SeedTemplateLine("Hip thrust com barra", 4, 8, 10, 90),
            SeedTemplateLine("Agachamento livre com barra", 4, 8, 10, 120),
            SeedTemplateLine("Elevação pontal búlgaro", 3, 10, 12, 60),
            SeedTemplateLine("Passada com haltere", 3, 10, 12, 60),
            SeedTemplateLine("Prancha lateral", 3, restSeconds = 45, notes = "30 a 40 segundos de cada lado."),
        ),
    ),
    SeedTemplate(
        "Glúteos B",
        "Carga leve e alta repetição — bom para sentir o glúteo working.",
        listOf(
            SeedTemplateLine("Hip thrust na máquina", 4, 10, 12, 90),
            SeedTemplateLine("Agachamento com elástico no quadril", 3, 15, 20, 60),
            SeedTemplateLine("Elevação de quadril na polia", 3, 12, 15, 60),
            SeedTemplateLine("Agachamento na barra Smith", 3, 10, 12, 90),
            SeedTemplateLine("Bird dog", 3, 10, 12, 45, notes = "10 a 12 repetições de cada lado."),
        ),
    ),

    // ----------------------------------------------------------------- Core
    SeedTemplate(
        "Core A",
        "Prancha, crunch na máquina e anti-rotação.",
        listOf(
            SeedTemplateLine("Prancha", 3, restSeconds = 45, notes = "Segure 30 a 45 segundos por série."),
            SeedTemplateLine("Abdominal na máquina", 3, 12, 15, 60),
            SeedTemplateLine("Elevação de pernas na polia", 3, 12, 15, 60),
            SeedTemplateLine("Russian twist", 3, 15, 20, 45),
            SeedTemplateLine("Dead bug", 3, 10, 12, 45, notes = "10 a 12 repetições de cada lado."),
        ),
    ),
    SeedTemplate(
        "Core B",
        "Tempo segurado e movimento rápido, para fechar o treino.",
        listOf(
            SeedTemplateLine("Abdominal crunch", 3, 15, 20, 45),
            SeedTemplateLine("Hollow hold", 3, restSeconds = 45, notes = "Segure cerca de 30 segundos."),
            SeedTemplateLine("Mountain climber", 3, 20, 30, 45),
            SeedTemplateLine("Bird dog", 3, 10, 12, 45, notes = "10 a 12 repetições de cada lado."),
            SeedTemplateLine("Abdominal na polia", 3, 12, 15, 60),
        ),
    ),

    // ------------------------------------------------------- Áreas da v5
    SeedTemplate(
        "Lombar A",
        "Mesa romana e trabalho de quadril para a lombar.",
        listOf(
            SeedTemplateLine("Hiperextensão na mesa romana", 3, 10, 12, 60),
            SeedTemplateLine("Good morning com barra", 3, 8, 10, 90),
            SeedTemplateLine("Ponte lombar no chão", 3, 12, 15, 45),
        ),
    ),
    SeedTemplate(
        "Trapézio A",
        "Encolhimento e remada alta para o trapézio.",
        listOf(
            SeedTemplateLine("Encolhimento de ombros com halteres", 4, 10, 12, 60),
            SeedTemplateLine("Remada alta com barra", 3, 10, 12, 60),
            SeedTemplateLine("Trapézio na polia baixa", 3, 12, 15, 45),
        ),
    ),
    SeedTemplate(
        "Antebraço A",
        "Flexão, extensão e pegada para o antebraço.",
        listOf(
            SeedTemplateLine("Flexão de punho com barra", 3, 12, 15, 45),
            SeedTemplateLine("Extensão de punho com haltere", 3, 12, 15, 45),
            SeedTemplateLine("Carregamento com kettlebell", 3, 30, 45, 60,
                notes = "Segundos de pegada por mão."),
        ),
    ),
    SeedTemplate(
        "Adutores A",
        "Adução em máquina e polia, com controle na volta.",
        listOf(
            SeedTemplateLine("Adutores na máquina sentado", 3, 12, 15, 60),
            SeedTemplateLine("Adução de quadril na polia", 3, 12, 15, 60),
            SeedTemplateLine("Adução com elástico", 3, 15, 20, 45),
        ),
    ),
    SeedTemplate(
        "Abdutores A",
        "Abertura de quadril em máquina, polia e chão.",
        listOf(
            SeedTemplateLine("Abdutores na máquina sentado", 3, 12, 15, 60),
            SeedTemplateLine("Abdução de quadril na polia", 3, 12, 15, 60),
            SeedTemplateLine("Abdução de quadril deitado", 3, 15, 20, 45),
        ),
    ),
    SeedTemplate(
        "Panturrilha A",
        "Ponta dos pés em máquina, polia e calistenia.",
        listOf(
            SeedTemplateLine("Elevação de panturrilha na máquina", 4, 12, 15, 45),
            SeedTemplateLine("Panturrilha na polia", 3, 15, 20, 45),
            SeedTemplateLine("Pular na ponta dos pés", 3, 20, 30, 45),
        ),
    ),

    // -------------------------------------------------------- Corpo inteiro
    SeedTemplate(
        "Full Body A",
        "Um exercício por grupo, para treinar quando só dá para ir uma vez por semana.",
        listOf(
            SeedTemplateLine("Agachamento livre com barra", 4, 8, 10, 120),
            SeedTemplateLine("Remonto curvado com barra", 4, 8, 10, 120),
            SeedTemplateLine("Supino inclinado com halteres", 3, 10, 12, 90),
            SeedTemplateLine("Puxada frontal na polia", 3, 10, 12, 90),
            SeedTemplateLine("Prancha", 3, restSeconds = 45, notes = "Segure 30 a 45 segundos por série."),
        ),
    ),
    SeedTemplate(
        "Full Body B",
        "Versão com máquinas, para quem está começando e quer mais movimento.",
        listOf(
            SeedTemplateLine("Agachamento goblet", 3, 10, 12, 90),
            SeedTemplateLine("Remonto cavalinho", 4, 10, 12, 90),
            SeedTemplateLine("Crucifixo na polia", 3, 12, 15, 60),
            SeedTemplateLine("Elevação lateral na polia", 3, 15, 20, 60),
            SeedTemplateLine("Prancha lateral", 3, restSeconds = 45, notes = "30 a 40 segundos de cada lado."),
        ),
    ),
)

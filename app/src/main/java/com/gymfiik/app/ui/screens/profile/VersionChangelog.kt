package com.gymfiik.app.ui.screens.profile

/**
 * Histórico completo de versões exibido no log de versões (Sobre).
 * A versão atual continua no diálogo de notas de release; este log
 * guarda todas as versões, da 0.1.0 em diante.
 */
internal data class VersionChangelogEntry(
    val version: String,
    val highlight: String,
    val newItems: List<String> = emptyList(),
    val fixItems: List<String> = emptyList(),
)

internal val VERSION_CHANGELOG: List<VersionChangelogEntry> = listOf(
    VersionChangelogEntry(
        version = "0.1.29",
        highlight = "Histórico em CSV, evolução e lembretes locais",
        newItems = listOf(
            "Histórico: exportação de todos os treinos concluídos em CSV, com data, ficha, exercício, série, tipo, reps, carga, RPE e observações",
            "Evolução por exercício no Histórico com carga máxima, 1RM estimado (Epley) e selo de recorde pessoal na sessão",
            "Lembretes locais de treino nos dias das fichas e aviso quando você fica 7 dias sem um backup novo, ligados em Configurações (funcionam offline)",
            "Alerta de descanso com vibração e som ao terminar, e tela sempre ligada durante a sessão",
            "APK de release só com arquiteturas ARM (armeabi-v7a e arm64-v8a), cerca de 4,5 MB menor; debug e testes mantêm x86/x86_64",
            "CI no GitHub Actions rodando testes unitários e lintRelease em push e pull request",
        ),
        fixItems = listOf(
            "Lint zerado em erros e avisos e recursos/strings não usados removidos dos 7 idiomas",
            "Dependências atualizadas (Compose BOM 2026.12.00, Room 2.8.5, SQLCipher 4.22.0, Gradle 9.9.4), SECURITY.md e documentação de releases em dia",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.28",
        highlight = "Textos traduzidos e CSV mais claro",
        newItems = listOf(
            "Avisos, erros de validação, backup automático, histórico, perfil, recuperação de banco e ferramentas agora seguem o idioma escolhido",
            "Gráficos, medalhas, molduras, títulos, dias da semana e meses localizados nos cartões e retrospectivas",
            "Exportação de métricas em CSV mostra confirmação de sucesso, aviso de erro e orientação quando ainda não há medidas",
        ),
        fixItems = listOf(
            "Aviso de descanso concluído aparece uma única vez a cada descanso, sem repetir em cada atualização da tela",
            "Pequenos erros de digitação corrigidos em nomes e orientações de exercícios do catálogo",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.27",
        highlight = "Pet mais vivo na sessão",
        newItems = listOf(
            "Pet da sessão ganhou mais reações: falas diferentes por tipo de série, primeira série e a cada 5 séries, além de reação à metade e ao fim do descanso e ao toque único",
            "Balão de fala do pet fica mais tempo visível a cada série concluída (2,6 s) e ao finalizar o treino (3,2 s)",
            "Toque duplo no pet continua voltando ao canto padrão, agora com mensagem própria",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.26",
        highlight = "Tipos de série e pet interativo",
        newItems = listOf(
            "Marque cada série como Aquecimento, Principal, Back-off ou Falha (os rótulos aparecem nos 7 idiomas)",
            "Escolha em Configurações se séries de aquecimento contam para ranking, XP, volume, recordes e progresso (padrão: não)",
            "O pet da sessão agora é arrastável, guarda a posição entre treinos, fala ao registrar série e volta ao canto padrão com toque duplo",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.25",
        highlight = "Dias de treino e XP do Companheiro",
        newItems = listOf(
            "Escolha quantos dias da semana você treina: a sequência não se perde nos dias de descanso (quem atualiza vê só essa pergunta)",
            "O XP ganho (tarefas, baús e desafios) agora evolui o Companheiro",
            "UI de criar desafio e de perfil reorganizadas, sem texto espremido",
            "Remover desafios pessoais também dá para fazer em Configurações",
        ),
        fixItems = listOf(
            "Treinos e cargas mostra os períodos Dia, Semana, Mês e Ano corretamente",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.24",
        highlight = "Correções de problemas de versões antigas",
        fixItems = listOf(
            "Correções de problemas de versões antigas",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.23",
        highlight = "Treinos de dias anteriores",
        newItems = listOf(
            "Escolha um dia anterior na Home e comece a ficha dele: ao concluir, o app pergunta se o treino conta para o dia perdido ou para hoje no histórico e na métrica de comparação",
        ),
        fixItems = listOf(
            "Corrigido o travamento ao abrir a tela de treino com o companheiro da sessão",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.22",
        highlight = "Verificação de atualização a cada abertura",
        newItems = listOf(
            "O app checa novas versões a cada abertura (padrão); em Configurações é possível limitar a 1, 2, 4 ou 8 vezes por dia",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.21",
        highlight = "Catálogo de exercícios traduzido",
        fixItems = listOf(
            "Trocar o idioma agora traduz os 171 exercícios do catálogo — antes os nomes ficavam em português",
        ),
        newItems = listOf(
            "Grupos musculares e equipamentos do catálogo também localizados",
            "A busca do catálogo encontra o nome no idioma escolhido",
            "Exercícios personalizados e renomeados mantêm exatamente o texto digitado",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.20",
        highlight = "Correções de idioma e da configuração inicial",
        fixItems = listOf(
            "A troca de idioma agora vale de verdade: o reinício reaplica o idioma escolhido em todas as telas, diálogos e avisos do sistema",
            "O botão final da configuração inicial e o “Pular configuração” saem da tela na hora, sem precisar fechar o app",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.19",
        highlight = "Companheiro com vida e correções de idioma",
        newItems = listOf(
            "Pet da sequência acompanha o treino: pulinho a cada série, comemoração ao concluir e crescimento dentro do estágio",
            "Trocar de idioma mostra um aviso de reinício e reaplica o novo idioma em todas as telas",
            "Logs do app (backup e desbloqueio) seguem o idioma ativo",
        ),
        fixItems = listOf(
            "Botão final da configuração inicial agora leva ao app em vez de ficar na tela",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.18",
        highlight = "Perfil leve, água com gráfico e tarefas premiadas",
        newItems = listOf(
            "Vitrine de medalhas resumida no Perfil: faixa de conquistadas e grade completa sob demanda",
            "Água: atalhos +200/+250/+500 ml, registro personalizado, animação ao adicionar e gráfico de semana, mês e ano com a meta diária",
            "Tarefas: animação ao concluir, roleta de XP de 1,5s (10/25/50 com chances iguais) e teto de 5 tarefas pagando XP por dia",
            "Última métrica da tela inicial pela ficha do dia selecionado, comparando a mesma ficha",
            "Áreas rápidas: Exercícios vira Catálogo de exercícios",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.17",
        highlight = "Idioma do app em 7 idiomas",
        newItems = listOf(
            "Escolha de idioma na configuração inicial e em Configurações → Aparência",
            "Automático pelo sistema a cada abertura (inglês quando não houver tradução)",
            "Português, inglês, espanhol, francês, alemão, italiano e japonês — interface, datas e números localizados",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.16",
        highlight = "Correção da retrospectiva em PNG",
        fixItems = listOf(
            "Cartão da retrospectiva legível: acento clareado, medalha na cor da faixa, barras semanais visíveis e rodapé sem sobreposição",
        ),
    ),

    VersionChangelogEntry(
        version = "0.1.14",
        highlight = "Coleção e identidade: cosméticos, conquistas e retrospectiva mensal",
        newItems = listOf(
            "Molduras de perfil por faixa e título exibido no Perfil, desbloqueados pelo ranking",
            "Medalha favorita fixada no topo da vitrine de medalhas",
            "Cores especiais do app e gradientes de banner desbloqueáveis",
            "Linha do tempo pessoal: primeiro treino, recordes e trocas de faixa",
            "Retrospectiva mensal com treinos, volume, água, tarefas e medalhas — compartilhável",
            "Log de versões no Sobre: todas as novidades e correções, da 0.1.0 em diante",
        ),
        fixItems = listOf(
            "Tema escuro mais equilibrado para cada cor do app",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.13",
        highlight = "Recompensa imediata ao treinar",
        newItems = listOf(
            "Resumo comemorativo ao concluir: XP ganho, tempo, volume, recordes pessoais e próximo nível",
            "Anúncio de novo nível na hora da comemoração",
            "Missão semanal na tela inicial, com meta ajustável de 2 a 5 treinos em Configurações",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.12",
        highlight = "Abas no lugar certo e verificação configurável",
        newItems = listOf(
            "Abas Água e Tarefas movidas para a tela inicial (aba Treinos)",
            "Medalhas do Perfil com visual novo: destaque atual e coleção completa",
            "Verificação de atualizações até 8 vezes por dia (padrão 4), ajustável em Configurações",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.11",
        highlight = "Onboarding uma vez, tarefas e água",
        newItems = listOf(
            "Água e tarefas diárias com XP pequeno no ranking",
            "Vitrine de medalhas no Perfil",
        ),
        fixItems = listOf(
            "A configuração inicial agora aparece uma única vez: atualizar o app não a reabre",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.10",
        highlight = "Treino por dia, edição na sessão e ranking refeito",
        newItems = listOf(
            "Treino do dia por dia da semana e escolha de ficha na tela inicial",
            "Adicionar e remover exercícios durante o treino; atualizar a ficha ao finalizar",
            "Passe de recompensas ao tocar no cartão do ranking",
        ),
        fixItems = listOf(
            "Curva do ranking mais longa: progresso de meses, não de sessões",
            "Cores do tema claro/escuro equilibradas para cada cor do app",
            "Botão de configurações visível no modo escuro",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.9",
        highlight = "Compatibilidade com os aparelhos mais recentes",
        newItems = listOf(
            "Android API 37, APK universal (32 e 64 bits) e bibliotecas alinhadas a 16 KB",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.8",
        highlight = "Verificação de atualizações nas releases",
        newItems = listOf(
            "Mini-aviso dentro do app com as novidades da release",
            "Atualizar baixa o APK da release com conferência de pacote, versão e assinatura",
            "Dispensar por versão e desativar a verificação em Configurações",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.7",
        highlight = "Primeira configuração e perfil",
        newItems = listOf(
            "Onboarding animado: nome, idade, sexo, foto, banner, tema e cor",
            "Nome, idade e sexo salvos e editáveis no Perfil e nas Configurações",
            "Figura corporal homem/mulher nas métricas, conforme a escolha",
            "Cronômetro do tempo percorrendo durante o treino",
            "Exportar métricas em CSV",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.6",
        highlight = "Backup automático no Drive",
        newItems = listOf(
            "Escolha uma pasta e o app salva backups sozinho (todo dia, 3 dias ou semanal)",
            "Arquivos datados mantendo os 7 mais recentes",
            "Senha do backup automático guardada cifrada no cofre do aparelho",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.5",
        highlight = "Exercícios mais fáceis de reconhecer",
        newItems = listOf(
            "Exercícios padrão ganham ícone animado colorido por grupo muscular",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.4",
        highlight = "Visual FORJA e temas",
        newItems = listOf(
            "Tela Treinos redesenhada: foto, data, saudação e selo de sequência",
            "Card “Treino do dia” com prévia dos exercícios",
            "Áreas rápidas: Cronômetro, Carga 1RM, Histórico e Exercícios",
            "Card “Última métrica” e fichas ativas com progresso",
            "Navegação inferior com ícones",
            "Cor do app recolore o tema todo (padrão: cinza grafite)",
            "Modo escuro: claro, escuro ou seguir o dispositivo",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.1 – 0.1.3",
        highlight = "Base do app",
        newItems = listOf(
            "Fichas, treinos, histórico e métricas corporais",
            "Catálogo inicial de exercícios",
            "Backup criptografado (.gfk) com restauração confirmada",
            "Evolução visual das telas principais",
        ),
    ),
    VersionChangelogEntry(
        version = "0.1.0",
        highlight = "O começo",
        newItems = listOf(
            "Primeira versão do GymFiik: fichas, exercícios e registro de treinos",
            "Dados salvos localmente no aparelho, sem conta",
        ),
    ),
)

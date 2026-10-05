# GymFiik — Usabilidade no treino e navegação (Implementation Plan)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Tirar o atrito de digitar, descansar e navegar — pré-preencher séries, cronômetro de descanso com aviso, haptic + desfazer, corrigir o toque perigoso na ficha, mostrar "há N dias" nas fichas, catálogo por uso recente, filtro por exercício no histórico e gráfico de evolução de carga.

**Architecture:** Kotlin + Compose + Room + MVVM. Novas queries pontuais nos DAOs (última série por exercício, descanso alvo da ficha, sessões por exercício, data da última ficha usada, uso recente do exercício), um estado de descanso no `WorkoutSessionViewModel` (tick de 1s) e componentes novos reaproveitando `VolumeBarChart`/`GymFiikPanel`.

**Tech Stack:** Compose Material3, Room, JUnit.

## Global Constraints

- A UI de treino é **uma lista que rola para baixo** (1 card por exercício) — sem botão "próximo exercício".
- Nada pode “atrapalhar o treino”: timer e snackbar são discretos, nada de modal durante a sessão.
- Visual quadrado/escuro existente; sem cards bolha novos.
- Um commit por tarefa; `./gradlew testDebugUnitTest assembleDebug` verde antes de cada commit.

---

### Task A1: Pré-preencher a primeira série com o desempenho anterior

**Files:**
- Modify: `data/local/dao/WorkoutSessionDao.kt` (query `getLastSetForExercise`)
- Modify: `repository/WorkoutRepository.kt` (mapear para domínio)
- Modify: `domain/model/WorkoutSet.kt` (`ExerciseLastSet`)
- Modify: `ui/screens/session/WorkoutSessionViewModel.kt` (semear drafts no load)
- Test: `ui/screens/session/SetDraftSeedTest.kt`

**Interfaces:**
- `data class ExerciseLastSet(val weightKg: Double, val reps: Int, val rpe: Double?)`
- `suspend fun WorkoutRepository.getLastSetForExercise(exerciseId: Long): ExerciseLastSet?`
- `internal fun seedDraftFrom(previous: ExerciseLastSet?): SetDraft` (semeia peso/reps/RPE formatados pt-BR; `null` → draft vazio)

- [x] Escrever teste de `seedDraftFrom` (null → vazio; 82.5/10/7.0 → "82,5"/"10"/"7")
- [x] Query + repositório + modelo
- [x] VM: no load da sessão, buscar últimas séries dos exercícios e semear drafts ausentes
- [x] Testes + build + commit `feat: prefill first set from previous performance`

### Task A3: Haptic + desfazer a última série

**Files:**
- Modify: `data/local/dao/WorkoutSessionDao.kt` (`deleteSetById`)
- Modify: `repository/WorkoutRepository.kt` (`deleteSet`)
- Modify: `ui/screens/session/WorkoutSessionViewModel.kt` (`undoCandidate`, `undoLastSet`)
- Modify: `ui/screens/session/WorkoutSessionScreen.kt` (snackbar "Série registrada · Desfazer" + haptic)

- [x] DAO/repo delete de série individual
- [x] VM: guarda último set registrado (id + draft para restaurar); `undoLastSet()` apaga e repõe o draft
- [x] Tela: snackbar com ação Desfazer (some sozinho) + `performHapticFeedback` no sucesso
- [x] Build + testes + commit `feat: haptic feedback and undo last set`

### Task A2: Cronômetro de descanso (pilar fixo acima da barra)

**Files:**
- Modify: `data/local/dao/WorkoutTemplateDao.kt` (alvo de descanso por exercício da ficha da sessão)
- Modify: `ui/screens/session/WorkoutSessionViewModel.kt` (`restRemaining`, `restTotal`, `skipRest`, tick de 1s)
- Modify: `ui/screens/session/WorkoutSessionScreen.kt` (pilar fixo: "Descanso 0:58 · Pular" + barra de progresso; vibração ao zerar)

- [x] Resolver alvo de descanso da linha da ficha ao registrar série (sem alvo → não inicia)
- [x] Timer no VM (para quando a sessão finaliza)
- [x] Pilar na tela + vibração + snackbar "Descanso concluído"
- [x] Build + testes + commit `feat: rest timer between sets`

### Task B1: Tocar na ficha abre a ficha (não inicia treino)

**Files:** `ui/screens/home/HomeScreen.kt`, `ui/screens/tabs/TreinosTabScreen.kt` (ou o wrapper da Home), `ui/navigation/AppNavHost.kt`

- [x] Row da ficha na Home: clique abre o editor da ficha; “Iniciar” continua o único caminho de treino
- [x] Build + verificação manual (nada de sessão acidental) + commit `fix: ficha row opens the ficha instead of starting a workout`

### Task B2: “Ficha A · há 3 dias” na lista de fichas

**Files:** `data/local/dao/WorkoutSessionDao.kt` (`lastSessionAtByTemplate`), `repository`, `ui/screens/templates/WorkoutTemplatesScreen.kt`

- [x] Query: última sessão por templateId (MAX(startedAt))
- [x] Linha mostra “Último treino {data relativa}” quando houver
- [x] Teste do formatador de “há N dias” + build + commit

### Task B3: Catálogo de exercícios por uso recente

**Files:** `data/local/dao/ExerciseDao.kt` (uso recente por exerciseId), `repository/ExerciseRepository.kt`, `ui/screens/exercises/ExercisesScreen.kt`

- [x] Query: MAX(ws.startedAt) por exerciseId via sessões
- [x] Ordenar: usados recentemente primeiro, resto por nome
- [x] Build + testes + commit

### Task C1: Histórico por exercício (filtro + resumo)

**Files:** `data/local/dao/WorkoutSessionDao.kt` (sessões por exerciseId + melhor carga), `ui/screens/history/WorkoutHistoryScreen.kt` (+ VM)

- [x] Chips horizontais de exercícios usados; ao escolher: sessões + resumo “melhor carga X kg · N treinos”
- [x] Build + testes + commit

### Task C2: Gráfico de evolução por exercício

**Files:** novo `ui/components/TrendLineChart.kt` (Canvas), `ui/screens/history` (aba/seleção junto do C1)

- [x] Linha carga máxima × data reaproveitando o estilo do `VolumeBarChart`
- [x] Empty state quando <2 pontos
- [x] Build + testes + commit

---

## Status (2026-10-05)

Todos os itens implementados, testes verdes e commitados (A1, A3, A2, B1, B2, B3, C1, C2).
Item 3 (avançar exercício) descartado a pedido do usuário — a UI de treino rola para baixo.
Pendente: validação em dispositivo (nenhum aparelho conectado no momento) — passar por
Treinos→Iniciar (pré-preenchimento), registrar série (haptic/snackbar/desfazer/barra de
descanso), lista de fichas (último treino), catálogo (ordem), histórico (chips + gráfico).

## Self-review

- A1/A2/A3 = atrito no treino (prioridade); B1 corrige risco real (sessão acidental); B2/B3 = dia a dia; C1/C2 = leitura de evolução.
- A2 depende de resolver o alvo de descanso (ficha → linha → exercício) — ordem interna respeitada.
- Sem item 3 (avançar exercício): a UI rola.
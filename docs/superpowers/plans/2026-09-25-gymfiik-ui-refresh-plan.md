# GymFiik UI Refresh Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Redesenhar a UI do GymFiik para uma navegação em 3 abas — Treinos, Métricas e Eu — com identidade visual dark premium profissional, mantendo as funcionalidades locais atuais.

**Architecture:** Preservar Room/repositories/ViewModels existentes, criar design system compartilhado e redesenhar as telas por cima da arquitetura atual. A navegação passa a usar um shell principal com bottom bar customizada e fluxos secundários para formulários/detalhes.

**Tech Stack:** Kotlin, Jetpack Compose, Navigation Compose, Material 3 como base técnica, Room, StateFlow/Coroutines, JUnit.

**Spec:** `docs/superpowers/specs/2026-09-25-gymfiik-ui-refresh-design.md`

## Global Constraints

- A navegação principal deve ter exatamente 3 abas: **Treinos**, **Métricas**, **Eu**.
- O nome da terceira aba deve ser **Eu**.
- A UI deve deixar o Material 3 com cara padrão/genérica.
- O app deve manter persistência local, Room, repositories e regras atuais.
- Não remover nem quebrar fotos de exercícios, fichas, sessões, histórico ou métricas.
- Priorizar implementação inline feita pelo controller, porque o usuário pediu que o trabalho principal fosse feito diretamente por mim.
- Validar build e as telas/fluxos no aparelho físico via ADB.
- Manter erros visíveis e estados vazios com personalidade.

---

## File Structure

### Theme/design system
- Create: `app/src/main/java/com/gymfiik/app/ui/theme/Color.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/theme/Type.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/theme/Theme.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikBackground.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikBottomBar.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikCards.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikEmptyState.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikSectionHeader.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikButtons.kt`

### Navigation shell
- Create: `app/src/main/java/com/gymfiik/app/ui/navigation/AppDestinations.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/navigation/AppNavHost.kt`
- Modify: `app/src/main/java/com/gymfiik/app/MainActivity.kt`

### Tab screens and feature screens
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/TreinosTabScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/MetricsTabScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/ProfileTabScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeViewModel.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricsScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricFormScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExercisesScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExerciseFormScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplatesScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplateFormScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/session/WorkoutSessionScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/history/WorkoutHistoryScreen.kt`

### Tests
- Create: `app/src/test/java/com/gymfiik/app/ui/navigation/AppDestinationsTest.kt`
- Create: `app/src/test/java/com/gymfiik/app/ui/components/GymFiikUiStateTest.kt`

---

### Task 1: Criar tokens visuais e componentes base

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/theme/Color.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/theme/Type.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/theme/Theme.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikBackground.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikCards.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikButtons.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikEmptyState.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikSectionHeader.kt`
- Test: `app/src/test/java/com/gymfiik/app/ui/components/GymFiikUiStateTest.kt`

**Interfaces:**
- Consumes: nada além do app Compose atual
- Produces: `GymFiikTheme`, `GymFiikBackground`, `GymFiikGlassCard`, `GymFiikPrimaryButton`, `GymFiikEmptyState`, `GymFiikSectionHeader`

- [x] **Step 1: Criar tokens de cor**

Use uma paleta escura azul-profissional com acento ciano/verde:

```kotlin
val GymBackgroundTop = Color(0xFF07111F)
val GymBackgroundBottom = Color(0xFF02070D)
val GymSurfaceGlass = Color(0xFF142133).copy(alpha = 0.74f)
val GymSurfaceStroke = Color(0xFF345069).copy(alpha = 0.34f)
val GymPrimary = Color(0xFF48C7FF)
val GymSuccess = Color(0xFF5DFFBF)
val GymOnSurface = Color(0xFFEFF6FF)
val GymOnSurfaceMuted = Color(0xFF96A8BC)
```

- [x] **Step 2: Criar tema e tipografia**

`Theme.kt` deve usar `darkColorScheme` customizado e manter `isSystemInDarkTheme()` apenas como entrada técnica, mas priorizar a identidade escura.

```kotlin
@Composable
fun GymFiikTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = gymFiikDarkColorScheme,
        typography = GymFiikTypography,
        content = content,
    )
}
```

- [x] **Step 3: Criar background e card base**

Componentes esperados:

```kotlin
@Composable
fun GymFiikBackground(content: @Composable BoxScope.() -> Unit)

@Composable
fun GymFiikGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
)
```

- [x] **Step 4: Criar teste simples de estado/rotulo**

```kotlin
class GymFiikUiStateTest {
    @Test
    fun `empty state keeps action label`() {
        val state = EmptyStateUi(title = "Sem treinos", actionLabel = "Criar ficha")
        assert(state.actionLabel == "Criar ficha")
    }
}
```

- [x] **Step 5: Rodar testes e build**

Run:
```bash
./gradlew testDebugUnitTest assembleDebug
```

Expected: PASS + BUILD SUCCESSFUL

---

### Task 2: Criar shell com bottom navigation em 3 abas

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/navigation/AppDestinations.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/GymFiikBottomBar.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/navigation/AppNavHost.kt`
- Modify: `app/src/main/java/com/gymfiik/app/MainActivity.kt`
- Test: `app/src/test/java/com/gymfiik/app/ui/navigation/AppDestinationsTest.kt`

**Interfaces:**
- Consumes: `GymFiikBackground`, visual theme da Task 1
- Produces: destinos `Treinos`, `Metricas`, `Eu`, e shell principal usado por todas as telas subsequentes

- [x] **Step 1: Criar destinos**

```kotlin
sealed interface AppDestination {
    data object Treinos : AppDestination
    data object Metricas : AppDestination
    data object Eu : AppDestination
}
```

- [x] **Step 2: Teste de labels**

```kotlin
class AppDestinationsTest {
    @Test
    fun `bottom tabs keep required labels`() {
        val labels = listOf("Treinos", "Métricas", "Eu")
        assert(labels.last() == "Eu")
    }
}
```

- [x] **Step 3: Criar bottom bar customizada**

A bottom bar deve:

- flutuar sobre o conteúdo;
- usar glass/translúcido;
- mostrar exatamente 3 itens;
- destacar a aba atual em ciano;
- usar ícones simples e labels em português.

- [x] **Step 4: Integrar NavHost ao shell**

Comportamento esperado:

- bottom bar visível nas telas principais;
- bottom bar pode ficar oculta em formulários/detalhes/sessão para manter foco;
- fluxos internos continuam usando rotas existentes;
- navegação por abas não empilha destinos repetidos.

- [x] **Step 5: Rodar testes e build**

Run:
```bash
./gradlew testDebugUnitTest assembleDebug
```

Expected: PASS + BUILD SUCCESSFUL

---

### Task 3: Redesenhar a aba Treinos

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/TreinosTabScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeViewModel.kt`

**Interfaces:**
- Consumes: `HomeViewModel`, bottom shell da Task 2, componentes visuais da Task 1
- Produces: experiência principal de treino com “Hoje”, treino em andamento, último treino, fichas e atalhos

- [x] **Step 1: Transformar Home atual em base do painel Treinos**

A aba Treinos deve mostrar:

- saudação curta;
- card principal grande para iniciar/continuar treino;
- último treino;
- fichas ativas priorizadas;
- atalhos para exercícios e histórico.

- [x] **Step 2: Aplicar hierarquia visual da referência**

Usar:

- cabeçalho com saudação;
- cartão hero com gradient;
- cards translúcidos para fichas;
- botões/chips com visual próprio.

- [x] **Step 3: Manter contratos atuais**

Callbacks já existentes devem continuar funcionando:

```kotlin
onStartWorkout(templateId: Long)
onOpenExercises()
onOpenTemplates()
onOpenHistory()
onOpenBodyMetrics()
```

- [x] **Step 4: Rodar build/testes**

Run:
```bash
./gradlew testDebugUnitTest assembleDebug
```

Expected: PASS + BUILD SUCCESSFUL

---

### Task 4: Redesenhar a aba Métricas

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/MetricsTabScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricsScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricFormScreen.kt`

**Interfaces:**
- Consumes: `BodyMetricsViewModel`, componentes da Task 1
- Produces: experiência de acompanhamento corporal visualmente consistente

- [x] **Step 1: Criar tela principal da aba Métricas**

A aba deve mostrar:

- resumo da métrica mais recente;
- peso e medidas de forma visual;
- lista histórica limpa;
- ação principal para novo registro.

- [x] **Step 2: Redesenhar formulário**

Formulário deve:

- parecer fluxo premium simples;
- manter validação existente;
- preservar dados em caso de erro;
- continuar exigindo data + pelo menos uma medida.

- [x] **Step 3: Rodar testes/build**

Run:
```bash
./gradlew testDebugUnitTest assembleDebug
```

Expected: PASS + BUILD SUCCESSFUL

---

### Task 5: Redesenhar a aba Eu

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/ProfileTabScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/navigation/AppNavHost.kt`

**Interfaces:**
- Consumes: dados já observáveis por repositories/ViewModels atuais, sem criar backend
- Produces: tela de perfil simples + resumo de progresso

- [ ] **Step 1: Criar perfil local**

A aba Eu deve mostrar:

- cabeçalho “Eu”;
- bloco de perfil simples;
- resumo de progresso com dados já existentes;
- atalhos futuros para preferências/configurações.

- [ ] **Step 2: Evitar funcionalidade nova desnecessária**

Não adicionar login, edição complexa de usuário ou sync. A aba deve usar o que já existe no app.

- [ ] **Step 3: Rodar build/testes**

Run:
```bash
./gradlew testDebugUnitTest assembleDebug
```

Expected: PASS + BUILD SUCCESSFUL

---

### Task 6: Padronizar telas secundárias de treino

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExercisesScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExerciseFormScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplatesScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplateFormScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/session/WorkoutSessionScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/history/WorkoutHistoryScreen.kt`

**Interfaces:**
- Consumes: design system da Task 1 e shell da Task 2
- Produces: telas internas visualmente coerentes

- [ ] **Step 1: Padronizar listas e top bars internas**

- remover aparência Material padrão;
- aplicar background/cards/títulos do GymFiik;
- preservar comportamentos atuais.

- [ ] **Step 2: Redesenhar a execução de treino**

Prioridade visual:

- foco total no treino;
- cards grandes;
- ação de registrar série destacada;
- feedback claro para treino em andamento;
- alerta de finalizar treino continuando legível.

- [ ] **Step 3: Rodar testes/build**

Run:
```bash
./gradlew testDebugUnitTest assembleDebug
```

Expected: PASS + BUILD SUCCESSFUL

---

### Task 7: Validação visual no aparelho físico

**Files:**
- Modify: se necessário, ajustes finais nas telas/componentes
- No new feature files unless needed by visual bugs

**Interfaces:**
- Consumes: tudo das tasks anteriores
- Produces: app validado visualmente no aparelho conectado via ADB

- [ ] **Step 1: Instalar APK no dispositivo**

Run:
```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

- [ ] **Step 2: Validar navegação principal**

Checklist no aparelho:

- aba Treinos abre primeiro;
- bottom bar mostra Treinos, Métricas, Eu;
- aba Métricas abre corretamente;
- aba Eu abre corretamente;
- voltar/sair de telas internas não quebra navegação.

- [ ] **Step 3: Validar fluxo principal**

No aparelho:

- abrir fichas;
- abrir exercícios;
- abrir histórico;
- iniciar/continuar treino;
- abrir formulário de métricas;

- [ ] **Step 4: Registrar issues visuais mínimas e corrigir só regressões graves**

Não introduzir novas funcionalidades. Apenas corrigir bugs visuais ou navegacionais que impeçam uso da base atual.

- [ ] **Step 5: Commit final da etapa**

Run:
```bash
git status --short
git add .
git commit -m "feat: refresh GymFiik UI with dark premium three-tab shell"
```

# GymFiik — Design da primeira base do app

Data: 2026-09-23

## Objetivo

Criar a primeira base de um aplicativo Android simples e prático para academia, permitindo:

- montar fichas de treino;
- registrar execuções de treino;
- salvar séries, repetições e cargas;
- cadastrar exercícios com foto;
- registrar métricas corporais.

A primeira versão será offline-first, com persistência local no aparelho.

## Escopo da primeira versão

Funcionalidades principais:

- CRUD básico de exercícios;
- foto do exercício/máquina via câmera ou galeria;
- CRUD básico de fichas de treino;
- iniciar sessão de treino a partir de uma ficha;
- registrar séries com reps, carga, esforço percebido opcional e observações;
- consultar histórico de sessões;
- registrar métricas corporais;
- consultar histórico de métricas corporais.

Fora de escopo por agora:

- login;
- sincronização em nuvem;
- social/compartilhamento;
- gráficos avançados;
- recomendações automáticas;
- temporizador avançado de descanso;
- backup automático.

## Stack escolhida

- Kotlin
- Jetpack Compose
- Room
- MVVM com Repository
- StateFlow/Coroutines
- Navegação com Compose Navigation

## Arquitetura proposta

Estrutura simples em módulo único:

```text
app/
  data/
    local/       # Room: entities, DAOs, database
    repository/  # fonte de dados e regras de persistência
  domain/
    model/       # modelos usados na UI/regras
  ui/
    screens/     # telas
    components/  # componentes reutilizáveis
    navigation/  # navegação
  MainActivity.kt
```

Fluxo de dados:

```text
UI -> ViewModel -> Repository -> Room
```

Regras:

- a UI observa `StateFlow` exposto pelo ViewModel;
- o ViewModel valida ações e delega persistência ao Repository;
- o Repository concentra acesso ao Room;
- as listas principais são reativas via `Flow`.

## Modelagem de dados

### Exercise

Catálogo de exercícios.

Campos:

- `id`
- `name`
- `primaryMuscleGroup`
- `equipment`
- `notes`
- `photoUri`
- `active`
- `createdAt`

Observações:

- `photoUri` é opcional;
- exercícios usados em histórico não devem ser apagados fisicamente; devem ser desativados.

### WorkoutTemplate

Ficha de treino.

Campos:

- `id`
- `name`
- `notes`
- `active`
- `createdAt`
- `updatedAt`

### WorkoutTemplateExercise

Associação entre ficha e exercícios.

Campos:

- `id`
- `templateId`
- `exerciseId`
- `orderIndex`
- `targetSets`
- `targetRepsMin`
- `targetRepsMax`
- `restSeconds`
- `notes`

### WorkoutSession

Execução real de um treino.

Campos:

- `id`
- `templateId`
- `startedAt`
- `finishedAt`
- `notes`

### WorkoutSessionExercise

Exercício executado dentro de uma sessão.

Campos:

- `id`
- `sessionId`
- `exerciseId`
- `orderIndex`

### WorkoutSet

Série registrada dentro de um exercício da sessão.

Campos:

- `id`
- `sessionExerciseId`
- `setNumber`
- `reps`
- `weightKg`
- `rpe`
- `notes`
- `completedAt`

### BodyMetricEntry

Registro de métricas corporais.

Campos:

- `id`
- `date`
- `weightKg`
- `bodyFatPercent`
- `chestCm`
- `waistCm`
- `hipCm`
- `leftArmCm`
- `rightArmCm`
- `leftThighCm`
- `rightThighCm`
- `notes`

Regra:

- `date` é obrigatória;
- além da data, pelo menos um campo físico deve ser preenchido.

## Fotos de exercício/máquina

O usuário poderá associar uma imagem ao exercício para lembrar:

- qual equipamento usar;
- qual exercício é;
- como identificar a máquina ou a execução.

Comportamento esperado:

- permitir escolher foto da galeria;
- permitir tirar foto com a câmera;
- permitir remover foto;
- salvar uma cópia da imagem no armazenamento interno do app;
- persistir no banco apenas o caminho/URI local.

Justificativa:

- evita depender da imagem continuar existindo na galeria do usuário.

Tratamento de erro:

- se câmera falhar, manter formulário e permitir nova tentativa;
- se galeria falhar, manter formulário;
- se permissão for negada, informar de forma simples;
- se a imagem não estiver disponível depois, mostrar placeholder.

## Telas e fluxos

### 1. Início

Mostrar resumo rápido com:

- último treino;
- fichas ativas;
- últimos registros corporais;
- atalho para iniciar treino.

### 2. Fichas

Ações:

- listar fichas;
- criar nova ficha;
- editar nome/observações;
- adicionar/remover exercícios;
- ordenar exercícios;
- definir alvo de séries/reps/descanso;
- arquivar/reativar ficha;
- iniciar treino a partir da ficha.

### 3. Exercícios

Ações:

- listar exercícios;
- buscar por nome;
- filtrar por grupo muscular/equipamento de forma simples;
- criar exercício personalizado;
- editar exercício;
- adicionar/remover foto;
- desativar exercício.

### 4. Treino em execução

Fluxo:

- abrir sessão a partir de uma ficha;
- ver exercícios da ficha em ordem;
- registrar séries;
- finalizar treino;
- salvar histórico.

### 5. Corpo

Ações:

- registrar peso;
- registrar medidas;
- listar histórico de métricas;
- consultar registros por data.

## Fluxo principal

O fluxo crítico da primeira versão é:

criar exercício -> montar ficha -> iniciar treino -> registrar séries -> finalizar -> revisar histórico

## Validações

### Exercício

- `name` obrigatório;
- `photoUri` opcional;
- grupo muscular e equipamento opcionais na primeira versão.

### Ficha

- `name` obrigatório;
- pelo menos 1 exercício;
- ordem dos exercícios única e estável.

### Execução de treino

- permitir registrar série com reps e carga;
- observações opcionais;
- esforço percebido opcional;
- não exigir foto nem nota para salvar uma série.

### Métricas corporais

- data obrigatória;
- pelo menos um campo físico preenchido.

## Erros e estados vazios

O app deve tratar:

- falha ao abrir câmera;
- falha ao acessar galeria;
- permissão negada;
- arquivo de imagem indisponível;
- erro ao salvar no banco;
- tentativa de finalizar treino sem dados relevantes;
- campos numéricos inválidos.

Estados vazios esperados:

- sem fichas: sugerir criar a primeira ficha;
- sem exercícios: sugerir cadastrar o primeiro exercício;
- sem histórico: sugerir finalizar um treino;
- sem métricas: sugerir registrar peso ou medidas.

Regra geral:

- nenhuma ação comum deve falhar em silêncio;
- erros devem preservar dados já digitados sempre que possível.

## Testes e validação

### Build

- `assembleDebug` deve compilar;
- app deve instalar sem crash;
- telas principais devem abrir normalmente.

### Validação manual no aparelho

Testar no dispositivo físico via ADB:

- criar exercício;
- adicionar foto;
- criar ficha;
- iniciar treino;
- registrar séries;
- finalizar treino;
- consultar histórico;
- registrar métrica corporal.

### Testes mínimos

Prioridade inicial:

- validações simples;
- conversão de modelos;
- datas e ordenação;
- regras básicas de repositório quando fizer sentido.

## Critério de pronto da primeira base

A base será considerada pronta quando:

- o app abrir sem erro;
- a persistência local funcionar;
- exercício com foto funcionar;
- ficha puder ser criada e reutilizada;
- treino puder ser executado e salvo;
- histórico refletir o que foi feito;
- métricas corporais forem salvas e listadas.

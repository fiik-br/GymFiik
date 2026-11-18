# GymFiik — otimização e hardening offline

**Data:** 2026-11-18  
**Status:** desenho ampliado aprovado em conversa; aguardando revisão do documento  
**Escopo aprovado:** app + segurança, sem atualização ampla da stack

## 1. Objetivo

Eliminar caminhos concretos de perda/corrupção de dados e exposição indevida no
fluxo offline e, depois, reduzir trabalho de banco, memória e wakeups em
background. As mudanças preservam o formato `GFK1`, o schema Room v3 e os
fluxos funcionais das telas.

A implementação será dividida em dois planos independentes:

1. segurança, backup, recuperação e fotos;
2. desempenho de banco, Compose e memória.

Não serão tratadas como otimização: atualizações indiscriminadas de
dependências, anotações de estabilidade, microcaches de formatação ou reescritas
sem baseline.

## 2. Evidências de partida

### Segurança e integridade

- O parser JSON do Android é recursivo e suas mensagens podem conter o documento
  decifrado inteiro. Arrays ausentes viram listas vazias e a versão do payload
  não é verificada.
- A restauração ignora validadores de domínio, grava fotos antes da transação,
  não limpa arquivos em falha/sucesso e pode preservar paths controlados pelo
  documento importado.
- A exportação lê tabelas fora de uma transação, omite foto ausente e pode salvar
  um documento acima do teto que a própria importação recusa.
- A recuperação sempre apaga o envelope da passphrase, inclusive quando a falha
  não é de chave; além disso, construir o Room não força a abertura física do
  SQLCipher.
- Retry de migração e arquivamento parcial possuem casos de sidecars residuais
  ou separados do arquivo principal.
- `Double` aceita `NaN`/infinito, e `JSONObject` não serializa esses valores;
  uma linha inválida pode bloquear todos os backups futuros.
- A ingestão de imagem copia até EOF sem teto. Seleções concorrentes podem
  terminar fora de ordem e o formulário permite salvar durante a cópia.
- O cache compartilhado usa apenas a data no nome, reutilizando o mesmo URI; a
  escrita SAF não exige truncamento explícito.
- O diálogo destrutivo de restauração não tem a proteção de toques obscurecidos
  aplicada à tela de bloqueio.
- Um novo `ACTION_SEND` pode não ser entregue com a Activity já viva, e o consumo
  global do URI é leitura + limpeza não atômicas.

### Desempenho

- A Home observa todos os treinos e métricas para mostrar apenas um resumo.
- Abrir uma sessão ou seu detalhe executa uma consulta de séries por exercício.
- O histórico sem filtro mantém duas assinaturas de `observeSessions()`.
- Métricas e fichas colocam todas as linhas dentro de poucos itens de
  `LazyColumn`, anulando a virtualização.
- O relógio da lava lamp continua executando após `onStop`.
- O decoder permite quase duas vezes o limite documentado e a lista usa 512 px
  para thumbnails de 48 dp.
- `BackupCrypto.decrypt` copia todo o ciphertext antes de descriptografar.

### Baseline verificado

- Antes desta mudança: testes JVM, builds debug/release e 17 testes
  instrumentados em `releaseTest` verdes.
- `lintRelease`: 0 erros e 17 avisos, todos fora de segurança.
- O release não é depurável e declara somente as permissões biométricas e a
  permissão interna do AndroidX; não declara `INTERNET`.
- Consulta OSV a 141 artefatos do classpath de release: nenhum advisory.
- `org.json:json:20240303`, usado somente nos testes JVM, possui o advisory
  `GHSA-ghc9-756g-vrcv`; 20260719 e 20260814 estão corrigidas. O runtime Android
  usa sua própria implementação `org.json`, não esse JAR.
- O manifest merged contém `ProfileInstallReceiver` exportado pelo AndroidX,
  protegido por `android.permission.DUMP`; não é acessível a um app comum.

## 3. Restrições e compatibilidade

- Manter `minSdk 26`, `targetSdk 36`, Room v3 e as migrações atuais.
- Manter `GFK1`, PBKDF2-HMAC-SHA256 com 310.000 iterações, AES-256-GCM,
  salts/IVs e leitura dos backups válidos existentes.
- Não reduzir iterações, verificações de integridade ou durabilidade.
- Não recompactar fotos originais; downsampling vale somente para exibição.
- Não adicionar Paging, Coil/Glide, DI, Macrobenchmark ou Baseline Profile.
- Não adicionar índices nem migração Room sem query plan e dados representativos.
- Não atualizar SDK, Gradle/AGP, Compose, Room ou SQLCipher nesta rodada.
- A única atualização de versão será `org.json` de teste para `20260814`.
- Manter o Room singleton e IO pesado fora da main thread.
- Não prometer ganhos numéricos sem benchmark reproduzível.
- Nenhuma permissão, componente exportado ou acesso de rede será adicionado.

# Fase 1 — segurança e integridade

## 4. Payload JSON e validação semântica

Arquivos principais:

- `data/backup/BackupPayload.kt` e novo `BackupValidator.kt`
- `data/backup/BackupManager.kt`
- testes JVM do payload/validador e instrumentados do fluxo completo

### Estrutura e limites antes do parser

1. Exigir `version`, `exportedAt`, `accentArgb` e os oito arrays do payload com
   os tipos corretos. Campos desconhecidos continuam permitidos na versão 1.
2. Aceitar somente `version == 1`; não interpretar versão 0/futura parcialmente.
3. Percorrer os bytes uma vez antes de criar `JSONObject`, respeitando aspas
   duplas e escapes. Limites:
   - `MAX_BACKUP_JSON_DEPTH = 32` objetos/arrays aninhados;
   - `MAX_BACKUP_JSON_CONTAINERS = 100_000` objetos/arrays no documento.
4. Profundidade ou quantidade excessiva lança `CorruptBackupException` antes da
   recursão/alocação da árvore. Balanceamento e gramática continuam no parser.
5. O teto existente de 32 MiB do documento permanece. `StackOverflowError` e
   `OutOfMemoryError` não serão usados como mecanismo normal de validação.

### Validação antes de `PendingRestore` e antes de qualquer escrita

1. IDs são positivos e únicos em cada tabela. FKs devem apontar para IDs
   existentes: ficha/exercício, sessão/ficha, linha/sessão/exercício e
   série/linha.
2. `orderIndex >= 0`, único por ficha ou sessão; `setNumber > 0`, único por
   linha de sessão. Não exigir contiguidade para não rejeitar históricos válidos.
3. Timestamps são não negativos; `finishedAt`, quando presente, não é anterior a
   `startedAt`.
4. Exercícios e fichas usam `validateExerciseInput` e
   `validateWorkoutTemplateInput`. Notas de sessões, linhas e séries usam
   `validateNotes`. Metas usam `validateTemplateExerciseTargets`.
5. Séries exigem `reps > 0`, carga finita e não negativa e RPE finito entre 1 e
   10 quando presente.
6. Métricas usam `validateBodyMetricEntry`, reforçado para exigir valores
   finitos e positivos, com gordura corporal no máximo 100.
7. Os paths de fotos referenciados pelos exercícios e as entradas de
   `payload.photos` devem formar exatamente o mesmo conjunto. Foto ausente,
   extra ou duplicada torna o backup incompleto e o rejeita; nenhum path externo
   é persistido ou reutilizado.
8. Cada `base64` é decodificado para validação com `java.util.Base64`, disponível
   no `minSdk 26`. Base64 inválido é rejeitado antes de criar arquivos.
9. `restorePayload` repete a validação para proteger também chamadas diretas;
   `buildBackupDocument` valida o snapshot para detectar dados legados inválidos.
10. Toda falha vira `CorruptBackupException` genérica, sem anexar a exceção
    original nem valores do payload. O UI não registra plaintext, senha, bytes
    de foto ou paths importados no Logcat.

Testes obrigatórios: versão 0/2, arrays ausentes/tipo errado, profundidade 33,
100.001 containers, braces em strings, textos longos/controles, IDs zero ou
duplicados, referências quebradas, ordens duplicadas, números negativos/não
finitos, Base64 inválido e fotos ausentes/extras/duplicadas. Todos devem ser
recusados sem alterar banco ou diretório de imagens. Campos desconhecidos na
versão 1 continuam aceitos.

## 5. Exportação completa, consistente e importável

Arquivos principais:

- `data/backup/BackupManager.kt`, `BackupLimits.kt`
- `ui/screens/backup/BackupViewModel.kt`
- testes instrumentados de backup

1. Ler todas as tabelas e os bytes das fotos dentro de uma única
   `database.withTransaction`. Serializar JSON e criptografar somente depois do
   commit da leitura, reduzindo o tempo de bloqueio de escritores.
2. Ler cada path distinto uma única vez. Manter a leitura dentro da transação
   impede que uma atualização Room relacionada se intercale; a foto antiga só
   pode ser apagada pelo formulário depois que sua atualização persistir.
3. Se qualquer foto referenciada estiver ausente, fora da pasta permitida ou
   ilegível, lançar `BackupPhotoUnavailableException`; não omitir silenciosamente.
4. Validar o payload antes de `toJsonBytes`, evitando que valores legados não
   finitos cheguem ao `JSONObject`.
5. Depois da criptografia, exigir `document.size <= MAX_BACKUP_DOCUMENT_BYTES`.
   Acima disso, lançar `BackupTooLargeException` e não preencher `readyBackup`.
   O limite é inclusivo e idêntico ao da importação.
6. A UI diferencia documento grande, foto indisponível e dado inválido, sempre
   com mensagem genérica e acionável; nunca anuncia um backup completo/salvo
   nesses casos.
7. Dados legados inválidos continuam preservados no banco. Esta fase não apaga
   nem repara registros históricos automaticamente; o bloqueio explícito substitui
   o atual sucesso parcial ou erro opaco de serialização.

Testes:

- Limites exatos de 32 MiB e 32 MiB + 1 na validação de tamanho.
- Foto ausente e leitor que lança `IOException`: nenhum documento pronto.
- Um reader de foto controlado por latch pausa a exportação enquanto outra
  corrotina tenta `startSession`/`logSet`; a escrita não pode se intercalar e o
  documento resultante deve passar toda validação referencial.
- Backup válido continua fazendo round-trip com linhas, foto e accent.

## 6. Restauração compensada e accent pós-commit

Arquivos principais:

- `BackupManager.kt`, `BackupViewModel.kt`
- `BackupFlowInstrumentedTest.kt`

1. Após validação, decodificar todas as fotos referenciadas antes de escrever.
2. Guardar paths novos e antigos. Se a transação Room não confirmar, remover
   somente os novos arquivos; linhas e fotos anteriores ficam intactos.
3. Após o commit, remover fotos antigas que não permaneçam referenciadas. Se uma
   etapa posterior falhar, nunca apagar arquivos que o novo banco referencia.
4. Uma falha de escrita/Base64 ocorre antes do replace-all. Falha de DAO será
   testada com trigger SQLite que aborta um insert válido, provando rollback real
   sem depender de um payload que a validação já rejeitaria.
5. O accent é pós-condição separada. `RestoreSummary` informa
   `accentApplied: Boolean`; falha/cancelamento após o commit não pode apagar
   fotos novas nem produzir a mensagem falsa de que nada foi restaurado.
6. `CancellationException` continua sendo propagada. Outras falhas do DataStore
   retornam sucesso dos dados com `accentApplied=false`, e a UI informa que a
   preferência de cor não foi aplicada.
7. Restores consecutivos não acumulam arquivos por tentativa. Process death entre
   FS e Room ainda pode deixar um órfão; reconciliação global fica fora de escopo.

## 7. Confinamento e ciclo de vida das fotos

Arquivos principais:

- `media/ExerciseImageStore.kt`
- `ui/screens/exercises/ExerciseViewModel.kt`
- `GymFiikApplication.kt`
- testes instrumentados de imagens/formulário

### Paths e ingestão

1. Comparar `canonicalFile` com raízes canônicas. `readStoredImage` só lê
   `filesDir/exercise_images`; `deleteIfExists` só remove dessa pasta ou de
   `cacheDir/exercise_capture`.
2. Paths fora da raiz, `..` escapando e falha de canonicalização falham fechado:
   leitura `null`, remoção ignorada.
3. `copyToInternalStorage` copia no máximo `MAX_STORED_IMAGE_BYTES = 32 MiB`.
   Um stream maior ou interminável é interrompido nesse limite; qualquer
   `Exception` remove o parcial e é propagada. Não capturar `Error`.
4. O limite usa constante padrão e um parâmetro opcional no construtor para
   testar streams pequenos, sem alterar chamadas de produção.
5. `pruneCaptureStaging` remove somente arquivos de captura com mais de 24 horas,
   no escopo IO da Application, sem abrir o banco. Não apaga uma captura recente.

### Seleção e abandono

1. `photoLoading` impede salvar enquanto a cópia não terminou; a UI explica que é
   necessário aguardar.
2. Um identificador monotônico de seleção invalida resultados antigos. Uma cópia
   que terminar depois de uma escolha mais recente tem seu arquivo removido e não
   altera o formulário.
3. O job anterior é cancelado como sinal, mas a checagem do identificador é a
   garantia para providers/cópias bloqueantes não cooperativos.
4. `onCleared` invalida o job e agenda no escopo IO da Application a remoção de
   uma foto pendente diferente de `photoAtLoad`, somente se o save não concluiu.
5. Process death ainda pode deixar um pendente permanente; não haverá varredura
   global de `exercise_images` nesta fase.

Testes: leitura/remoção de DataStore, recovery e `../`; stream acima do limite
sem parcial; staging velho/recente; duas escolhas fora de ordem; save durante
cópia; sair sem salvar; save concluído não perde a foto no `onCleared`.

## 8. Recuperação real do banco e preservação da chave

Arquivos principais:

- `GymFiikApplication.kt`, `MainActivity.kt`
- `DatabaseEncryption.kt`
- testes instrumentados de abertura, recuperação e migração

### Abertura e recuperação

1. No inicializador lazy, após `Room.databaseBuilder(...).build()`, obter o banco
   gravável e executar/fechar `SELECT 1`. Isso força SQLCipher, seed e migrações
   antes de `DatabaseGate.Ready`.
2. Se a abertura falhar, fechar a instância parcial e propagar a exceção; o lazy
   não fica inicializado e a recuperação não é bloqueada.
3. `prepareBackupRestoreAfterFailure(resetKeyMaterial: Boolean)` arquiva o banco
   e só chama `resetKeyMaterial()` quando o parâmetro for verdadeiro.
4. `MainActivity` passa `resetKeyMaterial = failure.isKeyFailure()`. Em falha de
   IO/Room/schema com chave saudável, o banco novo usa a mesma passphrase e o
   arquivado continua decifrável. Cancelar o seletor `.gfk` não destrói a chave.
5. `AppContainer` aceita um nome de banco opcional para isolar testes; produção
   mantém `gymfiik.db`.

Teste integrado: criar banco com uma passphrase, trocar o envelope e abrir outro
container. A falha deve ocorrer já no acesso ao container; a recuperação sem
reset preserva o envelope atual, e o banco arquivado ainda abre com a passphrase
original. O caminho com `DatabaseKeyException` continua rotacionando.

### Sidecars e arquivamento parcial

1. Antes de cada nova exportação de migração, remover o `.encrypting` principal e
   todos os seus sidecars, preservando o plaintext original.
2. `recoverInterruptedMigration` informa se promoveu um temporário. Somente nesse
   ramo remove sidecars antigos do nome principal após a promoção; nunca apagar o
   WAL cifrado de um launch normal.
3. `uniqueArchiveName` verifica a existência do arquivo principal exato, não de
   qualquer nome com o mesmo prefixo. Assim, uma retomada reutiliza o mesmo nome
   base e reúne main/WAL/SHM/journal; um arquivamento completo anterior recebe um
   sufixo novo.
4. Um relógio injetável no arquivamento permite reproduzir falha entre `-wal` e
   `-shm` e retomar com o mesmo nome, sem mudar o relógio de produção.

Testes cobrem retry com sidecars temporários, crash após delete do plaintext com
WAL residual, launch normal com WAL cifrado preservado e falha/retomada entre
renames do arquivamento.

## 9. Números finitos na entrada e persistência

Arquivos principais:

- `WorkoutSessionViewModel.kt`, `WorkoutRepository.kt`
- `BodyMetricsViewModel.kt`, `BodyMetricsRepository.kt`
- testes JVM existentes

1. `parseSetDraft` rejeita carga/RPE não finitos.
2. `WorkoutRepository.logSet` exige `weightKg.isFinite() && weightKg >= 0` e RPE
   finito no intervalo, independentemente da UI.
3. `parseBodyMetricDraft` e `validateBodyMetricEntry` rejeitam todo `NaN`,
   `Infinity` e `-Infinity`; valores físicos são positivos e gordura vai até 100.
4. Todos os campos físicos são testados individualmente na UI e no repositório,
   além de notação exponencial excedente. Valores válidos e limites continuam.

## 10. Compartilhamento, SAF, toques e novos intents

### Cache e SAF

- `BackupShareStore.prepare` preserva o nome base sanitizado, mas acrescenta
  UUID antes de `.gfk`. Duas exportações no mesmo dia nunca compartilham path ou
  `content://`; o nome sugerido no SAF continua legível e baseado na data.
- `BackupViewModel.writeTo` usa `openOutputStream(uri, "wt")`; provedor que não
  aceita truncamento falha explicitamente, sem declarar sucesso.
- Testes verificam sanitização, extensão, unicidade e manutenção da poda por idade.

### Toques obscurecidos

- Extrair o efeito já existente para um componente Compose pequeno que salva e
  restaura `filterTouchesWhenObscured` da `LocalView`.
- Aplicar nas telas de bloqueio, backup e recuperação e também dentro dos
  diálogos de confirmação destrutiva, cuja janela é separada.
- Não alterar flags globais de outras telas nem afirmar proteção contra root ou
  serviços de acessibilidade privilegiados. Validar em emulador os botões reais e
  a restauração do valor anterior ao sair da composição.

### `ACTION_SEND`

- `BackupIntake` usa `AtomicReference<Uri?>` com `getAndSet(null)` e publica uma
  revisão em `StateFlow`.
- `offer` guarda o URI mais recente e incrementa a revisão. `AppNavHost` reage à
  revisão navegando com `launchSingleTop`; `BackupScreen` reage à mesma revisão
  consumindo o URI, inclusive quando já está aberta.
- O caminho de recuperação `openBackupOnStart` continua funcionando sem URI.
- Testes instrumentados cobrem consumo único, URI mais recente e segundo share;
  o smoke manual cobre destino fora/dentro da tela de backup.

# Fase 2 — desempenho

## 11. Menos memória na descriptografia

Usar `Cipher.doFinal(input, HEADER_LENGTH, input.size - HEADER_LENGTH)` em vez de
copiar o ciphertext. Header, KDF, GCM e exceções não mudam. Além dos testes
existentes, um roundtrip com 128 KiB de bytes aleatórios cobre a chamada com
offset sem alocar 32 MiB no teste JVM.

## 12. Resumo da Home com linhas limitadas

Arquivos: `WorkoutSessionDao.kt`, `BodyMetricDao.kt`, repositórios,
`HomeViewModel.kt` e novo teste instrumentado.

Novas leituras:

- `observeLatestUnfinishedSession`: mesma ordenação e `LIMIT 1` da consulta
  atual, como `Flow<WorkoutSessionEntity?>`.
- `observeLatestFinishedSession`: `finishedAt IS NOT NULL`,
  `ORDER BY startedAt DESC, id DESC LIMIT 1`.
- `observeLatestEntry`: `ORDER BY date DESC, id DESC LIMIT 1`.

A Home usa diretamente a sessão em andamento e a última finalizada. O título
continua resolvido em todas as fichas, inclusive arquivadas; as cinco fichas
exibidas continuam limitadas na UI. Testar sessão antiga aberta, finalizada mais
recente, métricas fora de ordem e último treino de ficha arquivada.

## 13. Séries em lote e assinatura única

Uma consulta faz join de `workout_sets` com `workout_session_exercises` por
`sessionId`, ordenando deterministicamente. O repositório agrupa por
`sessionExerciseId`; `loadOngoing` e `loadDetail` usam o mapa. Exercícios sem
séries continuam presentes com lista vazia.

Quando `_exerciseFilter == null`, `filteredSessions` coleta o StateFlow
`sessions` existente em vez de assinar a query novamente.

O prefill “repetir última vez” permanece no caminho atual. O teste compara o
mapa em lote com `getSetsForSessionExercise`, cobrindo exercício repetido, sem
séries, desempate e isolamento de outra sessão.

## 14. Lifecycle e thumbnails

1. Declarar `androidx.lifecycle:lifecycle-runtime-compose:2.9.2`, já resolvida
   transitivamente, e substituir `collectAsState` por
   `collectAsStateWithLifecycle` nos mesmos pontos, mantendo valores iniciais.
2. Envolver a lava lamp em `repeatOnLifecycle(Lifecycle.State.STARTED)`, mantendo
   bitmap, objetos reutilizados, frame cap e aparência.
3. `produceState` usa `photoPath` e `maxDecodeDimension` como chaves.
4. `inSampleSize` é a menor potência de dois que deixa o maior lado decodificado
   menor ou igual ao limite, com divisão inteira e sem overflow.
5. A lista de 48 dp usa `maxDecodeDimension = 192`; o formulário mantém 512.
   Nenhum cache compartilhado novo.

Testes JVM cobrem limites exatos, imagens menores, potências de dois e parâmetros
inválidos. Não haverá afirmação de FPS/heap sem medição dedicada.

## 15. Virtualização sem redesign

Arquivos: `GymFiikCards.kt`, `BodyMetricsScreen.kt`,
`WorkoutTemplatesScreen.kt`.

Cada métrica/ficha será item próprio de `LazyColumn`, com `key` pelo `id` e sem
Paging. `GymFiikPanel` aceita `Shape` opcional com padrão atual. Espaçamento
global vira espaçamento explícito entre seções; linhas de um grupo ficam
contíguas, com cantos arredondados somente nas extremidades. Padding, textos,
ações e diálogos permanecem.

Validar visualmente lista vazia, uma linha, várias ativas e várias arquivadas.
Não adicionar biblioteca de Compose UI test apenas para contar composições.

## 16. Documentação e dependency verification

- Atualizar `SECURITY.md` com validação, snapshot, limites, recuperação,
  confinamento, compartilhamento e riscos residuais restantes.
- Corrigir a descrição de componentes exportados: a `MainActivity` é o único
  componente do app exportado; o receiver do AndroidX é separado e protegido por
  `android.permission.DUMP`.
- Atualizar `org.json` de teste para `20260814` e regenerar/revisar os checksums
  se o grafo mudar.
- Documentar que process death ainda pode deixar foto órfã e que dados legados
  inválidos exigem correção controlada, nunca limpeza automática.

## 17. Verificação e critérios de aceite

Cada componente terá primeiro um teste que falha pelo motivo esperado, seguido
da implementação mínima e da repetição do teste.

```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease :app:lintRelease
./gradlew :app:connectedReleaseTestAndroidTest
```

Se o grafo mudar:

```bash
./gradlew --write-verification-metadata sha256 \
  testDebugUnitTest assembleDebug assembleRelease \
  assembleReleaseTestAndroidTest :app:lintRelease
```

Critérios:

- Testes novos falham antes da respectiva correção e passam depois.
- Suítes JVM e instrumentada verdes em `releaseTest` com R8; lint release sem
  erros e sem suprimir warning novo.
- Payload inválido não chega a `PendingRestore`, nem altera banco/arquivos, nem
  expõe plaintext em exceções.
- Restore com falha preserva dados antigos e não deixa fotos novas; sucesso
  remove antigas sem referência e não acumula arquivos por tentativa.
- Um arquivo fora das pastas de fotos não pode ser lido/removido; streams de
  imagem acima do limite não deixam parcial.
- Recuperação sem falha de chave preserva envelope/alias; o banco arquivado
  continua abrindo com a passphrase correspondente.
- Exportação é referencialmente consistente, completa e nunca oferece documento
  acima do limite de importação.
- Home, sessão e detalhe mantêm estados funcionais com as leituras otimizadas.
- APK release continua não depurável, sem `INTERNET`; backup continua `GFK1`.

## 18. Fora de escopo e próximos gatilhos

- Recompactar originais ou alterar o teto de 32 MiB: exige decisão de qualidade,
  formato e compatibilidade com fotos/backups já existentes.
- Streaming/novo formato: somente se profiler mostrar heap inadequado após as
  correções locais.
- Reparo automático de dados legados inválidos: exige fluxo explícito de
  correção, pois séries e métricas são append-only.
- Reconciliação global de fotos órfãs: exige cobrir process death e fotos em
  uso sem abrir o banco ou fazer IO na main thread.
- Prefill em lote, índices e Room v4: somente após query plan representativo.
- Cache LRU de imagens: somente após traces de decodes repetidos.
- APKs por ABI/AAB: depende do canal de distribuição.
- Atualizações de stack: avaliação separada por changelog e risco.

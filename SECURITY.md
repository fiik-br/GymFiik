# Segurança do GymFiik

Este documento descreve o modelo de ameaça e os controles de segurança
do app Android. Ele também separa o que é responsabilidade do app local
do que só existe quando houver um backend.

## Resumo

O GymFiik é **local-first**: os dados (catálogo, fichas, treinos,
métricas, fotos, lembretes e backups) ficam no sandbox privado do app e
não há conta, login, telemetria ou anúncios. A única função de rede é a
verificação/download opcional de atualizações no GitHub (pode ser desligada
nas Configurações); a transferência entre aparelhos usa um arquivo
`.gfk` cifrado com senha.

Isso torna inaplicáveis, hoje, os controles que dependem de servidor —
hash de senha de conta, MFA/TOTP, JWT/refresh, RBAC, HTTPS, rate
limiting e CORS. Implementá-los dentro do cliente seria criar um backend
fictício, sem aumentar a segurança real. A seção
[Quando houver uma API](#quando-houver-uma-api) traz o checklist para
esse momento.

## Modelo de ameaça

Ativos protegidos:

- histórico de treinos e fichas;
- medidas corporais (dados de saúde);
- fotos anexadas aos exercícios;
- arquivo de backup exportado.

Cenários considerados:

1. **Aparelho perdido/roubado** — alguém com acesso físico tenta abrir
   os dados do app.
2. **Arquivo malicioso compartilhado** — outro app envia um arquivo
   enorme ou adulterado para a tela de importação.
3. **Backup exfiltrado** — o `.gfk` vaza e alguém tenta abrir sem a
   senha.
4. **App malicioso no mesmo aparelho** — tenta ler os arquivos privados
   ou enviar um `Intent` forjado para o GymFiik.
5. **Entrada abusiva** — textos colados gigantes ou com caracteres de
   controle tentam quebrar a UI/banco.
6. **Vazamento por mensagem de erro** — a UI expõe caminho de arquivo,
   stack trace ou detalhe interno.

Fora do escopo: aparelho com root e sistema operacional comprometido.
A captura de tela e o bloqueio na abertura são opcionais, desligados por
padrão, e valem na próxima abertura do app.

## Controles ativos

### Superfície e permissões

- O app declara `INTERNET` somente para verificar e baixar releases do
  GitHub (`api.github.com` e o APK da release) com TLS e âncoras do
  sistema; `network_security_config.xml` bloqueia HTTP em claro. A
  checagem automática respeita o interruptor das Configurações; nenhum
  dado de treino, medida ou conta é enviado — só o `User-Agent` com a
  versão do app. `REQUEST_INSTALL_PACKAGES` só abre a tela do sistema
  para instalar uma atualização já baixada e conferida; o Android sempre
  pede confirmação.
- Também são declaradas `VIBRATE` (vibração opcional no fim do descanso),
  `POST_NOTIFICATIONS` (pedida só ao ativar lembretes locais no Android
  13+), `USE_BIOMETRIC`/`USE_FINGERPRINT` (biblioteca AndroidX do
  `BiometricPrompt`) e a permissão interna
  `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. O link externo do perfil
  `github.com/fiik-br` abre no navegador o usuário via `ACTION_VIEW`.
- O download de atualização confere tamanho, pacote, versão mais nova e
  coincidência da assinatura SHA-256 do APK com a do app instalado antes
  de oferecer o instalador; arquivos parciais são apagados em erro ou
  cancelamento. O APK baixado fica em `cache/updates`, exposto apenas ao
  instalador pelo `FileProvider` com grant de leitura temporário.
- Câmera e galeria são acessadas por `Intent` do sistema, sem permissão
  própria.
- A `MainActivity` aplica `FLAG_SECURE` antes de montar a UI somente
  quando "Bloquear print da tela" estiver ligado. Nesse caso, capturas e
  gravações viram uma imagem bloqueada e o snapshot do app no seletor de
  recentes deixa de mostrar treinos, medidas ou fotos. Com a opção
  desligada (padrão), o sistema pode capturar a tela.
- A `MainActivity` é o único componente do app com `exported=true`
  (launcher). O `FileProvider` é `exported=false` e usa uma allow-list
  (`file_paths.xml`) com somente `cache/exercise_capture` (staging da
  câmera), `cache/backup_share` (cópia temporária do `.gfk`),
  `cache/updates` (APK baixado para instalação) e `cache/recap_share`
  (retrato compartilhado). `filesDir` — banco SQLCipher, preferências e
  fotos permanentes — não é exposto.
  O `ProfileInstallReceiver`, adicionado pelo AndroidX, é exportado, mas
  exige `android.permission.DUMP`, indisponível para um app comum.
- O compartilhamento usa `FLAG_GRANT_READ_URI_PERMISSION` (somente
  leitura, apenas para o app escolhido) e o
  `cache/backup_share` é limpo pelo `BackupShareStore`: cópias com mais
  de 1 hora são apagadas na inicialização e antes de cada nova
  exportação.
- O filtro de compartilhamento aceita apenas
  `application/octet-stream`; em tempo de execução, `MainActivity` ainda
  exige exatamente esse MIME e um `content://` antes de aceitar o
  arquivo. Um `Intent` explícito forjado é descartado.
- Sem WebView e sem HTML: o Compose renderiza texto literal, então XSS
  não tem superfície.

### Dados em repouso

- Banco Room, preferências e fotos ficam em armazenamento interno
  privado, protegido pelo sandbox do Android e pela criptografia de
  arquivos (FBE) do sistema.
- **Banco Room cifrado com SQLCipher 4.22.0.** A passphrase tem 32 bytes
  gerados por `SecureRandom` e não é persistida em claro: ela é
  embrulhada com AES-256-GCM por uma chave não exportável do Android
  Keystore (alias `gymfiik_db_wrap_v1`) e guardada como
  `versão + IV + ciphertext` em Base64 nas preferências privadas
  `gymfiik_security`. A chave bruta nunca sai do Keystore.
- Instalações antigas com `gymfiik.db` em texto puro são migradas no
  primeiro launch: o banco legado é anexado com `sqlcipher_export`, o
  `user_version` é preservado, o resultado passa por `integrity_check`
  e só então substitui o arquivo original. Uma migração interrompida
  entre o `delete` e o `rename` é recuperada na inicialização seguinte.
  Depois do sucesso, o arquivo plaintext e os sidecars `-wal`, `-shm` e
  `-journal` são apagados, assim como o temporário `.encrypting` e os
  sidecars dele. Uma falha antes da remoção do plaintext limpa somente os
  temporários; uma recuperação após o delete remove também o WAL
  plaintext residual. Um launch normal nunca apaga o WAL cifrado ativo.
  Arquivamentos interrompidos entre renames retomam o mesmo nome base,
  mantendo principal e sidecars associados.
- A abertura do banco executa um `SELECT 1` real durante o gate; apenas
  construir o Room não basta. Sem a chave do Keystore, o banco cifrado
  não abre. O app **não apaga nada**: mostra recuperação, oferece tentar
  de novo e permite restaurar um `.gfk` após confirmação. O banco ilegível
  (principal + sidecars) é arquivado em `filesDir/database_recovery`.
  A chave só é rotacionada quando a causa é `DatabaseKeyException`; em
  falha de IO, Room ou schema, envelope e alias são preservados, assim o
  banco arquivado continua decifrável com a passphrase correspondente.
- `android:allowBackup="false"` + `data_extraction_rules.xml` impedem
  cópia do banco/preferências/fotos para nuvem ou transferência entre
  aparelhos pelo sistema. O caminho suportado é o backup `.gfk` cifrado.
- O app não guarda senhas, tokens ou documentos. Preferências locais
  (tema, idioma, cor, privacidade, lembretes, último backup e cache de
  atualização) ficam em DataStore/SharedPreferences privados; a senha do
  backup automático só é persistida cifrada pelo Android Keystore.

### Bloqueio do app

- "Bloquear entrada no app" desligado é o padrão. Quando ligado **e** o
  aparelho tem uma credencial segura cadastrada
  (`KeyguardManager.isDeviceSecure`), o GymFiik abre bloqueado: o
  conteúdo só é composto depois da autenticação. A preference é lida na
  abertura, então alternar o switch vale na próxima abertura.
- O desbloqueio usa `BiometricPrompt` com `BIOMETRIC_STRONG` e permite
  a credencial do dispositivo (PIN, padrão ou senha) como alternativa.
  Em Android 10 e anteriores, o mesmo fluxo é obtido com
  `setDeviceCredentialAllowed(true)`, porque a combinação nativa só
  existe a partir do Android 11.
- Ícone, título e botão de nova tentativa ficam na tela de bloqueio;
  cancelar ou errar a autenticação mantém o app bloqueado. A tela
  também ignora o botão Voltar.
- Enquanto a tela de bloqueio está composta, a view raiz ativa
  `View.filterTouchesWhenObscured`: toques marcados pelo sistema como
  vindos através de uma janela sobreposta (`FLAG_WINDOW_IS_OBSCURED` ou
  `FLAG_WINDOW_IS_PARTIALLY_OBSCURED`) são descartados. Isso mitiga
  *tapjacking* contra o botão de desbloqueio. Ao desbloquear, a flag
  anterior da view é restaurada; a eficácia depende de o sistema
  classificar corretamente a sobreposição. O mesmo efeito protege as
  telas de backup/recuperação e seus diálogos destrutivos, cuja janela é
  separada da Activity.
- O app se re-bloqueia após **1 minuto** em segundo plano, medido por
  um relógio monotônico (`System.nanoTime`), não pelo relógio do
  sistema — mudar a hora do aparelho não encurta o bloqueio.
- Sem credencial segura no aparelho não há o que verificar: mesmo com a
  opção ligada o app não se bloqueia, e a proteção volta a ser apenas
  sandbox + FBE (ver riscos residuais).
- O bloqueio é uma barreira de **interface**, não de criptografia do
  banco: ele impede o uso casual do app, mas **não protege a chave do
  banco**. A passphrase do SQLCipher é embrulhada por uma chave AES do
  Keystore que não exige autenticação do usuário
  (`setUserAuthenticationRequired` não é usado) e fica disponível ao
  processo do app. Código executando nesse processo (root, build
  depurável ou malware com os mesmos privilégios) consegue abrir o banco
  sem passar pelo `BiometricPrompt`. Vincular a chave à biometria
  exigiria `setUserAuthenticationRequired(true)` e um fluxo próprio para
  tratar a invalidação da chave; esse não é o modelo atual. A proteção
  do banco em repouso continua sendo Keystore + sandbox + FBE.

### Backup `.gfk`

- AES-256-GCM (confidencialidade + autenticação) com salt e IV
  aleatórios por arquivo.
- Chave derivada da senha com PBKDF2-HMAC-SHA256 e 310.000 iterações.
- A senha nunca é persistida. Cópias em `CharArray` são zeradas depois
  do uso.
- Novas senhas exigem de 8 a 128 caracteres. A importação aceita senhas
  mais curtas para não quebrar backups de versões antigas; o teto de 128
  continua valendo.
- A leitura do arquivo importado tem teto de **32 MiB**
  (`readAtMost`). A exportação aplica o mesmo teto ao documento final e
  falha antes de oferecer um arquivo que a importação recusaria.
- Antes do parse, o JSON é limitado a 32 níveis e 100.000 containers.
  Versão, campos e arrays obrigatórios são exigidos. Depois, um validador
  rejeita textos proibidos, números não finitos/inválidos, IDs ou ordens
  duplicados, referências quebradas e fotos ausentes, extras ou
  duplicadas. Base64 é validado antes de qualquer escrita.
- A exportação lê tabelas e fotos dentro de uma única transação Room e
  valida o snapshot. Foto referenciada ausente/ilegível ou dado inválido
  impede o backup; nenhuma omissão é anunciada como sucesso completo.
- A restauração valida tudo antes do replace-all. Se Room não confirmar,
  somente as fotos novas são removidas; após o commit, as antigas sem
  referência são apagadas. Uma falha posterior do DataStore informa
  `accentApplied=false` em vez de alegar que nada foi restaurado.
- GCM rejeita senha errada e qualquer adulteração do arquivo. A
  descriptografia usa o array original com offset, sem uma cópia explícita
  integral do ciphertext no código do app.
- Cada cópia de compartilhamento recebe UUID próprio: um grant antigo
  nunca aponta para o ciphertext de uma exportação posterior. Cópias com
  mais de 1 hora são podadas. O SAF é escrito com truncamento explícito
  (`"wt"`). O arquivo salvo pelo usuário fica fora do sandbox.
- Erros de exportação/importação mostram mensagens genéricas na UI.
  Falhas de JSON/schema não preservam a exceção original, que poderia
  conter o plaintext inteiro no Logcat de debug.
- A recepção usa `AtomicReference.getAndSet(null)` e uma revisão
  observável: o URI é consumido uma única vez, e um novo `ACTION_SEND`
  também é carregado quando a tela de backup já está aberta.

### Entrada e persistência

- Room usa consultas com parâmetros vinculados; não há `rawQuery` ou
  `execSQL` fora do seed, que também usa `?`.
- Nomes e rótulos (exercício, ficha, grupo muscular, equipamento) têm
  limite de 120 caracteres; observações, 1.000.
- Caracteres de controle (NUL, escape, bell) e controles de direção
  bidi são rejeitados; quebras de linha/tab são aceitas apenas em
  observações.
- As regras são aplicadas nos formulários e revalidadas nos repositórios
  (`ExerciseRepository`, `WorkoutRepository` e
  `BodyMetricsRepository`) antes de qualquer escrita. Cargas, RPE e
  medidas precisam ser números finitos; `NaN` e infinitos são recusados.
- O seed do catálogo é testado para caber nos mesmos limites.
- Fotos são lidas/apagadas somente dentro de `exercise_images` ou do
  staging de câmera, com paths canônicos. A cópia de entrada tem teto de
  32 MiB e remove parciais em falha. Escolhas concorrentes usam um ID de
  seleção, o save espera a cópia e fotos pendentes são removidas ao
  abandonar o formulário. Staging de câmera com mais de 24 horas é podado.

### Erros e privacidade

- A UI recebe mensagens de validação no idioma escolhido (com fallback
  localizado) ou mensagens genéricas de falha, nunca stack trace ou
  caminho interno.
- Em builds debug, o Logcat registra apenas a exceção técnica, sem
  conteúdo de treino, medidas ou senha.
- O build release liga R8 (`isMinifyEnabled`) e `shrinkResources`, com
  `assumenosideeffects` removendo todas as chamadas de
  `android.util.Log` do app: em produção nem a exceção técnica vai para
  o Logcat. O mapeamento de ofuscação fica apenas em
  `build/outputs/mapping` e não é versionado.

### Build de produção

- R8 com `proguard-android-optimize.txt` remove código e recursos não
  usados, ofusca símbolos e reduz o APK. O release inclui só ABIs ARM
  (`armeabi-v7a` e `arm64-v8a`), o que corta o SQLCipher nativo de
  emuladores x86/x86_64 (~4,2 MB); debug e testes mantêm as quatro ABIs.
- As regras de keep de Room, SQLCipher e AndroidX vêm das consumer rules
  das próprias bibliotecas; `app/proguard-rules.pro` só acrescenta a
  remoção de logs.
- Ofuscação **não** é fronteira de segurança: ela encarece engenharia
  reversa, mas não substitui criptografia, Keystore ou bloqueio do app.

### Dependências de build

- `gradle/verification-metadata.xml` fixa o SHA-256 de cada artefato
  resolvido pelo build (plug-ins, bibliotecas, processadores KSP e
  ferramentas de lint), inclusive `.pom`/`.module`. O Gradle falha se um
  artefato não corresponder ou se uma dependência nova não estiver
  registrada.
- A verificação é habilitada automaticamente pela presença do arquivo.
  Ao atualizar uma dependência, regenere os checksums e revise o diff:
  ```bash
  ./gradlew --write-verification-metadata sha256 \
    :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
  ```
- `./gradlew :app:lintRelease` roda o Android Lint no release. O build
  falha em erros de lint; o relatório fica em
  `app/build/reports/lint-results-release.txt`. O CI do GitHub Actions
  roda testes unitários e lintRelease em push/PR.

## Itens exclusivos de backend

Os requisitos abaixo não têm onde ser aplicados enquanto o produto não
tiver servidor. Eles permanecem no roadmap de segurança:

| Requisito | Por que não se aplica hoje |
| --- | --- |
| Hash de senha (Argon2id/bcrypt) | Não existem contas nem senhas armazenadas; a senha do backup só deriva chave e não é salva. |
| MFA/TOTP | Não há login. |
| JWT de 15 min + refresh | Não há sessão, API ou emissor de token. |
| RBAC | Não há usuários, papéis ou recursos remotos. |
| HTTPS/TLS 1.2/1.3 | A única chamada de rede é a checagem/download de atualizações no GitHub em HTTPS; não há API do produto. A base bloqueia HTTP em claro e confia apenas nas âncoras do sistema. |
| Rate limiting | Não há endpoint. O equivalente local é o teto de importação e o limite de senha. |
| CORS estrito | Não há navegador nem API HTTP. |
| Mascaramento de documentos/cartões | O app não coleta CPF, cartão ou documento. |

## Riscos residuais

- **Consulta de atualizações no GitHub.** Com a verificação ligada (padrão),
  o app contata `api.github.com` ao abrir e expõe IP e versão no
  `User-Agent` ao GitHub; a resposta também informa qual versão está
  disponível. O usuário pode desligar a checagem nas Configurações; a
  instalação continua dependendo do instalador do sistema e da
  conferência de assinatura.
- **Lembretes locais.** Notificações de treino e de backup atrasado são
  geradas por WorkManager no aparelho, sem servidor, e só aparecem depois
  de ativadas nas Configurações com a permissão de notificação do Android
  13+ concedida. O conteúdo exibido não sai do aparelho.
- **Força da senha do backup.** O arquivo pode sofrer brute force
  offline; PBKDF2 com 310k iterações encarece o ataque, mas uma senha
  fraca continua fraca.
- **Senha do backup em memória.** As cópias em `CharArray` são zeradas
  após o uso, mas o campo de texto do Compose mantém a senha como
  `String` (imutável) enquanto a tela estiver aberta; não há como zerar
  uma `String` na JVM.
- **Perda definitiva da chave do banco.** Se a chave do Android Keystore
  for invalidada e não houver backup `.gfk`, os dados cifrados não podem
  ser recuperados. O app preserva o arquivo e oferece a restauração,
  mas não consegue decifrá-lo sem a chave original.
- **Cópia de compartilhamento em cache.** O `.gfk` exportado pode
  permanecer por até 1 hora em `cache/backup_share` após o
  compartilhamento, protegido pelo sandbox e pelo grant temporário do
  `FileProvider`. O arquivo salvo pelo SAF é a cópia durável.
- **Privacidade desligada por padrão.** Sem "Bloquear print da tela",
  outro app com permissão de captura ou o próprio usuário pode registrar
  a tela com treinos, medidas e fotos; sem "Bloquear entrada no app",
  quem pegar o aparelho desbloqueado abre o app direto. As duas opções
  são escolhas do usuário e valem na próxima abertura.
- **Aparelho sem credencial segura.** Sem PIN, padrão ou senha, o
  bloqueio do app não pode ser ativado e o conteúdo volta a depender
  apenas de sandbox + FBE. Um leitor biométrico comprometido no nível
  do sistema também fica fora do controle do app.
- **Bloqueio do app não é barreira criptográfica.** Biometria e
  credencial do aparelho protegem apenas a UI; a chave que abre o banco
  continua disponível ao processo do app (ver
  [Bloqueio do app](#bloqueio-do-app)).
- **Dados legados inválidos.** Se uma versão antiga já gravou números não
  finitos ou paths de foto inválidos, a exportação falha explicitamente
  em vez de produzir um backup parcial. Nenhuma limpeza automática apaga
  esses registros; uma correção controlada continua necessária.
- **Fotos órfãs após process death.** Abandonar o formulário e restores
  com falha são compensados, mas uma morte abrupta entre escrita, commit
  e limpeza ainda pode deixar um arquivo sem referência. Não há varredura
  global na inicialização para evitar IO e abertura antecipada do banco.
- **Heap em backups grandes.** O teto de 32 MiB limita o documento, mas
  plaintext, JSON, Base64 e fotos coexistem durante o fluxo. O app reduz
  cópias explícitas e recusa excesso de estrutura, sem garantir um pico
  fixo de heap em qualquer aparelho.
- **Aparelho comprometido.** Root, depuração USB habilitada ou malware
  com privilégios de sistema ficam fora do controle do app. Com root e
  o aparelho desbloqueado, o Keystore pode ser abusado pelo processo do
  próprio app; a proteção deixa de ser garantida.

## Riscos mitigados

- **Banco Room em texto puro.** Mitigado com SQLCipher e passphrase
  aleatória protegida pelo Android Keystore (ver
  [Dados em repouso](#dados-em-repouso)). Restam apenas os cenários de
  aparelho comprometido descritos acima.

## Quando houver uma API

Checklist mínimo antes de integrar o app a um servidor:

- [ ] TLS 1.2+ obrigatório, HSTS e certificados válidos; nunca HTTP em
  claro. Manter `networkSecurityConfig` sem exceções de domínio.
- [ ] Senhas de conta com Argon2id (ou bcrypt com custo adequado), salt
  único e pepper gerenciado no servidor.
- [ ] MFA/TOTP com códigos de recuperação de uso único.
- [ ] Access token JWT de 15 minutos + refresh token rotativo, revogável
  e armazenado no Android Keystore.
- [ ] RBAC no servidor, negado por padrão; o cliente nunca é fonte de
  autorização.
- [ ] Rate limiting por IP/usuário nas rotas de login, MFA e refresh.
- [ ] CORS restrito às origens oficiais (se houver web) e validação de
  `Origin`.
- [ ] Erros de API genéricos para o cliente, com correlation id apenas
  no log do servidor.
- [ ] Prepared statements/ORM no servidor e validação de entrada nos
  dois lados.
- [ ] Revisão de privacidade para dados de saúde (medidas corporais) e
  política de retenção/exportação.

## Verificação

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
./gradlew :app:lintRelease
./gradlew :app:connectedReleaseTestAndroidTest   # R8, precisa de emulador/aparelho
```

O build type `releaseTest` existe só para instrumentação: reaplica o R8
e o `shrinkResources` do release, assina com a chave de debug e desliga
a ofuscação para que o APK de teste continue enxergando as classes do
app. As regras de keep do contrato de teste ficam em
`app/proguard-test-rules.pro`. Assim, o fluxo de exportar/restaurar um
`.gfk` é exercitado de ponta a ponta no DEX minificado pelo R8, embora
não no artefato exato de distribuição.

O `release` de produção é assinado com a chave privada guardada fora do
repositório (`~/.gymfiik/keystore/`); `keystore.properties` e arquivos
`*.jks` estão no `.gitignore`. O AGP 9 usa R8 em full mode por padrão,
com `shrinkResources`, remoção das chamadas de `Log` e sem símbolos de
debug nativos. Isso dificulta a leitura do DEX, mas **não torna o
código-fonte secreto**: um APK distribuído sempre pode ser desmontado.
A confidencialidade real vem de não distribuir o artefato, guardar o
keystore e o `mapping.txt` em local privado e não os commitar.

Os testes cobrem sanitização e números não finitos, limites estruturais e
semânticos do payload, senha errada/adulteração, snapshot concorrente,
rollback real por trigger SQLite, compensação de fotos, falha de accent,
paths externos, streams acima do limite e seleção de fotos fora de ordem.
A migração é verificada com dados no WAL plaintext, temporários de falha
e arquivamento parcial. A abertura com passphrase incompatível chega ao
gate e a recuperação preserva a chave quando a falha não é de chave.
Também há cobertura do consumo atômico de `ACTION_SEND`, do resumo da
Home com `LIMIT 1`, da leitura de séries em lote, do cálculo de
`inSampleSize` e da persistência das duas preferências de privacidade. Os testes de bloqueio cobrem timeout, rotação e
cancelamento. Tudo instrumentado roda em `releaseTest`, minificado pelo
R8; o release de produção passa por `lintRelease`, `lintVitalRelease`, R8
e `shrinkResources`, com os logs removidos do DEX final.

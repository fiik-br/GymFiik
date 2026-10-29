# Segurança do GymFiik

Este documento descreve o modelo de ameaça e os controles de segurança
do app Android. Ele também separa o que é responsabilidade do app local
do que só existe quando houver um backend.

## Resumo

O GymFiik é **100% offline**: não declara a permissão `INTERNET`, não
possui biblioteca de rede, API, login ou conta de usuário. Os dados
(catálogo, fichas, treinos, métricas e fotos) ficam no sandbox privado
do app, e a transferência entre aparelhos é feita por um arquivo `.gfk`
cifrado com senha.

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
Captura de tela do conteúdo do app é bloqueada com `FLAG_SECURE`.

## Controles ativos

### Superfície e permissões

- Não há `INTERNET` nem biblioteca de rede. As únicas permissões são
  `USE_BIOMETRIC` e `USE_FINGERPRINT`, declaradas pela biblioteca
  AndroidX do `BiometricPrompt`, e a permissão interna
  `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` adicionada pelo AndroidX.
- Câmera e galeria são acessadas por `Intent` do sistema, sem permissão
  própria.
- A `MainActivity` aplica `FLAG_SECURE` antes de montar a UI. Capturas
  de tela e gravações viram uma imagem bloqueada, e o snapshot do app no
  seletor de recentes também deixa de mostrar treinos, medidas ou fotos.
- Apenas a `MainActivity` é `exported=true` (launcher). O `FileProvider`
  é `exported=false` e usa uma allow-list (`file_paths.xml`) com somente
  `cache/exercise_capture` (staging da câmera) e `cache/backup_share`
  (cópia temporária do `.gfk`). `filesDir` — banco SQLCipher,
  preferências e fotos permanentes — não é exposto.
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
- **Banco Room cifrado com SQLCipher 4.19.1.** A passphrase tem 32 bytes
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
  sidecars dele. A mesma limpeza roda em launches seguintes para
  remover restos deixados por um crash.
- Sem a chave do Keystore (por exemplo, chave invalidada, restauração
  parcial dos dados ou troca do bloqueio do aparelho), o banco cifrado
  não abre. O app **não apaga nada**: mostra uma tela de recuperação com
  a causa provável, oferece tentar de novo e permite restaurar um `.gfk`.
  A restauração só começa após confirmação explícita: o banco ilegível
  (arquivo principal + `-wal`/`-shm`/`-journal`) é movido para
  `filesDir/database_recovery`, a chave é rotacionada e um banco novo
  recebe o backup. Os bytes antigos continuam no aparelho, embora não
  possam ser abertos sem a chave original.
- `android:allowBackup="false"` + `data_extraction_rules.xml` impedem
  cópia do banco/preferências/fotos para nuvem ou transferência entre
  aparelhos pelo sistema. O caminho suportado é o backup `.gfk` cifrado.
- O app não guarda senhas, tokens ou documentos. A única preferência
  persistida fora do envelope do banco é a cor de destaque.

### Bloqueio do app

- Quando o aparelho tem uma credencial segura cadastrada
  (`KeyguardManager.isDeviceSecure`), o GymFiik abre bloqueado: o
  conteúdo só é composto depois da autenticação.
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
  classificar corretamente a sobreposição.
- O app se re-bloqueia após **1 minuto** em segundo plano, medido por
  um relógio monotônico (`System.nanoTime`), não pelo relógio do
  sistema — mudar a hora do aparelho não encurta o bloqueio.
- Sem credencial segura no aparelho não há o que verificar: o app não
  se bloqueia, e a proteção volta a ser apenas sandbox + FBE (ver
  riscos residuais).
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
  (`readAtMost`), então um compartilhamento malicioso não força o app a
  alocar memória sem limite.
- GCM rejeita senha errada e qualquer adulteração do arquivo. A suíte
  cobre senha errada, payload adulterado e cabeçalho inválido, tanto no
  nível do documento quanto no fluxo completo de restauração.
- A cópia temporária usada no compartilhamento fica em
  `cache/backup_share` e é apagada quando tem mais de 1 hora, na
  inicialização e antes de cada exportação. O arquivo salvo pelo
  seletor do sistema fica fora do sandbox, sob controle do usuário.
- Erros de exportação/importação mostram mensagens genéricas na UI; a
  causa fica apenas no Logcat (e é removida no release).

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
  `BodyMetricsRepository`) antes de qualquer escrita.
- O seed do catálogo é testado para caber nos mesmos limites.

### Erros e privacidade

- A UI recebe mensagens de validação em português ou mensagens genéricas
  de falha ("Não foi possível ler o arquivo."), nunca stack trace ou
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
  usados, ofusca símbolos e reduz o APK (no build de referência, de
  28 MB para 9,8 MB).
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
    testDebugUnitTest assembleDebug assembleRelease \
    assembleReleaseTestAndroidTest :app:lint
  ```
- `./gradlew :app:lint` roda o Android Lint em todos os variants. O
  build falha em erros de lint; os avisos ficam em
  `app/build/reports/lint-results-*.txt`.

## Itens exclusivos de backend

Os requisitos abaixo não têm onde ser aplicados enquanto o produto não
tiver servidor. Eles permanecem no roadmap de segurança:

| Requisito | Por que não se aplica hoje |
| --- | --- |
| Hash de senha (Argon2id/bcrypt) | Não existem contas nem senhas armazenadas; a senha do backup só deriva chave e não é salva. |
| MFA/TOTP | Não há login. |
| JWT de 15 min + refresh | Não há sessão, API ou emissor de token. |
| RBAC | Não há usuários, papéis ou recursos remotos. |
| HTTPS/TLS 1.2/1.3 | Não há tráfego de rede. A base já bloqueia HTTP em claro e confia apenas nas âncoras do sistema. |
| Rate limiting | Não há endpoint. O equivalente local é o teto de importação e o limite de senha. |
| CORS estrito | Não há navegador nem API HTTP. |
| Mascaramento de documentos/cartões | O app não coleta CPF, cartão ou documento. |

## Riscos residuais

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
- **Aparelho sem credencial segura.** Sem PIN, padrão ou senha, o
  bloqueio do app não pode ser ativado e o conteúdo volta a depender
  apenas de sandbox + FBE. Um leitor biométrico comprometido no nível
  do sistema também fica fora do controle do app.
- **Bloqueio do app não é barreira criptográfica.** Biometria e
  credencial do aparelho protegem apenas a UI; a chave que abre o banco
  continua disponível ao processo do app (ver
  [Bloqueio do app](#bloqueio-do-app)).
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
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
./gradlew :app:lint
./gradlew connectedReleaseTestAndroidTest   # R8, precisa de emulador/aparelho
```

O build type `releaseTest` existe só para instrumentação: reaplica o R8
e o `shrinkResources` do release, assina com a chave de debug e desliga
a ofuscação para que o APK de teste continue enxergando as classes do
app. As regras de keep do contrato de teste ficam em
`app/proguard-test-rules.pro`; o `release` de produção continua sem
assinatura e com ofuscação. Assim, o fluxo de exportar/restaurar um
`.gfk` é exercitado de ponta a ponta no DEX minificado pelo R8, embora
não no artefato exato de distribuição.

Os testes cobrem limites e sanitização de texto, conformidade do seed
com os limites, política de senha do backup, leitura limitada do
documento importado e criptografia do backup (senha errada, adulteração
e cabeçalho inválido). Os testes instrumentados verificam o envelope do
Android Keystore e a migração de um banco Room em texto puro para
SQLCipher preservando dados e `user_version`, inclusive a recuperação de
uma migração interrompida e a rejeição de passphrase errada. Também
cobrem o envelope corrompido (erro tipado sem apagar o valor salvo), a
rotação de chave e o arquivamento do banco ilegível com os sidecars. A
migração também é testada com uma linha que existe apenas no `-wal` do
banco plaintext: o dado é importado e o sidecar é removido. Os testes
unitários do bloqueio cobrem o timeout de 1 minuto, a rotação de tela e
o cancelamento da autenticação. Os testes de `BackupShareStore` cobrem a
poda por idade e a sanitização do nome, e o teste instrumentado do
`FileProvider` confirma que banco, preferências e fotos permanentes não
são expostos. O fluxo instrumentado de backup verifica senha errada,
payload adulterado, cabeçalho inválido e a restauração completa — linhas,
foto e accent — sobre um Room real. Esse fluxo roda no build
`releaseTest`, minificado pelo R8. O build release passa por
`lintVitalRelease`, R8 e `shrinkResources`; as mensagens de log do app
não aparecem no DEX final.

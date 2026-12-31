# GymFiik

App Android pessoal para registrar e acompanhar treinos de musculação:
fichas, execução das sessões, cargas, histórico, métricas corporais e
evolução — tudo salvo **no próprio aparelho**, sem conta, anúncios ou
servidor próprio.

> **Versão atual:** 0.1.29 (`versionCode 30`) · **Android:** 8.0+ (API 26) ·
> **Stack:** Kotlin, Jetpack Compose, Room/SQLCipher, DataStore, WorkManager

Leia em: [Português](README.md) · [English](README.en.md)

## Índice

- [Visão geral](#visão-geral)
- [Recursos](#recursos)
- [Privacidade e segurança](#privacidade-e-segurança)
- [Instalação](#instalação)
- [Backup e restauração](#backup-e-restauração)
- [Atualizações do app](#atualizações-do-app)
- [Compilando do código](#compilando-do-código)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Histórico de versões](#histórico-de-versões)
- [Limitações conhecidas](#limitações-conhecidas)
- [Perguntas frequentes](#perguntas-frequentes)
- [Contribuição](#contribuição)
- [Licença](#licença)

## Visão geral

O GymFiik substitui a anotação em papel do treino: você monta suas
fichas, registra cada série durante a execução, finaliza a sessão e
acompanha o histórico e as medidas corporais ao longo do tempo.

Ele foi desenhado para ser **offline-first**:

- nenhum dado de treino sai do aparelho por conta do app;
- sem login, sem cadastro, sem anúncios e sem analytics;
- o único uso de rede é a **verificação/download de atualizações**
  publicadas nas releases do GitHub (ver [Atualizações](#atualizações-do-app)),
  e mesmo assim nada é instalado sem a sua confirmação;
- a distribuição é por **APK assinado** publicado nas releases do
  repositório — não há versão na Play Store.

## Recursos

### Treinos

- Tela inicial com o **treino do dia**: escolha o dia da semana e a ficha
  (as setas passam pelas fichas ativas); fichas podem ter dias fixos de
  repetição definidos ao editá-las. Áreas rápidas (Cronômetro,
  Carga 1RM, Histórico, Exercícios), última métrica exibida e fichas ativas.
- Ao iniciar uma sessão, um **cronômetro** mostra o tempo decorrido
  (`MM:SS`, ou `HH:MM:SS` a partir de 1 hora) e atualiza a cada segundo.
- Durante o treino dá para **adicionar e remover exercícios** da sessão;
  ao finalizar, o app pergunta se você quer manter a ficha original ou
  atualizá-la com o treino de hoje.
- A ficha também pode ser iniciada para um **dia anterior**: ao concluir,
  você escolhe se o treino conta para o **dia perdido** ou para **hoje**
  no histórico e na métrica de comparação.
- Registro de séries com **repetições, carga (kg), RPE e observações**,
  com **desfazer** logo após o registro e o botão **repetir última série**
  para preencher o próximo campo com os números anteriores.
- **Descanso cronometrado** fixado na parte inferior da tela enquanto
  você rola a lista de exercícios. Ao terminar o descanso o app vibra e
  toca um bipe curto (respeitando os modos silencioso e vibrar do
  aparelho), e a tela fica ligada durante toda a sessão.
- Ao finalizar, o app mostra o **tempo total** da sessão; no histórico,
  a duração fica registrada com início, fim e duração precisa.
- **Deslizando para o lado** na aba inicial (Treinos), você alterna
  entre **Treino**, **Água** e **Tarefas**: registre a água do dia
  (meta de 2.000 ml) e crie tarefas diárias (ex.: tomar whey,
  creatina) com dias da semana escolhidos — concluir paga um
  **XP pequeno** no ranking.

### Fichas e catálogo de exercícios

- Crie fichas (modelos de treino) reutilizáveis, com exercícios em ordem.
- Catálogo padrão embutido, organizado por grupo muscular e equipamento.
- Exercícios sem foto exibem um **ícone animado colorido por grupo
  muscular**, para identificar rapidamente qual é qual.
- Você pode adicionar exercícios próprios e anexar fotos (galeria ou
  câmera). As fotos são copiadas para o armazenamento interno do app,
  para não dependerem do arquivo original na galeria.

### Evolução, histórico e métricas corporais

- Histórico completo de sessões: data/hora de início e fim, duração,
  exercícios, séries e cargas.
- **Histórico em CSV e evolução por exercício:** exporte os treinos
  concluídos em CSV (data, ficha, exercício, série, tipo, reps, carga,
  RPE e observações) e acompanhe, por exercício, a carga máxima, o 1RM
  estimado (Epley) e o selo de recorde pessoal na sessão.
- Métricas corporais: **peso, gordura corporal %, peito, cintura,
  quadril, braço esquerdo/direito e coxa esquerda/direita**, além de
  observações, com gráfico de evolução.
- **Figura corporal** com versão **homem e mulher**, conforme o sexo
  escolhido no perfil: cada parte medida ganha destaque, e a medida é
  comparada com a anterior (ex.: `32 cm ↑ +1,5`). Um anel resume quantas
  das 7 partes já foram medidas.
- Volume de treino por período (dia, semana, mês, ano) e ranking pessoal
  com curva longa (meses de constância); tocar no cartão abre o **passe
  de recompensas** com os 25 níveis, medalhas e estado de cada um.
  As medalhas conquistadas também aparecem na **vitrine do Perfil**, com
  molduras, título exibido e medalha favorita desbloqueáveis.
- **Sequência semanal amigável:** conta semanas batendo a meta (com
  congelamentos ganhos — uma semana difícil não zera tudo) e um
  **companheiro evolutivo** que cresce com a sua constância.
- **Desafios pessoais** de 7, 14 ou 28 dias (treinos, água, tarefas ou
  volume) com marcos pagos em 25/50/75/100%, e **baú semanal** ao bater
  a meta da semana.
- **Sua jornada:** linha do tempo pessoal (primeiro treino, novos níveis,
  retornos) e **retrospectiva do mês** compartilhável, no Perfil.
- Exportação das métricas em **CSV** (arquivo gerado no aparelho).

### Perfil e configuração inicial

Na primeira abertura (uma única vez — atualizar o app nunca o reabre)
um onboarding animado pergunta, de forma **opcional e pulável**:

1. nome;
2. idade;
3. sexo (Homem / Mulher / não informar — define a figura das métricas);
4. foto de perfil;
5. banner;
6. tema do app (Claro, Escuro ou Dispositivo);
7. cor do app.

Tudo pode ser alterado depois em **Configurações → Perfil** (nome,
idade e sexo) e nas seções de aparência do app. O nome aparece na
saudação da tela inicial (“Olá, \<nome\>”).

### Aparência e privacidade nas configurações

- **Tema:** Claro, Escuro ou seguir o dispositivo (padrão: Claro).
- **Log de versões:** em Sobre, o histórico animado com todas as
  novidades e correções desde a 0.1.0.
- **Cor do app:** a cor escolhida recolore o tema inteiro; o padrão é
  o cinza grafite.
- **Privacidade do aparelho:** opção para bloquear capturas de tela e
  opção para pedir a credencial do aparelho ao abrir o app.
- **Lembretes locais (0.1.29+):** em Configurações → Lembretes, receba
  um lembrete nos dias das fichas em que você ainda não treinou e o
  aviso de backup atrasado. Tudo é gerado no aparelho, funciona offline
  e a permissão de notificações do Android 13+ só é pedida quando você
  ativa.

### Backup e restauração

- **Manual:** um único arquivo `.gfk` criptografado com a senha que
  você escolhe, contendo fichas, treinos, métricas, fotos, perfil e a
  cor do app. A senha **não é salva** no backup manual — sem ela, o
  arquivo não abre em nenhum aparelho.
- **Automático (Drive):** escolha uma pasta uma vez (por exemplo, uma
  pasta do Google Drive no seletor do sistema) e o app grava backups
  sozinho, todo dia, a cada 3 dias ou toda semana. Os arquivos seguem
  o padrão `gymfiik-backup-AAAA-MM-DD.gfk`, e o app mantém os **7 mais
  recentes** — outros arquivos da pasta nunca são apagados. A senha do
  backup automático fica guardada **cifrada com chave do Android
  Keystore** neste aparelho, só para permitir a gravação automática;
  o arquivo continua abrindo em outro aparelho com essa senha.
- **Aviso de backup atrasado (0.1.29+):** notificação local opcional
  quando você fica 7 dias sem um backup novo, ligada em
  Configurações → Lembretes (offline).

### Atualizações do app (0.1.8+)

- Ao abrir, o app verifica se há versão nova na última release do
  GitHub — por padrão, **a cada abertura** (em Configurações você
  limita a 1, 2, 4 ou 8 vezes por dia, ou volta para "a cada
  abertura"); também dá para verificar manualmente em
  **Configurações → Verificar agora**.
- Havendo versão nova, um **mini-aviso dentro do app** (não é
  notificação do sistema) mostra a versão disponível e as novidades
  escritas na release; tocar em **Agora não** dispensa aquela versão.
- **Atualizar** baixa o APK da release exibindo o progresso, confere
  pacote, versão e assinatura em relação ao app instalado e abre o
  **instalador do Android** — que sempre pede a sua confirmação.
- A verificação pode ser **desativada** em
  Configurações → Verificação de atualizações.

## Privacidade e segurança

### Onde os dados ficam

| Dado | Onde fica |
| --- | --- |
| Fichas, sessões, séries, métricas, exercícios | Banco local Room + SQLCipher (criptografado) |
| Preferências (tema, cor, perfil, atualizações, lembretes) | DataStore privado do app |
| Senha do backup automático | Cofre cifrado por chave do Android Keystore (neste aparelho) |
| Fotos de exercícios/perfil/banner | Armazenamento interno gerenciado pelo app |
| APK de atualização baixado | Cache temporário, removido em erro/cancelamento |

A chave do banco é gerada no aparelho e embrulhada por uma chave
AES-256-GCM não exportável do Android Keystore. O backup automático
do Android está **desligado de propósito** (`allowBackup=false`),
porque essa chave não acompanha um backup do sistema: restaurar só o
arquivo do banco geraria um banco ilegível.

### O que sai do aparelho — e quando

| Situação | O que acontece |
| --- | --- |
| Usar treinos, fichas e métricas | Nada sai: tudo fica no aparelho |
| Backup manual | Só o `.gfk` que você salva/compartilha pelo seletor do sistema |
| Backup automático | O app escreve na pasta escolhida via SAF; quem sincroniza com o Drive é o próprio provedor |
| Verificar/baixar atualização | Uma consulta HTTPS ao GitHub (o GitHub vê IP, user-agent com a versão e a hora); nenhum dado de treino é enviado |
| Lembretes locais e aviso de backup | Nada sai: as notificações são geradas no próprio aparelho |

### Permissões

| Permissão | Para quê |
| --- | --- |
| `INTERNET` | Apenas verificar e baixar atualizações das releases |
| `REQUEST_INSTALL_PACKAGES` | Abrir o instalador do Android ao atualizar (a instalação sempre pede confirmação) |
| `VIBRATE` | Vibrar no fim do descanso e no lembrete local |
| `POST_NOTIFICATIONS` | Notificações locais opcionais (Android 13+), pedida só ao ativar lembretes |

Não são declaradas permissões de armazenamento amplo, contatos ou
localização. Fotos e pastas são escolhidas pelos seletores do sistema;
a captura de foto de exercício usa o app de câmera externo. O tráfego
de rede permitido é somente HTTPS (sem texto claro).

### Formato do backup (`.gfk`)

- Cabeçalho `GFK1` + versão, salt aleatório de 16 bytes e IV de 12 bytes.
- Chave derivada da senha com PBKDF2-HMAC-SHA256 (310 mil iterações) e
  cifragem AES-256-GCM; senha nova exige de 8 a 128 caracteres.
- A restauração valida o arquivo completo e só substitui os dados
  atuais **após a sua confirmação explícita** em um diálogo.

Para o modelo de ameaça completo e os controles atuais, veja
[SECURITY.md](SECURITY.md).


## Instalação

### Baixando o APK

1. Abra a **release mais recente** do repositório no GitHub e baixe o
   asset `GymFiik-<versão>-release.apk`.
2. Abra o arquivo baixado. No Android 8 ou superior, o sistema pode
   pedir para **permitir a instalação por este app** (origem
   desconhecida por aplicativo) — é a tela padrão de instalação de APK.
3. Confirme a instalação. Na primeira abertura, a configuração inicial
   aparece (pode ser pulada).

Requisitos: Android 8.0 (API 26) ou superior.

### Compatibilidade

- **Android:** do 8.0 (API 26) até as versões mais recentes — o app é
  compilado e tem como alvo a API 37 (compileSdk 37.2).
- **Arquiteturas (ARM 32 e 64 bits):** o APK de release traz
  bibliotecas nativas (incl. SQLCipher) somente para `armeabi-v7a`
  (ARM 32 bits) e `arm64-v8a` (ARM 64 bits — aparelhos atuais), o que
  deixa o APK cerca de 4,2 MB menor. Emuladores `x86`/`x86_64` usam os
  builds de debug e de teste, que mantêm as quatro ABIs.
- **Páginas de 16 KB:** as bibliotecas nativas são empacotadas sem
  compressão e alinhadas a 16 KB, como exigem aparelhos recentes com
  páginas de memória de 16 KB.

### Primeira abertura

A configuração inicial coleta nome, idade, sexo, foto, banner, tema e
cor do app — **tudo opcional**. Se pular, o app abre com os padrões
(tema claro, cor grafite, figura masculina nas métricas) e você ajusta
depois em Configurações → Perfil e Aparência.

## Backup e restauração

### Backup manual

1. **Configurações → Backup e restauração → Exportar.**
2. Defina e confirme a senha do backup.
3. Salve o arquivo `.gfk` no local escolhido (pode ser uma pasta do
   Google Drive) ou use **Compartilhar backup**.

Guarde a senha: ela não é recuperável. Sem ela, o arquivo não abre.

### Restaurar

1. **Configurações → Backup e restauração → Importar.**
2. Abra o arquivo `.gfk` e digite a senha dele.
3. Confirme a substituição. **Atenção:** restaurar apaga os dados
   atuais deste aparelho e os substitui pelos do arquivo — não há
   como desfazer.

### Backup automático (Drive)

1. **Configurações → Backup automático (Drive).**
2. Escolha a pasta (pode ser uma pasta do seu Google Drive), a
   frequência (todo dia, 3 dias ou semanal) e defina a senha.
3. Ative **Salvar automaticamente** — ou use **Salvar agora** quando
   quiser gravar na hora.

O app mantém os 7 arquivos `gymfiik-backup-AAAA-MM-DD.gfk` mais
novos na pasta. Se o provedor revogar o acesso à pasta, o app desliga
o automático e registra o motivo na tela, para você escolher outra
pasta. Nem todo provedor do seletor do sistema aceita criação de
arquivos pelo app — nesses casos a configuração inicial já falha de
forma honesta, sem gravar backup quebrado.

## Atualizações do app

- O app consulta `GET /repos/fiik-br/GymFiik/releases/latest` no
  GitHub e compara a tag da release com a versão instalada. A
  frequência automática é configurável em Configurações →
  Verificação de atualizações (padrão: a cada abertura; opcional:
  1, 2, 4 ou 8 vezes por dia).
- Só é oferecida atualização quando a tag é maior (ex.: instalada
  0.1.8 → release 0.1.9), e o botão usa o asset `*-release.apk`.
- Ao baixar, pacote, versão e assinatura são conferidos contra o app
  instalado antes de abrir o instalador; download incompleto é apagado.
- Nada é atualizado sozinho: sem o seu toque em **Atualizar** — e sem
  a confirmação na tela do instalador do Android — nada muda.
- Para nunca mais ser avisado, desative **Configurações →
  Verificação de atualizações**. Para checar na hora, use
  **Verificar agora**.

### Publicando uma release (mantenedor)

Toda release no GitHub **deve ter notas nas duas línguas**: primeiro em
português e depois a mesma lista em inglês, após um `---`. O app
instalado mostra as notas exatamente como escritas. Formato do corpo:

```markdown
- Primeira novidade em português.
- Outra correção em português.

---

## English
- First change in English.
- Another fix in English.
```

Toda release **deve terminar** com o aviso abaixo (falso positivo do
Play Protect ao instalar APK fora da Play Store):

> **Aviso — Google Play Protect:** se o Play Protect detectar este APK
> como nocivo, é um falso positivo. O app usa apenas a biblioteca
> padrão do Android (`HttpURLConnection`) para verificar e baixar a
> atualização da release no GitHub e, logo depois, abre a tela de
> atualização do sistema. A instalação **nunca** acontece sozinha:
> ela só atualiza com a sua permissão, na tela do instalador do
> Android.
>
> **Note — Google Play Protect:** if Play Protect flags this APK as
> harmful, it is a false positive. The app only uses Android's
> built-in `HttpURLConnection` to check for and download the update
> from the GitHub release, then opens the system installer screen.
> Installation **never** happens on its own: it only updates with
> your permission, on Android's installer screen.

Publicação manual a partir da máquina do mantenedor (APK assinado):

```bash
./gradlew :app:assembleRelease
cp app/build/outputs/apk/release/app-release.apk ~/Downloads/GymFiik-<versão>-release.apk
gh release create v<VERSÃO> ~/Downloads/GymFiik-<VERSÃO>-release.apk \
  --title "GymFiik <VERSÃO>" --notes-file <arquivo-de-notas>
```

## Compilando do código

### Pré-requisitos

- JDK usado pelo wrapper do projeto e Android SDK com a plataforma
  correspondente ao `compileSdk` (atualmente 37.2); aponte
  `ANDROID_HOME` para o SDK ou crie `local.properties` com `sdk.dir`.
### Comandos

```bash
# Testes unitários (JVM)
./gradlew :app:testDebugUnitTest

# Lint da variante release (erros quebram o build)
./gradlew :app:lintRelease

# APK de release
./gradlew :app:assembleRelease

# APK de debug
./gradlew :app:assembleDebug

# Testes instrumentados no aparelho/emulador (build type releaseTest)
./gradlew :app:connectedReleaseTestAndroidTest
```

### Tipos de build

| Tipo | Para quê |
| --- | --- |
| `debug` | Desenvolvimento; inclui fichas de exemplo (`SEED_WORKOUT_TEMPLATES=true`) |
| `release` | Produção; começa limpo (só o catálogo, sem fichas de exemplo), minificado |
| `releaseTest` | Instrumentação com o pipeline do release; inclui fichas de exemplo, como no debug |

Um detalhe importante: instalar o APK de release e depois rodar a
instrumentação (assinada com a chave de debug) falha por divergência
de assinatura. Nesse caso, desinstale o app antes de rodar
`connectedReleaseTestAndroidTest`.

### Stack principal

- Kotlin + Jetpack Compose (Material 3), Navigation Compose
- Room 2.8 + SQLCipher 4.22.0, DataStore Preferences
- WorkManager 2.12 (backup automático e lembretes locais), AndroidX Biometric (bloqueio de entrada)
- Sem biblioteca de rede: a checagem de atualizações usa
  `HttpURLConnection` da plataforma

## Estrutura do projeto

```text
app/src/main/java/com/gymfiik/app/
├── data/          # banco (Room/SQLCipher), backup, seed, atualização (releases)
├── domain/        # modelos e regras puras (exercícios, sessões, métricas, sexo)
├── media/         # armazenamento de imagens (exercícios, perfil)
├── repository/    # repositórios sobre DAOs/DataStore
├── release/       # notas de release mostradas após atualizar
├── ui/
│   ├── components/  # peças reutilizáveis (figura corporal, gráficos, botões)
│   ├── navigation/  # rotas e barra inferior (Treinos, Fichas, Evolução, Perfil)
│   ├── onboarding/  # configuração inicial animada
│   ├── screens/     # telas por feature (sessão, fichas, histórico, métricas…)
│   ├── theme/       # tema FORJA, cor do app, modo claro/escuro/dispositivo
│   └── update/      # mini-aviso de nova versão e download/instalação
└── MainActivity.kt  # composição dos gates: onboarding → notas → atualização → app
```

## Histórico de versões

| Versão | Destaques |
| --- | --- |
| 0.1.1 – 0.1.3 | Base do app: fichas, treinos, histórico, métricas, backup criptografado; evolução visual |
| 0.1.4 | Redesign “FORJA” da tela Treinos, barra inferior com ícones, tema derivado da cor do app (padrão grafite), modo escuro Branco/Escuro/Dispositivo |
| 0.1.5 | Ícone animado colorido por grupo muscular nos exercícios sem foto |
| 0.1.6 | Backup automático no Drive (SAF + WorkManager, sem tocar a rede) |
| 0.1.7 | Onboarding animado, perfil com nome/idade/sexo, figura homem/mulher nas métricas, cronômetro do treino, métricas comparadas e exportação CSV |
| 0.1.8 | Verificação de atualizações nas releases: mini-aviso com novidades, download+instalador pelo app, pode desativar em Configurações |
| 0.1.9 | Compatibilidade: API 37, ABIs travadas (32/64 bits, APK universal) e libs nativas alinhadas a 16 KB |
| 0.1.10 | Treino do dia por dia da semana e ficha; editar exercícios durante o treino e atualizar a ficha ao finalizar; tema claro/escuro equilibrado e botão de configurações visível; ranking mais balanceado com passe de recompensas |
| 0.1.11 | Onboarding uma única vez; abas deslizáveis Água/Tarefas na sessão com tarefas diárias que pagam XP; vitrine de medalhas no Perfil |
| 0.1.12 | Abas Água/Tarefas movidas para a aba inicial Treinos; medalhas do Perfil com visual novo; aviso do Play Protect nas releases |
| 0.1.13 | Resumo comemorativo pós-treino (XP, recorde pessoal, próximo nível) e missão semanal configurável na tela inicial |
| 0.1.14 | Coleção e identidade: molduras, títulos, medalha fixada e cores especiais do passe; linha do tempo pessoal e retrospectiva mensal; log de versões animado no Sobre |
| 0.1.15 | Desafios pessoais com marcos pagos; sequência semanal com congelamentos; companheiro evolutivo e baú semanal; retrospectiva mensal como cartão PNG |
| 0.1.16 | Correção: retrospectiva mensal em PNG legível (acento, medalha da faixa, barras e rodapé) |
| 0.1.17 | Idioma do app: português, inglês, espanhol, francês, alemão, italiano e japonês, com detecção do sistema e fallback em inglês |
| 0.1.18 | Perfil mais leve (vitrine de medalhas resumida); água com registro personalizado, animação e gráfico de semana/mês/ano; tarefas com animação, roleta de XP e teto de 5/dia; última métrica pela ficha do dia |
| 0.1.19 | Companheiro com vida (pet acompanha o treino com pulinho, humor e evolução); troca de idioma com aviso de reinício; correção do botão final da configuração inicial; logs no idioma ativo |
| 0.1.20 | Correções: a troca de idioma vale de verdade após o reinício; botão final da configuração inicial e "Pular" saem da tela na hora |
| 0.1.21 | Nomes do catálogo de exercícios localizados (171 exercícios, grupos e equipamentos); busca encontra o nome traduzido; personalizados mantêm o texto digitado |
| 0.1.22 | Verificação de atualização a cada abertura do app (padrão); Configurações permite limitar a 1, 2, 4 ou 8 vezes por dia |
| 0.1.23 | Correção: app não trava mais ao abrir a tela de treino com o companheiro; escolha entre contar o treino para o dia perdido ou para hoje |
| 0.1.24 | Correções de problemas de versões antigas |
| 0.1.25 | Escolha dos dias de treino da semana (a sequência não se perde nos descansos); XP evolui o Companheiro; UI de desafio/perfil reorganizada; períodos Dia/Semana/Mês/Ano corrigidos |
| 0.1.26 | Tipos de série (Aquecimento, Principal, Back-off, Falha); opção de contabilizar aquecimento no ranking; pet da sessão arrastável com posição salva e balão de fala |
| 0.1.27 | Pet da sessão com mais reações (tipo de série, primeira série, marcos, descanso e toque) e balão de fala mais duradouro |
| 0.1.28 | Avisos e rótulos restantes localizados nos 7 idiomas; exportação de métricas em CSV com confirmação, erro e estado vazio; correções de digitação e aviso de descanso único |
| 0.1.29 | Histórico em CSV; evolução por exercício com carga máxima, 1RM estimado e recorde pessoal; lembretes locais de treino e aviso de backup atrasado; vibração/som no descanso e tela ligada; APK de release só ARM; CI, lint e dependências em dia |

## Limitações conhecidas

- **Somente Android.** Não há versões para iOS, web ou desktop.
- **Instalação manual por APK.** Não há publicação na Play Store; a
  atualização depende de existir uma release publicada no GitHub.
- **Sem sincronização própria em tempo real.** A portabilidade é por
  arquivo `.gfk` (manual ou automática via pasta SAF/Drive).
- **Perda total sem backup.** Desinstalar o app (ou limpar seus dados)
  sem um `.gfk` apaga treinos e métricas; a senha do backup manual
  esquecida torna o arquivo ilegível — não existe recuperação.
- **Provedores SAF variam.** Alguns seletores/pastas não aceitam
  criação de documentos pelo app; o backup automático registra a
  falha na tela em vez de fingir sucesso.
- **O agendamento pode atrasar.** O WorkManager segue as otimizações
  de bateria do aparelho; “todo dia” significa uma janela diária, não
  um horário exato.

## Perguntas frequentes

**O GymFiik precisa de conta ou internet para treinar?**
Não. Conta não existe e o uso normal (fichas, sessões, métricas) é
100% local. A internet só entra na verificação/download de
atualizações — e pode ser desligada em Configurações.

**Meus dados de treino são enviados para algum servidor?**
Não. Treinos, medidas, fotos e preferências ficam no aparelho. As
únicas comunicações são: a consulta/baixa da atualização no GitHub e,
se você ativar, a escrita do arquivo de backup na pasta que você
escolheu (a sincronização dela é do provedor, ex.: Google Drive).

**Esqueci a senha do backup. Consigo recuperar?**
Não. No backup manual a senha nunca é salva — sem ela, o arquivo não
abre, por desenho. Para o backup automático, a senha fica cifrada no
cofre deste aparelho; se você removê-la em Configurações, o app
desliga o automático e pede uma nova senha para reativar.

**Posso mudar nome, idade ou sexo depois?**
Sim: **Configurações → Perfil → Nome, idade e sexo**. O sexo muda a
figura exibida em Evolução → Métricas corporais.

**Como mudo a cor ou volto para o tema claro?**
**Configurações → Aparência:** tema (Claro/Escuro/Dispositivo) e cor
do app. O padrão é tema claro com cor grafite.

**Atualizar pelo app instala sozinho?**
Não. O app baixa e confere o APK, mas quem instala é o instalador do
Android, sempre com a sua confirmação na tela dele.

## Contribuição

Issues e sugestões são bem-vindas no repositório do GitHub. Antes de
abrir um PR, rode ao menos:

```bash
./gradlew :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
```

Prefira commits pequenos e focados (uma alteração por commit), no
padrão `<tipo>: <descrição>` (`feat`, `fix`, `chore`, `docs`, `test`).

## Licença

Este projeto está licenciado sob a **GNU General Public License v3.0
(GPLv3)** — veja o arquivo [LICENSE](LICENSE). Materiais de terceiros
vendorizados (ícones, fontes) seguem suas licenças próprias,
documentadas em `app/src/main/assets/licenses/` e
`app/src/main/assets/fonts/` quando aplicável.

---

GymFiik — seus treinos, no seu aparelho.

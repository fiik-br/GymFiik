# GymFiik 0.1.3 — organização, exclusões, descanso e privacidade

Data: 2026-11-30
Status: desenho aprovado pelo usuário

## Objetivo

Entregar a versão `0.1.3` (`versionCode 4`) com:

1. ordem manual das fichas ativas;
2. exclusão de exercícios personalizados;
3. botão explícito para excluir séries do treino em andamento;
4. interface de contagem de séries mais clara, no formato de cartões escolhido pelo usuário;
5. opções para bloquear captura de tela e bloquear o app ao entrar, ambas desativadas por padrão.

O timer de descanso e o botão **Pular** já existem na 0.1.2: a versão mantém a regra atual e melhora apenas a apresentação. O app permanece pessoal, offline e sem `INTERNET`.

## Decisões aprovadas

- A ordem manual vale somente para fichas ativas.
- Exercícios personalizados sem histórico são excluídos de verdade; com histórico são desativados e mantêm o nome nos treinos antigos.
- O botão de excluir série vale somente para a sessão em andamento.
- Quando a ficha não define descanso, nenhum timer aparece; não haverá valor padrão.
- A interface de séries usa um cartão por série, com número, reps/carga e botão **Excluir**.
- As duas opções de privacidade começam desativadas e passam a valer na próxima abertura.
- A entrega usa um plano com seis pacotes e uma única release 0.1.3.

## 1. Ordem manual das fichas

### Migração Room v5→v6

- `workout_templates` recebe `sortOrder: Int`.
- A migração preenche `sortOrder` com a ordem alfabética atual, usando índices contínuos a partir de zero.
- Fichas ativas e arquivadas recebem valores, mas apenas as ativas são reordenáveis na interface.
- Consultas passam a ordenar por `sortOrder`, com `name` como desempate estável.
- Novas fichas recebem `sortOrder = maxAtual + 1`.

### Persistência e UI

- `WorkoutTemplate` ganha `sortOrder`, mapeado entre entidade e domínio.
- `WorkoutRepository.reorderTemplates(orderedIds: List<Long>)` roda em uma transação e reescreve apenas as posições das fichas ativas informadas.
- A lista de fichas ativas ganha uma alça de arrastar usando gestos do Compose, sem biblioteca nova.
- A alça é distinta do toque na linha, que continua abrindo o formulário.
- Ao soltar, a nova ordem é salva e a lista reage pelo Flow.
- A lista de arquivadas mantém ordem por `sortOrder` e nome, sem controle de arraste.

### Backup

- `WorkoutTemplate` no `.gfk` ganha `sortOrder` opcional.
- Backups antigos, sem o campo, são normalizados na restauração pela ordem alfabética, sem duplicar fichas.
- O contêiner `GFK1`, a criptografia e o teto de 32 MiB permanecem.

## 2. Exclusão de exercícios personalizados

### Identificação

- A migração v6 acrescenta `custom: Boolean` à tabela `exercises`.
- Exercícios cujos nomes pertencem ao catálogo seed são marcados como não personalizados; os demais são marcados como personalizados.
- Exercícios criados pelo seletor personalizado são salvos com `custom = true`.
- O campo viaja no backup como propriedade opcional; backups antigos são normalizados pelo nome em relação ao catálogo seed.

### Fluxo

- O catálogo oferece **Excluir** somente para exercícios personalizados ativos.
- Antes de excluir, o app verifica se existe alguma sessão que referencia o exercício.
- **Sem uso:** exclusão física da linha e da foto local gerenciada, dentro de uma transação; a remoção falha em vez de apagar parcialmente.
- **Com uso:** desativação (`active = false`) com mensagem explicando que o exercício sai do catálogo, mas o nome e as séries antigas permanecem no histórico.
- Nenhum exercício seed recebe ação de exclusão física.

## 3. Treino, descanso e exclusão de série

### Descanso

- O comportamento atual é mantido: após registrar uma série, o timer usa o alvo de descanso daquela linha da ficha.
- Sem alvo positivo, nenhuma barra aparece; o app não inventa um tempo padrão.
- Ao chegar a zero, a barra mostra **Descanso concluído** até a próxima série ou **Pular**.
- A apresentação ganha destaque maior para o contador, progresso linear claro e botão **Pular** sempre visível.

### Cartões de série

- Cada série registrada aparece em um cartão próprio com número sequencial, reps, carga, RPE e observações quando existirem.
- O formulário de nova série fica no cartão da próxima série, com ação **Registrar série** em destaque.
- Cartões antigos são compactos; o atual recebe destaque por cor e espessura, sem gradiente novo ou sombra pesada.

### Excluir série

- Cada cartão de série concluída na sessão ativa oferece **Excluir**.
- A ação abre confirmação curta para evitar toque acidental.
- Após confirmar, a série é removida do banco e da lista, o número das demais é renumerado na apresentação e os pontos/ranking são recalculados pelo fluxo existente.
- Se a série removida era a referência de “último peso”, o preenchimento da próxima série passa a usar a mais recente restante.
- Treinos concluídos não são alterados.

## 4. Configurações de privacidade

### Preferências

`SettingsRepository` passa a expor:

- `blockScreenCapture: Flow<Boolean>`, chave `block_screen_capture`, padrão `false`;
- `blockOnLaunch: Flow<Boolean>`, chave `block_on_launch`, padrão `false`.

### Aplicação

- `SettingsScreen` ganha a seção **Privacidade** com duas chaves (switches) e descrição curta do efeito de cada uma.
- `MainActivity` lê `blockScreenCapture` antes de montar a janela e aplica `FLAG_SECURE` somente quando a preferência estiver ligada.
- O bloqueio biométrico é ativado somente quando `blockOnLaunch` estiver ligado **e** o aparelho tiver tela de bloqueio segura.
- As preferências são salvas na hora, mas os efeitos valem na próxima abertura do app, conforme decisão do usuário.
- Desativar as opções restabelece captura de tela e acesso sem biometria no aparelho já desbloqueado; `SECURITY.md` documenta esse risco.

## 5. Versão e notas

`versionCode = 4` e `versionName = "0.1.3"`.

Quatro notas exibidas uma vez após a atualização:

- “Arraste suas fichas ativas para escolher a ordem.”
- “Exclua exercícios personalizados e séries registradas por engano.”
- “Veja cada série em um cartão e acompanhe o descanso com mais clareza.”
- “Escolha nas configurações se quer bloquear print e entrada no app.”

## 6. Pacotes e verificação

Pacotes planejados, cada um com commit próprio e usuário `fiik-br`:

1. versão e notas;
2. migração v6, ordem das fichas e backup;
3. exercícios personalizados;
4. treino, cartões de série e descanso;
5. configurações de privacidade;
6. validação final e release.

### Testes unitários

- ordem persistida e renumerada;
- normalização de backup sem `sortOrder` e sem `custom`;
- exclusão de exercício livre versus usado;
- renumeração de séries e recálculo de ranking após remoção;
- decisão das novidades da 0.1.3;
- padrão `false` das duas preferências.

### Testes instrumentados

- migração real v5→v6 com fichas e exercícios antigos;
- restauração de backup antigo;
- reordenação sobrevivendo a reabertura;
- exclusão de exercício sem uso e desativação com uso;
- remoção de série em sessão ativa;
- persistência das preferências;
- novidades exibidas uma única vez.

### Smoke test

Atualizar da 0.1.2 sem apagar dados, verificar ordem, exclusões, cartões, descanso e configurações. Fazer instalação limpa e confirmar ausência de diálogo e de fichas seed.

### Entrega

- testes JVM e instrumentados verdes;
- `lintRelease` sem erros;
- release R8 assinado com chave privada existente;
- ausência da permissão `INTERNET`;
- keystore, credenciais e `mapping.txt` fora do Git;
- APK em Downloads com SHA-256 e documento de verificação.

## Fora de escopo

- reordenação de fichas arquivadas;
- timer padrão quando a ficha não define descanso;
- exclusão de séries de treinos concluídos;
- exclusão física de exercícios usados em histórico;
- aplicação imediata das opções de privacidade;
- novas dependências, biblioteca de drag-and-drop ou biblioteca de imagens.

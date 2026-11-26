# GymFiik 0.1.1 — novidades, fichas, métricas e ranking

Data: 2026-11-26
Status: desenho aprovado pelo usuário

## Objetivo

Entregar a versão `0.1.1` (`versionCode 2`) com cinco mudanças coesas:

1. apresentar as novidades uma vez após cada atualização;
2. permitir excluir uma ficha sem apagar o histórico de treinos;
3. mostrar a evolução de todas as medidas corporais em gráfico;
4. introduzir um ranking pessoal beta baseado no histórico;
5. refinar copy, interface e consumo de desenho sem trocar a identidade do app.

O app continua pessoal e 100% offline. Não haverá backend, permissão `INTERNET`, nova dependência de gráficos, contas ou ranking online.

## Decisões de produto

- A exclusão da ficha preserva sessões, exercícios, séries, cargas e repetições.
- O gráfico oferece todas as medidas que já tenham pelo menos um valor registrado.
- O ranking tem 25 níveis: Bronze I–V, Prata I–V, Ouro I–V, Platina I–V e Diamante I–V.
- Todo o histórico existente conta para o ranking desde a primeira abertura da 0.1.1.
- A pontuação é derivada das séries; não há contador incremental que possa duplicar pontos.
- A migração local Room v3→v4 foi aprovada para preservar o nome da ficha no histórico.
- O backup mantém o contêiner `GFK1`, a criptografia e o limite de 32 MiB.
- O fundo lava permanece como identidade visual, mas deixa de ser animado continuamente.

## 1. Novidades da versão

### Conteúdo

As notas são declaradas no código junto à versão correspondente. Não vêm de rede nem de arquivo remoto. Para a 0.1.1, a copy usa linguagem de produto, sem termos como Room, R8 ou DataStore:

- “Exclua uma ficha sem perder os treinos já registrados.”
- “Acompanhe peso, gordura corporal e medidas em gráficos.”
- “Seus treinos agora somam pontos no novo ranking beta.”
- “Interface mais leve, com menos animação em segundo plano.”

### Exibição

Um diálogo intitulado **“O que mudou na 0.1.1”** aparece somente depois que:

- o bloqueio biométrico, quando existente, foi liberado;
- o banco abriu com sucesso;
- a interface principal está pronta.

Regras:

- atualização: exibir quando `BuildConfig.VERSION_CODE` for maior que a última versão vista;
- instalação limpa: gravar a versão atual sem exibir o diálogo;
- botão **“Entendi”**: grava a versão e fecha;
- voltar ou tocar fora: fecha sem gravar; a nota pode aparecer na próxima abertura;
- falha ao gravar: não impede o uso; a próxima abertura tenta novamente;
- uma mesma versão nunca volta a aparecer depois de confirmada.

A preferência `last_seen_release_notes_version` fica no DataStore já existente. Não se usa `versionName` para comparação.

## 2. Exclusão de ficha com histórico preservado

### Migração Room v3→v4

`workout_sessions` recebe a coluna anulável `templateName TEXT`.

Na migração:

- sessões ligadas a uma ficha recebem o nome atual dessa ficha;
- sessões livres continuam com `templateName` nulo;
- ids, datas, notas, exercícios e séries não mudam;
- as foreign keys existentes continuam `NO_ACTION`.

Novas sessões criadas a partir de uma ficha gravam o nome dela no momento do início. Assim, renomear ou excluir a ficha depois não reescreve o passado.

### Fluxo de exclusão

Fichas ativas e arquivadas oferecem **“Excluir”** no menu de ações. O diálogo informa que:

- a ficha será removida definitivamente;
- os treinos já registrados serão mantidos;
- a ação não pode ser desfeita.

A confirmação executa uma única transação:

1. verificar se a ficha existe;
2. bloquear a operação se uma sessão em andamento usar a ficha;
3. definir `templateId = NULL` nas sessões concluídas ligadas a ela;
4. apagar as linhas da ficha;
5. apagar a ficha.

O histórico usa `templateName` como título da sessão. Sessões livres preservam os rótulos já existentes: “Treino livre” nas listagens e “Treino” como fallback do detalhe. O nome da ficha excluída permanece disponível mesmo sem a linha original em `workout_templates`.

Se houver treino em andamento, a mensagem será: **“Finalize o treino em andamento antes de excluir esta ficha.”** Falhas de banco aparecem em snackbar e a transação garante que não ocorra exclusão parcial.

### Backup

O JSON dentro do `GFK1` passa a aceitar o campo opcional `templateName` em cada sessão.

- backups novos exportam o campo;
- backups antigos, sem o campo, continuam válidos;
- na restauração antiga, o nome é resolvido pela ficha incluída no próprio backup quando houver referência;
- sessões livres ou referências inexistentes recebem título genérico, sem inventar um nome;
- o campo segue os mesmos limites de texto de uma ficha e a validação estrita já existente.

Não haverá mudança no magic header, no esquema de senha, na criptografia ou no limite de 32 MiB.

## 3. Gráfico de evolução corporal

Um painel fica imediatamente acima de **“Histórico”** na aba Métricas.

### Medidas

O seletor pode conter:

- peso (kg);
- gordura corporal (%);
- peito, cintura e quadril (cm);
- braço esquerdo e direito (cm);
- coxa esquerda e direita (cm).

Uma medida só aparece no seletor se houver pelo menos um valor não nulo no histórico. A seleção inicial segue esta prioridade: peso, gordura corporal e então a primeira medida disponível. A seleção é estado da tela; não precisa de persistência.

### Pontos e apresentação

- registros com valor nulo para a medida selecionada são ignorados;
- pontos são ordenados por `date` e depois por `id`, do mais antigo ao mais recente;
- registros do mesmo dia permanecem distintos;
- um ponto mostra um marcador e a orientação para registrar outra medição;
- dois ou mais pontos formam uma linha;
- série constante não causa divisão por zero;
- o painel mostra unidade, valor atual, datas inicial/final e diferença entre o primeiro e o último valor;
- a diferença usa sinal e formatação pt-BR, sem interpretar aumento ou redução como algo necessariamente bom.

O desenho usa Canvas próprio e a mesma linguagem visual dos gráficos já existentes. O conteúdo acessível resume medida, valor atual e variação; a cor não é a única forma de identificar a série.

Se não houver nenhuma métrica, o painel do gráfico não duplica o estado vazio já existente.

## 4. Ranking pessoal beta

### Pontuação

Somente séries de sessões concluídas entram no cálculo. Para cada série com carga e repetições válidas:

```text
volume = weightKg × reps
bonus = 1 + min(reps, 20) / 100
pontosDaSerie = volume × bonus
```

- o bônus é de 1% por repetição, limitado a 20%;
- os pontos são somados sem arredondamento por série;
- o total exibido é arredondado apenas depois da soma;
- séries com 0 kg não pontuam, pois o app não registra o peso corporal necessário para convertê-las em carga;
- sessões em andamento não pontuam até serem concluídas;
- alterações ou restaurações do histórico recalculam o rank, podendo aumentá-lo ou reduzi-lo.

A leitura usa agregação SQL sobre as séries concluídas. Não há tabela de pontos, evento de gamificação ou escrita em DataStore a cada série.

### Níveis

Os níveis são indexados de 0 a 24:

```text
0: Bronze I
1: Bronze II
...
24: Diamante V
```

O limiar do nível 0 é zero. Para os demais:

```text
limiar(n) = round(2000 × 1,35^(n - 1))
```

Cada divisão exige 35% mais pontos que a anterior. O rank atual é o maior nível cujo limiar não supera a pontuação total. O progresso até o próximo nível é calculado entre os dois limiares; Diamante V não mostra próximo nível.

Os limiares e o cálculo ficam em funções puras de domínio, permitidos testes exatos nas fronteiras.

### Interface

A aba **Eu** recebe um card discreto com:

- selo **Beta**;
- rank atual;
- total de pontos;
- barra de progresso e pontos restantes para o próximo nível;
- ação **“Como funciona”**, explicando carga, repetições e bônus em texto curto.

A tela informa que o ranking é uma progressão de uso do app, não uma avaliação de força física. Não há medalhas gigantes, brilho neon, celebração automática ou competição com outras pessoas.

## 5. Refino visual, copy e código

### Interface

- preservar tema escuro, cor de destaque configurável, painéis e navegação inferior;
- remover o gradiente ciano/verde do card principal de Treinos;
- padronizar o card principal com superfície plana e cantos de 12 dp;
- manter espaçamento e tipografia existentes, sem criar um segundo design system;
- transformar o fundo lava em textura estática renderizada uma vez por tamanho/cor;
- reutilizar o bitmap de baixa resolução e descartar o loop de aproximadamente 12 fps;
- evitar sombras, gradientes e cantos novos que não tenham função visual clara.

### Copy

- o título principal da Home passa a ser **“Treinos”**;
- “Seu corpo em dados” passa a **“Métricas corporais”**;
- “Bora evoluir hoje?” é removida;
- a ausência de observação na ficha não mostra “Ficha pronta para iniciar”;
- as notas de desempenho descrevem a redução do trabalho de desenho, não uma promessa genérica de otimização total.

Não serão adicionados emojis decorativos ou dados pessoais fictícios.

### Código

A limpeza acompanha os arquivos necessários para esta versão:

- remover comentários de tarefas e comentários que repetem a linha seguinte;
- preservar comentários sobre criptografia, migração, integridade e outras decisões não óbvias;
- eliminar o wrapper `MetricsTabScreen` e navegar diretamente para `BodyMetricsScreen`;
- remover imports e código morto encontrados;
- compartilhar a lógica comum dos gráficos quando isso reduzir duplicação real;
- manter erros visíveis ao usuário e entradas de formulário preservadas;
- não renomear módulos nem reescrever fluxos estáveis apenas para ampliar o diff.

## 6. Testes e verificação

### Unitários

- cálculo da pontuação com 1, 10, 20 e mais de 20 repetições;
- exclusão de carga zero e arredondamento somente no total;
- limiares e fronteiras dos 25 níveis, incluindo Diamante V;
- progresso entre níveis e ausência de próximo nível no máximo;
- escolha entre instalação limpa, atualização e versão já vista;
- extração, ordenação e diferença de todas as medidas;
- séries constantes, pontos nulos, um único ponto e registros no mesmo dia;
- serialização antiga e nova de `templateName`.

### Instrumentados

- migração real v3→v4 preservando dados;
- exclusão de ficha usada mantendo sessão e séries;
- bloqueio com treino em andamento;
- restauração de backup antigo e novo;
- ranking calculado uma única vez a partir das mesmas séries;
- novidades exibidas uma única vez após confirmação;
- instalação limpa sem diálogo de atualização e sem fichas de exemplo.

### No aparelho/emulador

1. Instalar 0.1.1 sobre 0.1.0, sem desinstalar, com dados existentes.
2. Confirmar migração, histórico e diálogo de atualização.
3. Reabrir e confirmar que o diálogo não reaparece.
4. Excluir ficha e verificar o histórico.
5. Conferir gráfico, ranking, backup, GitHub e navegação.
6. Fazer instalação limpa e confirmar ausência de notas de atualização e fichas seed.

### Build de entrega

- testes JVM e instrumentados verdes;
- `lintRelease` sem erros;
- release R8 assinado com a chave privada já existente;
- ausência da permissão `INTERNET`;
- keystore, credenciais e `mapping.txt` fora do Git;
- APK copiado para Downloads com SHA-256 informado;
- cada alteração concluída em commit próprio com o usuário `fiik-br` e enviada ao `origin/main`.

## Fora de escopo

- ranking online, amigos, compartilhamento social ou backend;
- conversão de exercícios com peso corporal em pontos;
- alteração manual de pontos ou limiares pelo usuário;
- exclusão do histórico junto com a ficha;
- nova biblioteca de gráficos;
- reescrita arquitetural ampla ou redesign de fluxos não relacionados.

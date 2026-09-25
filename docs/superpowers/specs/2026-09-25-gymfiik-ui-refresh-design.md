# GymFiik UI Refresh — Design

Data: 2026-09-25

## Objetivo

Melhorar bastante a UI atual do GymFiik para remover o aspecto genérico e criar uma identidade visual própria, profissional e moderna.

A navegação principal passa a ter 3 áreas fixas, inspiradas em apps sociais:

- **Treinos**
- **Métricas**
- **Eu**

O nome da terceira aba deve permanecer **Eu**.

## Direção visual

Referência aprovada pelo usuário: UI dark premium, limpa e profissional, com aparência de produto de fitness/fintech moderno.

Características principais:

- fundo escuro em azul profundo/preto;
- cards grandes, arredondados e com aparência translúcida/vidro fosco;
- uso de gradientes suaves em azul/ciano;
- hierarquia forte com títulos grandes;
- componentes compactos, mas com bom respiro;
- visual inspirado nas referências enviadas pelo usuário, sem copiar assets;
- nada de Material 3 cru com aparência padrão.

## Escopo desta etapa

Esta etapa é principalmente visual/navegacional. Ela deve:

- criar um design system inicial do GymFiik;
- introduzir navegação inferior com 3 abas;
- redesenhar as telas existentes sem quebrar funcionalidades atuais;
- manter persistência local, Room, repositories e regras atuais;
- manter fotos de exercício, fichas, sessões, histórico e métricas funcionando;
- melhorar estados vazios, consistência e hierarquia visual;
- preparar terreno visual para funcionalidades futuras.

Fora de escopo nesta etapa:

- login;
- backend/nuvem;
- novas funcionalidades grandes;
- conquistas complexas;
- gráficos avançados;
- timer avançado;
- compartilhamento social.

## Estrutura de navegação

### Abas principais

**Treinos**
- Abre como experiência principal do app.
- Contém o painel “Hoje”.
- Resume treino em andamento, último treino, fichas ativas e atalhos úteis.
- A partir da aba, o usuário acessa:
  - fichas;
  - exercícios;
  - histórico;
  - sessão de treino.

**Métricas**
- Área focada em corpo e evolução.
- Lista registros corporais.
- Permite adicionar novo registro.
- Mostra resumo visual da última medição.
- Deixa espaço para melhorias futuras como gráficos e comparações.

**Eu**
- Perfil simples + resumo de progresso.
- Mostra informações básicas locais do usuário.
- Mostra resumo de consistência/treinos/métricas recentes.
- Pode concentrar preferências e informações do app depois.

### Fluxos secundários
Formulários e detalhes continuam navegáveis a partir das abas principais, mas não devem competir com a bottom bar. Telas de edição/registro podem abrir como fluxos secundários com foco total no conteúdo.

## Arquitetura visual

Criar uma camada de UI compartilhada, sem acoplar regra de negócio a componentes visuais.

Proposta de estrutura:

```text
ui/
  components/
    GymFiikBackground.kt
    GymFiikBottomBar.kt
    GymFiikCard.kt
    GymFiikEmptyState.kt
    GymFiikSectionHeader.kt
    GymFiikTopBar.kt
  navigation/
    AppNavHost.kt
    AppDestinations.kt
  theme/
    Color.kt
    Theme.kt
    Type.kt
```

Regras:

- telas usam componentes compartilhados;
- ViewModels/repositories ficam intactos na medida do possível;
- componentes visuais não acessam banco diretamente;
- mudanças visuais não alteram contratos de dados.

## Direção por área

### 1. Treinos

A aba **Treinos** deve concentrar o que o usuário mais faz:

- saudação curta;
- card principal do treino atual ou call to action para iniciar;
- último treino;
- fichas ativas em cards bonitos;
- atalhos para exercícios e histórico.

Objetivo visual:
- parecer um painel diário, não uma simples lista.

### 2. Métricas

A aba **Métricas** deve passar sensação de acompanhamento corporal:

- resumo do peso mais recente;
- medidas recentes mais relevantes;
- histórico em lista;
- botão forte para registrar nova medida;
- visual preparado para receber gráficos depois.

Objetivo visual:
- painel de evolução corporal, não só formulário/lista.

### 3. Eu

A aba **Eu** deve parecer perfil/progresso, não configuração genérica.

Conteúdo inicial:

- cabeçalho do usuário;
- resumo de progresso;
- treinos registrados;
- métricas salvas;
- consistência recente;
- atalhos simples para preferências futuras.

Objetivo visual:
- sensação de área pessoal e de evolução.

## Componentes de UI

Componentes base a criar:

- background com tint/gradiente global;
- bottom bar customizada com 3 abas;
- cards translúcidos;
- cabeçalho consistente;
- seção com título/ação;
- estados vazios novos e com personalidade;
- botões primários com visual próprio;
- chips/pills de filtro e etiquetas.

## Acessibilidade e usabilidade

Apesar do visual forte, manter:

- contraste legível;
- alvos de toque adequados;
- textos claros;
- placeholders úteis;
- erros visíveis;
- suporte razoável a tamanhos de fonte;
- bottom bar fácil de identificar e usar.

## Erros e estados

Manter regra atual:

- nenhuma ação comum deve falhar em silêncio;
- erros devem preservar dados digitados sempre que possível.

Estados vazios principais devem parecer parte do produto, não telas mortas.

## Testes e validação

### Código
- rodar testes unitários existentes;
- adicionar ou ajustar testes simples quando houver lógica de estado/filtragem nova;
- garantir build de debug.

### Aparelho via ADB
Validar no aparelho físico:

- navegação por 3 abas;
- retorno entre telas internas;
- iniciar/continuar treino;
- abrir fichas/exercícios;
- abrir histórico;
- abrir métricas;
- abrir perfil;
- visual geral das telas em uso.

## Critério de pronto

Esta etapa estará pronta quando:

- a navegação principal tiver 3 abas fixas: Treinos, Métricas e Eu;
- a UI deixar de parecer Material 3 genérica;
- o app tiver identidade visual própria, ligada às referências aprovadas;
- as funcionalidades atuais continuarem funcionando;
- o app rodar no dispositivo físico sem regressões visuais ou navegacionais graves.

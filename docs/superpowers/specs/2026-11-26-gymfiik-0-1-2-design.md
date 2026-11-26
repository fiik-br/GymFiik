# GymFiik 0.1.2 — perfil, catálogo e seletor de exercícios

Data: 2026-11-26
Status: desenho aprovado pelo usuário

## Objetivo

Entregar a versão `0.1.2` (`versionCode 3`) com:

1. perfil com foto e banner escolhidos pelo usuário;
2. engrenagem de configurações gerais na aba Eu;
3. mais grupos musculares e exercícios no catálogo;
4. criação de exercício personalizado pelo seletor;
5. melhoria do seletor com referências locais de execução.

O app continua pessoal e 100% offline. Não haverá backend, permissão `INTERNET`, biblioteca de crop ou nova dependência de produção.

## Decisões aprovadas

- Referências de exercícios usam foto ampliada e dica curta quando esses dados existirem; não haverá download de imagens ou vídeos.
- Foto e banner entram no backup `.gfk`.
- “Costas” vira “Dorsais”; não haverá dois filtros com significado sobreposto.
- As novas áreas são Lombar, Trapézio, Antebraço, Adutores, Abdutores e Panturrilha.
- A criação personalizada acontece dentro do próprio seletor, sem biblioteca nova.
- O backup permanece no contêiner `GFK1`, criptografado e limitado a 32 MiB.

## 1. Perfil e configurações

### Cabeçalho da aba Eu

Um novo cabeçalho fica acima do ranking e do gráfico de treinos:

- banner com 132 dp de altura;
- engrenagem no canto superior direito;
- avatar com 76 dp, parcialmente sobreposto à borda inferior do banner;
- placeholders discretos quando não houver imagem;
- descrições acessíveis para leitores de tela.

Não há nome de usuário fictício nem frases motivacionais. O restante da aba mantém ranking, gráfico, métricas e nota de armazenamento.

### Escolha de foto e banner

Tocar no avatar abre as ações **Escolher foto** e, quando houver imagem, **Remover foto**. O banner oferece as ações equivalentes.

- a origem é a galeria via Photo Picker;
- não há câmera nem editor de crop nesta versão;
- `ContentScale.Crop` controla apenas o enquadramento visual;
- erros de leitura/escrita preservam a imagem anterior e mostram mensagem;
- substituir uma imagem remove o arquivo antigo somente depois que a nova cópia foi gravada;
- remover uma imagem apaga a preferência e o arquivo gerenciado correspondente.

### Armazenamento local

`ProfileImageStore` gerencia apenas `filesDir/profile_images/`.

- avatar: lado máximo de 512 px;
- banner: lado máximo de 1600 px;
- saída JPEG otimizada, sem transparência artificial;
- decodificação, redimensionamento e IO fora da thread principal;
- caminhos absolutos persistidos no DataStore em `profile_photo_path` e `profile_banner_path`;
- leitura e remoção verificam contenção canônica no diretório gerenciado;
- imagens inválidas ou vazias não substituem o estado atual.

O DataStore guarda somente caminhos, nunca bytes de imagem.

### Configurações gerais

A engrenagem abre uma tela secundária com:

- **Cor do app:** o seletor de accent já existente;
- **Backup e restauração:** abre o fluxo `.gfk` já existente;
- **Sobre o GymFiik:** versão atual e link externo do GitHub.

Essas ações saem dos mini blocos da aba Eu, evitando duplicação. A tela fica preparada para futuras preferências sem criar opções vazias agora.

## 2. Backup do perfil

O JSON dentro do `GFK1` aceita um bloco opcional:

```json
"profile": {
  "photo": { "base64": "<jpeg>" },
  "banner": { "base64": "<jpeg>" }
}
```

Regras:

- backups antigos, sem `profile`, continuam válidos;
- cada imagem presente no backup é opcional individualmente;
- caminhos do aparelho antigo não são exportados;
- caminho preferido com arquivo ausente ou ilegível impede a exportação, evitando anunciar um backup incompleto como completo;
- o tamanho total do documento continua limitado a 32 MiB após a otimização;
- base64 é validado antes da escrita e os bytes são limitados pelo orçamento do backup.

Na restauração:

- um bloco `profile` presente substitui as imagens correspondentes por novas cópias internas;
- um campo ausente dentro de um bloco presente remove apenas aquela imagem;
- um bloco totalmente ausente em backup antigo preserva o perfil atual, pois o formato antigo não continha esses dados;
- preferências são atualizadas depois que os novos arquivos foram gravados com sucesso;
- arquivos antigos são removidos somente após a conclusão, e arquivos novos não referenciados são limpos em falha.

## 3. Taxonomia muscular e catálogo

### Grupos finais

A ordem usada pelo seletor e pelos filtros será:

1. Peito
2. Dorsais
3. Lombar
4. Ombro
5. Trapézio
6. Bíceps
7. Tríceps
8. Antebraço
9. Pernas
10. Glúteos
11. Adutores
12. Abdutores
13. Panturrilha
14. Core

### Migração Room v4→v5

- atualizar `primaryMuscleGroup` de `Costas` para `Dorsais` em todos os exercícios existentes;
- aplicar o catálogo ampliado de forma idempotente;
- não alterar fichas, sessões, métricas, ranking ou preferências;
- backups antigos com `Costas` são normalizados na restauração para não reintroduzir o rótulo antigo;
- o catálogo seed de debug/teste continua separado do release, que não recebe fichas de exemplo.

### Exercícios novos

Cada uma das seis novas áreas recebe seis exercícios iniciais, totalizando 36 novos itens. Cada item contém nome, grupo e equipamento; instruções curtas entram quando ajudam a execução e não repetem apenas o nome.

Os grupos antigos mantêm a cobertura mínima atual. Os testes de catálogo passam a validar as 14 áreas, o mínimo anterior para grupos antigos e seis itens para cada nova área.

## 4. Seletor de exercícios

O seletor continua permitindo múltipla seleção sem perder escolhas quando o filtro muda.

Cada linha contém:

- miniatura da foto ou inicial do exercício;
- nome;
- grupo muscular;
- checkbox;
- ícone de informação separado da área de seleção.

Outras mudanças:

- busca por nome com a normalização já usada no catálogo;
- contador no botão **Adicionar (N)**;
- ação fixa **Criar exercício personalizado**;
- busca sem resultado oferece **Criar “texto digitado”**;
- altura e espaçamento adequados para toque, sem cards aninhados ou gradientes novos.

## 5. Referências de execução

O ícone de informação abre um painel com:

- nome do exercício;
- grupo e equipamento;
- foto ampliada quando existir;
- instrução curta cadastrada em `notes`, quando existir.

Quando não houver foto, o painel usa um placeholder neutro. Quando não houver nota, mostra **“Nenhuma instrução cadastrada para este exercício.”** O app não inventa instruções nem busca conteúdo externo.

O painel não altera a seleção atual.

## 6. Criar exercício personalizado

O pequeno formulário dentro do seletor contém:

- nome, obrigatório;
- grupo muscular, obrigatório, escolhido entre os 14 grupos.

O nome digitado na busca é reaproveitado. Equipamento, observações e foto podem ser adicionados depois pelo formulário completo do catálogo, sem obrigar o usuário a preencher esses campos durante a montagem da ficha.

Antes de salvar:

- aplicar `validateExerciseInput` com o grupo selecionado;
- rejeitar duplicidade por nome usando normalização sem caixa e sem acento;
- mostrar erro no próprio formulário, preservando nome e grupo;
- gravar com `ExerciseRepository.saveExercise` fora da thread principal.

Após salvar:

- o novo exercício aparece no catálogo reativo;
- seu id entra na seleção atual;
- o formulário personalizado fecha e o seletor permanece aberto;
- confirmar **Adicionar (N)** inclui o novo exercício na ficha.

## 7. Versão e novidades

`versionCode = 3` e `versionName = "0.1.2"`.

As notas da versão usam copy curta e compreensível:

- “Escolha sua foto de perfil e o banner na aba Eu.”
- “Use novos grupos musculares e crie exercícios personalizados.”
- “Veja fotos e dicas de execução ao escolher exercícios.”
- “Acesse configurações, backup e informações do app pela engrenagem.”

O mecanismo existente continua exibindo as notas apenas na primeira abertura após atualização. Instalação limpa não mostra o diálogo.

## 8. Testes e verificação

### Unitários

- normalização de `Costas` para `Dorsais` e preservação dos demais grupos;
- duplicidade por nome com caixa, espaços e acentos;
- seleção do seletor mantida entre filtros e depois da criação;
- decisão das notas da 0.1.2;
- JSON com e sem `profile`, base64 inválido e compatibilidade com backups antigos;
- cálculo de dimensões das imagens e regras de contenção de caminhos.

### Instrumentados

- migração real v4→v5 com exercício antigo em `Costas`;
- catálogo ampliado idempotente, sem duplicar itens;
- cópia, leitura, substituição e remoção de avatar/banner;
- imagem inválida ou caminho fora do diretório gerenciado;
- exportação e restauração do perfil em `.gfk`;
- criação de exercício personalizado aparecendo no catálogo e na seleção;
- novidades persistindo após confirmação.

### Smoke test

Atualizar da 0.1.1 sem desinstalar e verificar:

- dados existentes preservados e `Costas` virando `Dorsais`;
- novidades exibidas uma única vez;
- escolha de foto e banner persistindo após reabrir;
- engrenagem abrindo cor do app, backup e informações;
- seletor, detalhes e criação personalizada pela busca;
- backup e restauração do perfil.

Fazer instalação limpa e confirmar ausência de diálogo, fichas seed e imagens padrão.

### Entrega

- testes JVM e instrumentados verdes;
- `lintRelease` sem erros;
- release R8 assinado com a chave privada existente;
- ausência da permissão `INTERNET`;
- keystore, credenciais e `mapping.txt` fora do Git;
- APK copiado para Downloads com SHA-256 informado;
- cada alteração concluída em commit próprio com o usuário `fiik-br` e enviada ao `origin/main`.

## Fora de escopo

- vídeos, GIFs ou referências baixadas da internet;
- biblioteca de crop ou editor de imagens;
- nome de usuário, biografia, conta ou perfil social;
- ranking online;
- nova biblioteca de UI ou imagens;
- divisão de Pernas em Quadríceps e Posterior de coxa nesta versão.

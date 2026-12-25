# Buzina de Bulbo · polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria Bulb Horn (`create_horns:bulb_horn`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

## Prévia implementada

Os cinco pontos estão na [NEW Buzina de Bulbo](../models/bulb_horn.md). Use os comandos abaixo para comparar na mesma parede. O primeiro entrega a original, à esquerda na foto. O segundo entrega a prévia, à direita. A prévia fica fora da aba criativa, sem receita, drop ou coleta pelo botão do meio.

```mcfunction
/give @s create_horns:bulb_horn
```

![Original à esquerda e NEW à direita](../../runs/new_bulb_horn-review/smooth01/pair.png)

### Segunda rodada · acabamento da corneta

O perfil de tubo reiniciava em cada barra do aro, formando listras no latão. Agora um único brilho curto percorre o topo. As laterais passam gradualmente para a sombra e a face interna mantém um tom mais escuro. O cobre segue a mesma direção da luz. A mudança preserva a geometria, a seleção e a colisão.

[Antes](../../runs/new_bulb_horn-review/polish01/detalhe2.png) · [Depois](../../runs/new_bulb_horn-review/smooth01/detalhe2.png) · [Galeria comparativa](../../runs/new_bulb_horn-review/smooth01/index.html) · [Vídeo atualizado](../../runs/new_bulb_horn-review/smooth01/ciclo.mp4)

### Primeira rodada

[Galeria da prévia](../../runs/new_bulb_horn-review/polish01/index.html) · [Vídeo de 10,25 s, sem áudio](../../runs/new_bulb_horn-review/polish01/ciclo.mp4) · [Seleção](../../runs/new_bulb_horn-review/polish01/selecao.png) · [Toque simultâneo](../../runs/new_bulb_horn-review/polish01/P6.png). Capturas locais em `runs/`, fora do Git.

- [x] **1. Silhueta.** Mantive a abertura e o degrau de 3 px. O [colar em cobre](../../runs/new_bulb_horn-review/polish01/esquerda.png) dá continuidade ao tubo e destaca a borda de latão.
- [x] **2. Junta.** O anel agora pertence à abraçadeira no bloco e na mão. Um encaixe interno de 2 × 2 px atravessa a junta. No [aperto](../../runs/new_bulb_horn-review/polish01/D11.png) e no [retorno](../../runs/new_bulb_horn-review/polish01/D15.png), a borracha deforma e o metal mantém sua altura. Sem mudança nos pivôs, na cadência, no áudio ou nas poses.
- [x] **3. Acabamento.** Realce fosco nas laterais da pera com sombra na borda inferior. O braço e a folga foram preservados. Conferidos [uma mão](../../runs/new_bulb_horn-review/polish01/H10.png) e [uso duplo](../../runs/new_bulb_horn-review/polish01/H40.png) em primeira pessoa.
- [x] **4. Sopro.** No bloco da prévia, dois POOF a 2 px da saída e duas partículas de ar na boca. O [aro está visível em A15](../../runs/new_bulb_horn-review/polish01/A15.png). A dispersão ainda pode encobrir parte da abertura por um instante, como em [B13](../../runs/new_bulb_horn-review/polish01/B13.png).
- [x] **5. Seleção e colisão.** O pedido de implementação incluiu a hitbox. A [forma da prévia](../../shared/src/main/java/com/radaeli/create_horns/registry/HornOutlines.java) reúne os 15 cubos externos. O 16º está inteiramente dentro da junta em repouso. A cavidade de 4 × 4 × 2 px fica aberta e o vão de 0,5 px sob a pera fica livre. A forma permanece estável durante o toque para evitar mudanças de contato com o jogador.

### Verificação da prévia

Build completo aprovado, 20 testes sem falha. Os [12 casos novos](../../targets/1.21.1/neoforge/src/test/java/com/radaeli/create_horns/content/BulbHornShapeTest.java) cobrem as seis orientações. Comparam o volume da seleção e da colisão com a união das três partes exportadas em repouso, verificam a profundidade de quatro acertos por direção e passam a mira por quatro vãos por direção.

No cliente com Flywheel, ambos os comandos entregaram o item correto e as duas buzinas tocaram juntas. Em cada direção, o servidor verificou 625 posições da caixa do jogador numa grade horizontal com passo de 1/16 de bloco. As 3.750 consultas de passagem concordaram com o contorno. A forma estática é exata em repouso. Durante a animação, a pera e a boca podem cruzar o contorno brevemente.

Com Flywheel desligado, repeti os testes de passagem e a captura do toque. O [perfil com a mira](../../runs/new_bulb_horn-review/polish01/fallback/perfil.png) mostra o contorno do braço, do tubo e da pera. A [vista sul](../../runs/new_bulb_horn-review/polish01/fallback/facing_south.png) desta sessão substitui a primeira, que ficou obstruída pelo painel. A iluminação das peças móveis varia entre renderizadores em ambas as versões.

Ainda faltam verificar o inventário aberto, a terceira pessoa, o jogador canhoto e a sincronização entre dois clientes. A prévia continua separada da original.

## Diagnóstico do original antes da implementação

**Recomendação** — preservar a silhueta e começar pela junta entre a pera e a abraçadeira. O aperto é legível, mas o anel de latão amassa com a borracha. Em seguida, afastar o sopro da boca para revelar o pulso da corneta.

### Comparação no jogo

Original `create_horns:bulb_horn`, Tier 1, versão 0.2.0 em `4b1545a`. Minecraft 1.21.1, NeoForge 21.1.236, Create 6.0.10, Java 21. Sessão local `diag01` em cópia descartável, montagem na parede voltada ao norte, meio-dia, 1440 × 960. Para reproduzir, use `/give @s create_horns:bulb_horn` e coloque na face norte de um bloco.

[Galeria local](../../runs/bulb_horn-review/diag01/index.html) · [Quatro toques em vídeo](../../runs/bulb_horn-review/diag01/ciclo.mp4) · [Ficha e prévia offline](../models/bulb_horn.md)

![Original em perspectiva](../../runs/bulb_horn-review/diag01/principal.png)

No [painel a quatro blocos](../../runs/bulb_horn-review/diag01/bancada.png), a manivela à esquerda permite comparar o braço e a alavanca analógica à direita mostra como uma pega escura se destaca da madeira. As três peças usam a mesma luz e FOV de 70°. O aro claro com fundo escuro identifica a saída de imediato. A pera quase some nessa vista frontal, principalmente pela oclusão da própria corneta. No [perfil](../../runs/bulb_horn-review/diag01/esquerda.png) ela volta a dominar a traseira. A crítica geral de excesso de modelagem do catálogo tem pouco peso aqui. O trecho mais carregado é a alternância de metais no pescoço.

## Propostas iniciais para o original

### 1. Silhueta e camadas · baixa

- Comparar uma opção com menos uma faixa dourada. Na [oblíqua](../../runs/bulb_horn-review/diag01/obliqua.png) e no [topo](../../runs/bulb_horn-review/diag01/topo.png), o colar de 3 px entre o tubo de 2 e o alargamento de 4 cria uma transição útil, mas intercala latão entre dois trechos curtos de cobre. Testar primeiro o colar em cobre, mantendo o degrau. Aceitar somente se a corneta continuar abrindo de forma clara nos dois perfis e o aro de 6 px permanecer o destaque na barra rápida. Preservar o vão sob o tubo e a abertura escura de 4 × 4.

### 2. Anel rígido e pera elástica · alta

- Separar o anel da deformação. Compare [repouso D7](../../runs/bulb_horn-review/diag01/D7.png), [aperto D11](../../runs/bulb_horn-review/diag01/D11.png) e [retorno D15](../../runs/bulb_horn-review/diag01/D15.png). O anel perde altura e avança sobre a abraçadeira. No retorno ultrapassa sua altura. Isso faz o metal parecer parte da borracha.
- O [gerador](../../blockbench/tools/build_horns.py) inclui `bulb_ring` no grupo móvel. Com o [animador](../../common/src/main/java/com/radaeli/create_horns/client/anim/BulbHornAnimator.java) em compressão nominal, a altura passa de 3 para 1,95 px e a face em Z 10 chega a 9,5, dentro da abraçadeira que termina em 10. A volta elástica também pode abrir uma fresta pelo recuo da face. Não confirmei luz atravessando a junta.
- Na prévia, prender o anel à abraçadeira no bloco e na pega. Dar ao pescoço de borracha uma pequena sobreposição interna para cobrir o retorno. Aceite em câmera fixa dos dois lados, com anel constante, sem fresta, cintilação ou borracha atravessando o suporte. Manter o aperto de três ticks, a volta elástica e o pulso da boca um tick depois do início.

### 3. Pera e acabamento · média

- Testar um realce fosco no ombro superior da pera. No [lado direito](../../runs/bulb_horn-review/diag01/direita.png) e no [encaixe traseiro](../../runs/bulb_horn-review/diag01/traseira.png), o corpo escuro quase se une ao braço de ferro. A folga em repouso é de 0,5 px entre o corpo e o braço. Preservar o suporte e testar um tom intermediário na textura antes de aumentar a folga. Aceite se o limite inferior da pera ficar legível em perfil e na [mão em repouso](../../runs/bulb_horn-review/diag01/contexto.png) ela continuar parecendo borracha, sem brilho de metal. Sem indício de UV quebrado nas vistas avaliadas.

### 4. Sopro e leitura do ataque · alta

- Testar a emissão um pouco à frente do aro, ao longo do eixo da saída. Em [A14](../../runs/bulb_horn-review/diag01/A14.png) a nuvem já cobre parte do aro, em [A16](../../runs/bulb_horn-review/diag01/A16.png) esconde quase toda a abertura e em [A21](../../runs/bulb_horn-review/diag01/A21.png) já se afastou. De perfil, D11 mostra bem o impulso. A sobreposição depende da vista e da dispersão.
- [HornParticles](../../shared/src/main/java/com/radaeli/create_horns/client/render/HornParticles.java) dispara no tick 1, com contagens base de três POOF e duas partículas de ar. Começar deslocando a origem dos POOF em 1–2 px, manter o início e conferir vários disparos. Se ainda cobrir a boca, testar dois POOF. Aceite quando o aro e a dilatação forem visíveis nas duas oblíquas durante o aperto e o jato continuar parecendo sair da boca.

### 5. Seleção após estabilizar a malha · média

- Aproximar o contorno dos volumes principais. A [seleção oblíqua](../../runs/bulb_horn-review/diag01/selecao.png) e a [frontal](../../runs/bulb_horn-review/diag01/contorno.png) mostram a caixa única de [HornDefinitions](../../shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java), de (5, 4, 2) a (11, 12, 16). Ela inclui 2 px de ar sob a boca e mantém a largura máxima no tubo estreito. Experimentar caixas para boca, tubo, pera e suporte, sem reproduzir cada degrau. Aceite com mira nas extremidades, na placa e nos vazios sob a boca nas seis orientações. Preservar a colisão atual e verificar a passagem separadamente.

## Limites do diagnóstico original

- O cliente de teste concluiu o showcase. A galeria contém os PNGs locais fora do Git. O vídeo reúne 127 quadros a 20 quadros/s, 6,35 s, sem som. As sequências A–D usam quatro disparos independentes por CLICK, sem sustentação. O estúdio usa FOV 38°. A parede limita a vista traseira direta.
- A barra rápida e a primeira pessoa em repouso aparecem no painel. O [renderizador](../../shared/src/main/java/com/radaeli/create_horns/client/render/HandheldHornItemRenderer.java) usa uma pega sem braço nem placa na mão. A ficha gerada menciona sino e alavanca por engano. Conferir o inventário aberto, toque em primeira e terceira pessoa, canhoto, duas mãos e segundo cliente na próxima rodada. As outras cinco direções foram conferidas apenas no cadastro. Faltam teste físico de colisão e renderizador alternativo.
- Áudio aprovado na checagem técnica do pipeline. OGG mono 44,1 kHz, 515 ms, −15,5 LUFS, pico verdadeiro −2,1 dBTP. Toque de 10 ticks na nota média, alcance de 28 blocos. O [ciclo de mão](../../shared/src/main/java/com/radaeli/create_horns/server/BulbHornCycle.java) prevê 12 ticks com uma buzina e alternância a cada 6 com duas no padrão. Sem avaliação auditiva em jogo. Preservar áudio, notas, cadência e poses.
- A sessão `diag01` registrou apenas a original. As decisões e os resultados da comparação posterior estão no início do relatório.

## Reflexos no latão da prévia

O latão da prévia estava sem brilho na [cena compare](../../runs/brass-flat-diag/prancha_02_bulb_horn.jpg). O acabamento testado na Coiled Brass Bugle e na 5-Chime Train Horn chegou a esta horn.

Um reflexo atravessa a peça de latão entre os trechos de cobre e chega ao lábio, com o tom mais claro na abertura e no piso interno da boca. A ponteira junto à borracha recebeu o mesmo acabamento.

Os pixels de latão do tom 4,5 para cima passaram de 0% para 7,9% (14,9% na original). O contraste médio por face foi de 0,52 para 1,13 (2,20 na original).

[Antes e depois na cena compare](../../runs/brass-final/antes_depois_02_bulb_horn.jpg) · [Prancha offline](../models/previews/bulb_horn.png) · [Ficha atualizada](../models/bulb_horn.md). A geometria e os movimentos permanecem iguais.

As capturas usam o cliente com Flywheel, só com o Create, ao meio-dia e sem shader. A aparência com shader e o renderizador alternativo estão pendentes.

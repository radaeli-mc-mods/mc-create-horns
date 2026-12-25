# Buzina Ferroviária 5-Chimes · polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria 5-Chime Train Horn (`create_horns:diesel_train_horn`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

## Comparação em jogo · 0.3.0-beta.1

[Original](../../runs/diesel_train_horn-review/diag02/index.html) · [Prévia](../../runs/new_diesel_train_horn-review/pair01/principal.png) · [Galeria](../../runs/new_diesel_train_horn-review/pair01/index.html) · [Ciclo](../../runs/new_diesel_train_horn-review/pair01/ciclo.mp4) · [Inventário](../../runs/new_diesel_train_horn-review/pair01/inventario.png)

As três saídas dianteiras mantêm o fundo escuro e os cotovelos superiores indicam a direção das outras duas. A parede de quartzo limita a visão direta das bocas traseiras. A tomada `pair01` precede o ajuste final dos pés em 0,25 px. O [ciclo final](../../runs/new_diesel_train_horn-review/pairFallback/ciclo.mp4) e o [perfil durante o recuo](../../runs/new_diesel_train_horn-review/pairFallback/A23.png) já usam os pés corrigidos. A margem de contato foi medida pelo teste do animador.

Na [bancada a quatro blocos](../../runs/new_diesel_train_horn-review/pair01/bancada.png), a Brass Casing e a Mechanical Pump do Create enquadram a original à esquerda e a NEW à direita. O cliente entregou os dois itens por comando. A [mira em repouso](../../runs/new_diesel_train_horn-review/pair01/selecao.png) e a [mira durante o toque](../../runs/new_diesel_train_horn-review/pair01/mira_toque.png) identificaram a NEW.

Em `pair01`, com Flywheel ativo, o primeiro ciclo acompanha a [prévia sozinha](../../runs/new_diesel_train_horn-review/pair01/A23.png). No segundo, compare o [repouso](../../runs/new_diesel_train_horn-review/pair01/B3.png), o [toque simultâneo](../../runs/new_diesel_train_horn-review/pair01/B23.png) e a [volta](../../runs/new_diesel_train_horn-review/pair01/B116.png). Cada ciclo tem 120 quadros, com acionamento no quadro 8 e soltura no 55. As capturas locais usam 1440 × 960, luz de meio-dia e campo de visão de 38° no estúdio e 70° na bancada. O vídeo é mudo, amostrado a 20 quadros por segundo. A colisão foi comparada por geometria, sem caminhada manual nesta sessão.

[Sem Flywheel em repouso](../../runs/new_diesel_train_horn-review/pairFallback/B3.png) · [Toque](../../runs/new_diesel_train_horn-review/pairFallback/B24.png) · [Retorno](../../runs/new_diesel_train_horn-review/pairFallback/B112.png)

## Diagnóstico da original

**Três bocas apontam para a frente e duas para trás.** No vídeo é fácil contar as três frontais em repouso. Os dois cotovelos superiores explicam a segunda fileira. O acabamento deve tornar a direção de cada boca mais clara.

[Vista e ângulos offline](../models/previews/diesel_train_horn.png) · [Toque no jogo, arquivo local](../../videos/public/clips/t3_diesel_train_horn.mp4) · [Ficha](../models/diesel_train_horn.md) · [Matriz](matriz.md)

## Original e comparação

Revisão do original em `495ba6d`, mod 0.3.0-beta.1, Minecraft 1.21.1, NeoForge 21.1.236, Create 6.0.10 e Java 21. Montar na parede em suporte estreito na altura da placa, com a saída tripla para norte. Repetir em painel cheio para conhecer a oclusão traseira. A Steam Whistle pequena separa a borda larga do trecho liso do tubo. A Mechanical Pump concentra o metal de ligação nos extremos. Aqui cada saída precisa resolver isso em apenas 4 px de largura.

```mcfunction
/give @s create_horns:diesel_train_horn
```

## 1 · Reduzir as faixas nas raízes · média

Na vista de cima offline há cinco cintas de latão entre o ferro das raízes e o dos alargamentos. Nas peças [4](../../shared/src/main/resources/assets/create_horns/models/block/diesel_train_horn/chime_4.json) e [5](../../shared/src/main/resources/assets/create_horns/models/block/diesel_train_horn/chime_5.json), cinta e alargamento têm a mesma seção de 3 × 3 px e se tocam. Em 0,5 s do clipe, as listras douradas da fileira superior se parecem com a borda de mais uma saída. A repetição funcional de cinco instrumentos justifica o número de tubos.

- [x] Unificar a seção de 3 × 3 px das duas traseiras em ferro ou reduzir o contraste da cinta. Nas frontais, preservar o encontro com o coletor e concentrar o latão nas bocas. Manter o desnível dos cotovelos e os diferentes comprimentos.
- **Aceite** — no perfil, identificar o sentido de cada fileira pela expansão. No topo e no ícone, distinguir três prolongamentos à frente e dois atrás.

## 2 · Dar profundidade às cinco saídas · alta

Na vista frontal ortográfica há um intervalo de 1 px entre vizinhas. Cada aro tem 1 px e deixa apenas 2 × 2 px para a cavidade. A perspectiva do clipe, perto de 3,5 s, mostra as paredes internas tão claras quanto o latão externo junto aos jatos brancos.

- [x] Escurecer piso e paredes internas, manter o fundo escuro e levar um único brilho curto pelo alto de cada aro. Aplicar também nas bocas voltadas para sul. Reduzir a competição dos rebites do coletor.
- **Aceite** — em repouso a quatro blocos, contar três cavidades pela frente e duas pela traseira acessível. Conferir a separação pelo espaço entre aros em ambas as vistas.

## 3 · Conferir o recuo sobre o apoio · alta

A [flange do coletor](../../shared/src/main/resources/assets/create_horns/models/block/diesel_train_horn/manifold.json) assenta em Y 5, Z 9–11. O suporte fixo cobre Z 8–15. Mesmo com o recuo nominal de 1,5 px, a flange continua sobre ele. Já a boca 4 parte de Z 14 e pode chegar perto da parede em Z 16. A tomada do catálogo mostra as saídas frontais ativas em 1,5 s e o fim da emissão em 7,5 s. Ela não resolve a distância ao painel.

- [x] Conservar o recuo conjunto, a vibração individual e os cinco emissores nas saídas em Z 0/1/3 para norte e Z 14/13 para sul. Manter notas e tempos 9/12/31. Examinar a traseira no ataque e a base na volta.
- **Aceite** — as raízes permanecem conectadas, a boca longa superior não atravessa a parede e cada jato parte do seu lado do conjunto.

## 4 · Abrir os intervalos na seleção · alta

A caixa de (1 / 0 / 0) a (15 / 14 / 16) inclui toda a região entre os cotovelos. Em X 8 e Y 12, um raio frontal atravessa ar entre as duas bocas de cima. Abaixo, em X 5,5 e Y 8, passa entre dois aros e alcança o coletor em Z 8.

- [x] Separar a placa e o apoio, a entrada de ar, o coletor e os perfis de cada tubo no repouso. Preservar a colisão integral da original.
- **Aceite** — liberar o raio alto e preservar a profundidade do coletor no segundo. Testar bordas, cinco cavidades e entrada nas seis rotações. Medir a passagem em separado.

## Fontes e limites

As medidas em pixels usam o modelo norte em repouso. Conferi o [gerador](../../blockbench/tools/build_horns.py), a [montagem do item](../../shared/src/main/resources/assets/create_horns/models/block/diesel_train_horn/item.json), o [animador](../../common/src/main/java/com/radaeli/create_horns/client/anim/DieselTrainHornAnimator.java) e as [partículas](../../shared/src/main/java/com/radaeli/create_horns/client/render/HornParticles.java). A seleção parte de [HornDefinitions](../../shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java), com rotação em [HornShapes](../../shared/src/main/java/com/radaeli/create_horns/content/HornShapes.java) e consulta em [HornBlock](../../shared/src/main/java/com/radaeli/create_horns/content/HornBlock.java).

O clipe do catálogo mostra a original numa gravação anterior. A versão exata da captura não está confirmada. Os tempos indicam amostras aproximadas do vídeo. As referências do Create vêm dos modelos instalados. As previsões da mira vêm da geometria. Manter o original disponível e reservar a NEW para comando, sem promoção.

## Implementação da prévia

[Ficha da NEW](../models/diesel_train_horn.md) · [Vistas offline](../models/previews/diesel_train_horn.png) · [Movimento simulado](../models/previews/diesel_train_horn_anim.png) · [Regressão](../../targets/1.21.1/neoforge/src/test/java/com/radaeli/create_horns/content/DieselTrainHornShapeTest.java)

1. **Silhueta.** As três cintas dianteiras passam a ferro. Nas duas traseiras, a cinta e o alargamento formam uma única peça. A prévia usa 40 cubos e mantém os cinco comprimentos e o desnível dos cotovelos.
2. **Saídas.** As cinco bordas de latão recebem um ponto claro no alto, sombra interna e fundo escuro. A barra do coletor perde as fileiras de rebites. Na prancha offline ainda se contam três cavidades frontais e duas traseiras.
3. **Encaixe.** Com o animador do jogo, a menor altura dos quatro cantos de cada pé chegou a ficar 0,096 e 0,094 px acima do coletor. Os dois cotovelos agora começam em Y 8,75. A face norte do quinto recua 0,125 px para evitar sobreposição com o coletor. Em 360 amostras com a mesma fase inicial, a parte mais baixa de cada pé permaneceu pelo menos 0,15 px dentro do ferro. Mantidos o recuo, os emissores, as notas e os tempos 9/12/31.
4. **Mira.** O [contorno](../../shared/src/main/java/com/radaeli/create_horns/registry/HornOutlines.java) mantém abertos os cinco aros e os intervalos entre bocas. O teste cobre as cavidades, as bordas, o vão superior, o coletor em Z 8 e a entrada em Z 10 nas seis direções. A colisão continua sendo a caixa original.

O teste com o animador usa as matrizes das peças e um ciclo de 90 ticks. A medição geométrica não comprova visibilidade da junta, origem aparente dos jatos nem passagem manual em jogo.

## Reflexos no latão da prévia

O primeiro ajuste ainda deixava o latão sem brilho na [cena compare](../../runs/brass-flat-diag/prancha_08_diesel_train_horn.jpg). Este é o piloto do novo acabamento, que toma a Cargo Ship Foghorn como referência.

Cada lado dos cinco aros tem um reflexo do lábio à traseira, com o tom mais claro na abertura e no piso interno da boca. Tubos, cintas e distribuidor de ferro mantêm o acabamento anterior.

Os pixels de latão do tom 4,5 para cima passaram de 0% para 12,5% (11,9% na original). O contraste médio por face foi de 0,27 para 1,08 (1,95 na original). As faces sem reflexo são os outros lados do lábio e as sombras internas da boca.

[Antes e depois na cena compare](../../runs/brass-pilot/antes_depois_08_diesel_train_horn.jpg) · [Prancha offline](../models/previews/diesel_train_horn.png) · [Ficha atualizada](../models/diesel_train_horn.md). A geometria e os movimentos permanecem iguais.

As capturas usam o cliente com Flywheel, só com o Create, ao meio-dia e sem shader. O piloto foi aprovado e o acabamento seguiu para as outras seis. A aparência com shader e o renderizador alternativo estão pendentes.

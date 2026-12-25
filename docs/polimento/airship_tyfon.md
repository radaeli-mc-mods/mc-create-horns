# Tyfon de Dirigível · polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria Airship Tyfon (`create_horns:airship_tyfon`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

## Comparação em jogo · 0.3.0-beta.1

[Original](../../runs/airship_tyfon-review/diag02/index.html) · [Prévia](../../runs/new_airship_tyfon-review/pair01/principal.png) · [Galeria](../../runs/new_airship_tyfon-review/pair01/index.html) · [Ciclo](../../runs/new_airship_tyfon-review/pair01/ciclo.mp4) · [Inventário](../../runs/new_airship_tyfon-review/pair01/inventario.png)

O perfil mostra cada ressonador assentado e o ponteiro contra a caixa de cobre. Os anéis de condensação cobrem momentaneamente as bocas na tomada frontal. As duas miras atingiram a metade dianteira. O teste de raios verifica também a traseira e o vão até o tanque. A descarga do lado oposto aparece no [ciclo da original](../../runs/airship_tyfon-review/diag02/ciclo.mp4).

Na [bancada a quatro blocos](../../runs/new_airship_tyfon-review/pair01/bancada.png), a Brass Casing e a Mechanical Pump do Create enquadram a original à esquerda e a NEW à direita. O cliente entregou os dois itens por comando. A [mira em repouso](../../runs/new_airship_tyfon-review/pair01/selecao.png) e a [mira durante o toque](../../runs/new_airship_tyfon-review/pair01/mira_toque.png) identificaram a NEW.

Em `pair01`, com Flywheel ativo, o primeiro ciclo acompanha a [prévia sozinha](../../runs/new_airship_tyfon-review/pair01/A23.png). No segundo, compare o [repouso](../../runs/new_airship_tyfon-review/pair01/B3.png), o [toque simultâneo](../../runs/new_airship_tyfon-review/pair01/B23.png) e a [volta](../../runs/new_airship_tyfon-review/pair01/B116.png). Cada ciclo tem 120 quadros, com acionamento no quadro 8 e soltura no 55. As capturas locais usam 1440 × 960, luz de meio-dia e campo de visão de 38° no estúdio e 70° na bancada. O vídeo é mudo, amostrado a 20 quadros por segundo. A colisão foi comparada por geometria, sem caminhada manual nesta sessão.

[Sem Flywheel em repouso](../../runs/new_airship_tyfon-review/pairFallback/B3.png) · [Toque](../../runs/new_airship_tyfon-review/pairFallback/B24.png) · [Retorno](../../runs/new_airship_tyfon-review/pairFallback/B112.png)

## Diagnóstico da original

**O apoio dianteiro termina abaixo das duas cornetas.** O perfil expõe uma faixa de ar que deixa o berço sem função aparente. O par de saídas e o manômetro já comunicam escala e pressão.

[Vista e ângulos offline](../models/previews/airship_tyfon.png) · [Toque no jogo, arquivo local](../../videos/public/clips/t4_airship_tyfon.mp4) · [Ficha](../models/airship_tyfon.md) · [Matriz](matriz.md)

## Original e comparação

Revisão do original em `495ba6d`, mod 0.3.0-beta.1, Minecraft 1.21.1, NeoForge 21.1.236, Create 6.0.10 e Java 21. Colocar cada conjunto no piso com um segundo bloco livre para norte. Comparar a separação entre tanque e cintas com o Fluid Tank simples, que reserva 4 px em cada extremo para as molduras. A Mechanical Pump ajuda a avaliar o encaixe das duas conexões na face do tanque. O Z local da dianteira vale o Z do conjunto acrescido de 16.

```mcfunction
/give @s create_horns:airship_tyfon
```

## 1 · Apoiar os ressonadores e fechar a junta · alta

No perfil leste da prancha, uma linha de fundo separa o [berço](../../shared/src/main/resources/assets/create_horns/models/block/airship_tyfon/block_front.json) das [cornetas](../../shared/src/main/resources/assets/create_horns/models/block/airship_tyfon/bell_left.json). As duas selas terminam em Y 5. Entre Z local 4 e 13, as faces inferiores ficam em Y 5,5, 6 e 6,5. Mesmo no ponto mais próximo sobra 0,5 px. Na divisa dos blocos, as duas raízes móveis encontram os tubos fixos em Z 0 sem sobreposição longitudinal.

- [x] Assentar cada corneta pela seção de 6 px, com contato em Z local 6–8 e pequeno encaixe acima de Y 6. Preservar as bases independentes. Verificar se a raiz precisa de um encaixe interno ao voltar do recuo, sem sobrepor duas faces externas iguais.
- **Aceite** — nos dois perfis, cada apoio toca a respectiva corneta em repouso e em movimento. Conferir com luz atrás, sobretudo no retorno. A faixa central entre os tubos continua aberta.

## 2 · Reduzir a repetição de faixas · média

Na vista superior, cada tubo alterna ferro, cobre, latão, cobre e latão. A cinta estreita e a primeira expansão têm a mesma seção de 5 × 5 px. A faixa larga perto do aro marca a mudança para 7 × 7 px. No clipe em 0,5 s, as molduras do tanque e a borda do manômetro também concorrem pelo mesmo amarelo. O excesso apontado no catálogo se concentra nessas repetições.

- [x] Testar a união da cinta estreita com a primeira expansão. Manter o cobre junto à boca e reservar os tons mais vivos para o aro e o ponteiro. Reduzir rebites repetidos nas bases. Alinhar brilho e sombra ao longo dos degraus.
- **Aceite** — a quatro blocos e no ícone, distinguir duas cavidades de 5 × 5 px e o tanque. Em diagonal, o ponteiro deve se destacar do mostrador.

## 3 · Preservar os indicadores e a descarga · alta

No vídeo, a agulha parte da zona inferior em 0,5 s, sobe até 1,5 s e volta em 7,5 s. Os anéis brancos cruzam as bocas, mas deixam o instrumento visível. O [ponteiro](../../shared/src/main/resources/assets/create_horns/models/block/airship_tyfon/needle.json) tem rotação de repouso própria e gira em torno de (15,5 / 9 / 8). A válvula de alívio fica no lado oposto.

- [x] Conservar o recuo de 0,4 px com dois ticks de defasagem, as saídas em Z −16, o alívio em (0 / 9 / 8), notas e tempos 9/24/53. O segundo anel começa no tick 4 do ataque. Preservar essa diferença em relação ao recuo.
- **Aceite** — observar alternância pelas duas saídas, agulha em movimento e retorno da válvula após o jato lateral. Verificar o ciclo nas duas laterais.

## 4 · Tratar cada metade na seleção · alta

A traseira usa um bloco cheio. A dianteira ocupa 16 × 14 × 16 px. Em X 8 e Y 9 um raio frontal deveria atravessar o intervalo de 1 px entre as bocas, passar entre as raízes e atingir o tanque em Z 2 da traseira. A forma original já o detém na frente.

- [x] Definir a dianteira no espaço local do berço, separando base, selas e expansões. Na traseira incluir pedestal, tanque, cúpula, conexões e instrumentos. Preservar a colisão específica de cada metade.
- **Aceite** — repetir o raio central, as bordas das duas saídas, os instrumentos e o vazio nos cantos superiores nas quatro direções horizontais. Conferir alcance das duas metades, continuidade no centro e passagem separadamente.

## Fontes e limites

As medidas em pixels usam o modelo norte em repouso. Conferi o [gerador](../../blockbench/tools/build_horns.py), a [montagem do item](../../shared/src/main/resources/assets/create_horns/models/block/airship_tyfon/item.json), o [animador](../../common/src/main/java/com/radaeli/create_horns/client/anim/AirshipTyfonAnimator.java) e as [partículas](../../shared/src/main/java/com/radaeli/create_horns/client/render/HornParticles.java). A seleção parte de [HornDefinitions](../../shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java), com rotação em [HornShapes](../../shared/src/main/java/com/radaeli/create_horns/content/HornShapes.java) e consulta em [LargeHornBlock](../../shared/src/main/java/com/radaeli/create_horns/content/LargeHornBlock.java).

O clipe do catálogo mostra a original numa gravação anterior. A versão exata da captura não está confirmada. Os tempos indicam amostras aproximadas do vídeo. As referências do Create vêm dos modelos instalados. As previsões da mira vêm da geometria. Manter o original disponível e reservar a NEW para comando, sem promoção.

## Implementação da prévia NEW

[Prancha offline](../models/previews/airship_tyfon.png) · [Ficha da prévia](../models/airship_tyfon.md) · [Teste de geometria e seleção](../../targets/1.21.1/neoforge/src/test/java/com/radaeli/create_horns/content/AirshipTyfonShapeTest.java)

1. As selas chegam a Y 6,25 entre Z local 6 e 8, entrando 0,25 px no degrau de 6 px em repouso. A raiz móvel de 3 px entra 0,75 px no encaixe fixo de 4 px. O teste compara a fresta antiga e acompanha as duas junções com o animador durante ataque, sustentação e retorno.
2. Uma [cinta estreita de cobre](#reflexos-no-latão-da-prévia) separa a expansão de latão do pescoço, como na original. O cobre também marca a transição para o aro. Os perfis da prancha mostram as selas em contato e a frente conserva as duas cavidades separadas. A prancha também mostra o ponteiro na zona vermelha e a válvula estendida em poses simuladas.
3. A prévia usa a definição e o animador originais. O recuo de 0,4 px mantém a defasagem de dois ticks. O segundo anel continua no tick 4. As partículas partem dos pontos de repouso orientados com o bloco.
4. A seleção estática usa coordenadas locais distintas na frente e atrás. Os raios de teste procuram o fundo das bocas em Z 2 da frente e o tanque em Z 2 de trás pelo vão central. A colisão continua delegada à forma original de cada metade.

A prévia permanece exclusiva de comando. A prancha mostra poses isoladas.

## Reflexos no latão da prévia

O latão da prévia estava sem brilho na [cena compare](../../runs/brass-flat-diag/prancha_11_airship_tyfon.jpg). O acabamento testado na Coiled Brass Bugle e na 5-Chime Train Horn chegou a esta horn.

Cada corneta tem um reflexo que segue pelos dois trechos de latão e termina no aro. As molduras do tanque e a caixa do manômetro receberam o mesmo acabamento.

A cinta de cobre de 1 px atrás de cada corneta voltou, a pedido, na posição e com a textura da original. A decisão anterior de fundi-la ao latão foi revertida. O contorno externo não muda, porque a cinta tem a mesma seção de 5 × 5 px da expansão.

Os pixels de latão do tom 4,5 para cima passaram de 1,8% para 4,3% (7,3% na original). O contraste médio por face foi de 1,13 para 1,56 (2,25 na original).

[Antes e depois na cena compare](../../runs/brass-final/antes_depois_11_airship_tyfon.jpg) · [Prancha offline](../models/previews/airship_tyfon.png) · [Ficha atualizada](../models/airship_tyfon.md). Os movimentos permanecem iguais.

As capturas usam o cliente com Flywheel, só com o Create, ao meio-dia e sem shader. A aparência com shader e o renderizador alternativo estão pendentes.

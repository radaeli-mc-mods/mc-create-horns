# Apito Multi-Tom a Vapor · polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria Multi-Tone Steam Whistle (`create_horns:steam_chime_whistle`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

## Comparação em jogo · 0.3.0-beta.1

[Original](../../runs/steam_chime_whistle-review/diag02/index.html) · [Prévia](../../runs/new_steam_chime_whistle-review/pair01/principal.png) · [Galeria](../../runs/new_steam_chime_whistle-review/pair01/index.html) · [Ciclo](../../runs/new_steam_chime_whistle-review/pair01/ciclo.mp4) · [Inventário](../../runs/new_steam_chime_whistle-review/pair01/inventario.png)

As tampas de cobre identificam as três alturas. Com a montagem vertical, o vapor encobre parte dos tubos durante o ataque. Pelo lado do comando ainda se vê a descida da alavanca e o jato lateral na soltura. A medição do encaixe sob o vapor vem do teste das bases.

Na [bancada a quatro blocos](../../runs/new_steam_chime_whistle-review/pair01/bancada.png), a Brass Casing e a Mechanical Pump do Create enquadram a original à esquerda e a NEW à direita. O cliente entregou os dois itens por comando. A [mira em repouso](../../runs/new_steam_chime_whistle-review/pair01/selecao.png) e a [mira durante o toque](../../runs/new_steam_chime_whistle-review/pair01/mira_toque.png) identificaram a NEW.

Em `pair01`, com Flywheel ativo, o primeiro ciclo acompanha a [prévia sozinha](../../runs/new_steam_chime_whistle-review/pair01/A23.png). No segundo, compare o [repouso](../../runs/new_steam_chime_whistle-review/pair01/B3.png), o [toque simultâneo](../../runs/new_steam_chime_whistle-review/pair01/B23.png) e a [volta](../../runs/new_steam_chime_whistle-review/pair01/B116.png). Cada ciclo tem 120 quadros, com acionamento no quadro 8 e soltura no 55. As capturas locais usam 1440 × 960, luz de meio-dia e campo de visão de 38° no estúdio e 70° na bancada. O vídeo é mudo, amostrado a 20 quadros por segundo. A colisão foi comparada por geometria, sem caminhada manual nesta sessão.

[Sem Flywheel em repouso](../../runs/new_steam_chime_whistle-review/pairFallback/B3.png) · [Toque](../../runs/new_steam_chime_whistle-review/pairFallback/B24.png) · [Retorno](../../runs/new_steam_chime_whistle-review/pairFallback/B112.png)

## Diagnóstico da original

**A alavanca continua visível durante a maior parte do jato.** A principal dúvida mecânica é o contato entre tubos e cuba quando o conjunto sobe sob pressão. As três alturas e o vapor são os sinais mais claros da função do apito.

[Vista e ângulos offline](../models/previews/steam_chime_whistle.png) · [Toque no jogo, arquivo local](../../videos/public/clips/t3_steam_chime_whistle.mp4) · [Ficha](../models/steam_chime_whistle.md) · [Matriz](matriz.md)

## Original e comparação

Revisão do original em `495ba6d`, mod 0.3.0-beta.1, Minecraft 1.21.1, NeoForge 21.1.236, Create 6.0.10 e Java 21. Instalar no piso com a saída para cima, como na cena do catálogo. As medidas abaixo usam o modelo antes dessa rotação. Para cima, a altura no mundo vale 16 − Z. A Steam Whistle pequena do Create usa um tubo de 6 px com acabamento de 8 × 2 × 8 px. Neste conjunto, cada tubo de 3 px recebe uma tampa de 4 × 1 × 4 px, proporção semelhante em escala menor.

```mcfunction
/give @s create_horns:steam_chime_whistle
```

## 1 · Manter os três tubos ligados à cuba · alta

Na [parcial dos tubos](../../shared/src/main/resources/assets/create_horns/models/block/steam_chime_whistle/chimes.json), os pés com fendas e a haste central terminam em Z 10. A [cuba](../../shared/src/main/resources/assets/create_horns/models/block/steam_chime_whistle/block.json) começa nesse mesmo plano. O deslocamento nominal de −0,25 px deixa uma folga de 0,25 px antes de considerar a inclinação. O vapor cobre parte da junção no clipe de 1,5 a 5,5 s. A medida identifica risco de fresta, sem confirmar luz visível nesse vídeo.

- [x] Prolongar discretamente a base móvel para dentro da cuba, testando Z 10,5. Evitar esticar a pintura das fendas ou mudar os emissores. Manter os comprimentos, as tampas e o perfil escalonado da cuba.
- **Aceite** — em ambos os perfis, sem luz entre a cuba e as bases durante elevação, sustentação ou retorno. A haste central continua embutida.

## 2 · Separar os tubos pelo acabamento · média

No clipe em 0,5 s, a tampa alta e a curta dominam o perfil. Só um trecho da terceira tampa aparece atrás. Na prancha pelo eixo das saídas, a sobreposição é explicada pela disposição triangular. Os três comprimentos têm função clara. A crítica geral de excesso de modelagem não justifica remover um tubo.

- [x] Criar sombra de contato junto a cada tampa e na lateral onde os tubos se encontram. Manter o brilho longitudinal estreito e uma faixa escura curta na fenda. Reduzir o brilho na cuba perto da alavanca.
- **Aceite** — reconhecer três alturas pela diagonal a quatro blocos, distinguir tampas de cobre do latão no inventário e localizar o início de cada jato nas fendas.

## 3 · Preservar o gesto sob o vapor · média

Em 1,5 s o vapor cruza os tubos, mas o punho ainda se projeta à direita. Em 3,5 s a haste dourada inclinada se destaca contra o fundo. Em 6,5 s há descarga perto da base e em 7,5 s a haste voltou à vertical. A [mola](../../shared/src/main/resources/assets/create_horns/models/block/steam_chime_whistle/valve_spring.json) mede 2 px e aumenta 35% quando o braço chega a −32°.

- [x] Destacar o punho com sombra na face inferior. Preservar pivô em (13,5 / 8 / 13), mola, três jatos em Z 9, alívio lateral, notas e tempos 14/12/45. Conferir o contato da mola com o braço na posição extrema.
- **Aceite** — acompanhar a descida e o retorno do comando na vista lateral sem perder o jato de alívio. Manter o volume de vapor da original.

## 4 · Ajustar a mira à diferença de altura · alta

A forma de (4 / 4 / 0) a (15 / 12 / 16) começa na altura do tubo mais alto em toda a largura. Olhando de cima na montagem de piso, o raio sobre X 14 e Y de modelo 8 atinge a caixa 7 px antes do punho. Em X 14 e Y de modelo 5, atravessaria ar até o piso.

- [x] Separar base, cuba, três alturas, caixa da válvula e comando em repouso. Conservar a colisão original.
- **Aceite** — os centros das três tampas respondem em Z 0, 2 e 4. Acertar o punho em Z 7 e liberar o vazio ao lado. Repetir nas seis orientações, verificando a passagem separadamente.

## Fontes e limites

As medidas em pixels usam o modelo norte em repouso. Conferi o [gerador](../../blockbench/tools/build_horns.py), a [montagem do item](../../shared/src/main/resources/assets/create_horns/models/block/steam_chime_whistle/item.json), o [animador](../../common/src/main/java/com/radaeli/create_horns/client/anim/SteamChimeWhistleAnimator.java) e as [partículas](../../shared/src/main/java/com/radaeli/create_horns/client/render/HornParticles.java). A seleção parte de [HornDefinitions](../../shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java), com rotação em [HornShapes](../../shared/src/main/java/com/radaeli/create_horns/content/HornShapes.java) e consulta em [HornBlock](../../shared/src/main/java/com/radaeli/create_horns/content/HornBlock.java).

O clipe do catálogo mostra a original numa gravação anterior. A versão exata da captura não está confirmada. Os tempos indicam amostras aproximadas do vídeo. As referências do Create vêm dos modelos instalados. As previsões da mira vêm da geometria. Manter o original disponível e reservar a NEW para comando, sem promoção.

## Implementação da prévia

[Ficha da NEW](../models/steam_chime_whistle.md) · [Vistas offline](../models/previews/steam_chime_whistle.png) · [Movimento simulado](../models/previews/steam_chime_whistle_anim.png) · [Regressão](../../targets/1.21.1/neoforge/src/test/java/com/radaeli/create_horns/content/SteamChimeWhistleShapeTest.java)

1. **Junta.** Três encaixes de cobre recuados 0,125 px nas laterais prolongam os pés até Z 10,5. A haste central acompanha essa profundidade. O recuo evita faces sobrepostas com a cuba em Y 5 e conserva a pintura das fendas em 3 × 2 px. Em 360 amostras do animador do jogo, a maior separação no centro das bases originais chegou a 0,321 px. Na prévia, os quatro centros permaneceram pelo menos 0,179 px dentro da cuba.
2. **Tubos.** Uma linha de sombra sob cada tampa e um brilho longitudinal estreito separam os três comprimentos de latão. A face da cuba junto ao comando ficou mais escura. A vista diagonal offline permite distinguir as três tampas de cobre.
3. **Comando.** O punho tem sombra inferior. Na posição de puxada, a extremidade superior da alavanca alcança a parte inferior da mola na simulação. Mantidos pivôs, curso, vapor, alívio, notas e tempos 14/12/45.
4. **Mira.** O [contorno](../../shared/src/main/java/com/radaeli/create_horns/registry/HornOutlines.java) acompanha os três níveis em repouso, a cuba e o comando lateral. O teste verifica as tampas em Z 0, 2 e 4, o punho em Z 7 e o vazio ao lado nas seis orientações. A colisão permanece igual à original.

As medidas usam os centros das extremidades em um ciclo de 90 ticks, com quatro amostras por tick. A prancha offline não avalia a visibilidade da junta através do vapor nem a passagem manual em jogo.

## Reflexos no latão da prévia

O latão da prévia estava sem brilho na [cena compare](../../runs/brass-flat-diag/prancha_09_steam_chime_whistle.jpg). O acabamento testado na Coiled Brass Bugle e na 5-Chime Train Horn chegou a esta horn.

Cada tubo tem um reflexo ao longo do comprimento e uma fileira de sombra sob a tampa de cobre. A cuba recebeu um reflexo próprio.

Os pixels de latão do tom 4,5 para cima passaram de 1,5% para 10,4% (5,7% na original). O contraste médio por face foi de 1,67 para 1,56 (2,00 na original).

[Antes e depois na cena compare](../../runs/brass-final/antes_depois_09_steam_chime_whistle.jpg) · [Prancha offline](../models/previews/steam_chime_whistle.png) · [Ficha atualizada](../models/steam_chime_whistle.md). A geometria e os movimentos permanecem iguais.

As capturas usam o cliente com Flywheel, só com o Create, ao meio-dia e sem shader. A aparência com shader e o renderizador alternativo estão pendentes.

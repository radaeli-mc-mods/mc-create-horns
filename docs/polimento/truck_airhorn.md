# Corneta Pneumática Dupla · polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria Dual Truck Air Horn (`create_horns:truck_airhorn`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

## Comparação em jogo · 0.3.0-beta.1

[Original](../../runs/truck_airhorn-review/diag02/index.html) · [Prévia](../../runs/new_truck_airhorn-review/pair01/principal.png) · [Galeria](../../runs/new_truck_airhorn-review/pair01/index.html) · [Ciclo](../../runs/new_truck_airhorn-review/pair01/ciclo.mp4) · [Inventário](../../runs/new_truck_airhorn-review/pair01/inventario.png)

As duas tampas se distinguem pelo brilho curto na borda superior. A abertura expõe os aros escuros e o perfil mostra os tubos entrando nos encaixes de latão. A mira da original em `diag02` caiu na Brass Casing vizinha. As duas miras da NEW acertaram a corneta. A medição da profundidade do distribuidor vem dos raios automatizados.

Na [bancada a quatro blocos](../../runs/new_truck_airhorn-review/pair01/bancada.png), a Brass Casing e a Mechanical Pump do Create enquadram a original à esquerda e a NEW à direita. O cliente entregou os dois itens por comando. A [mira em repouso](../../runs/new_truck_airhorn-review/pair01/selecao.png) e a [mira durante o toque](../../runs/new_truck_airhorn-review/pair01/mira_toque.png) identificaram a NEW.

Em `pair01`, com Flywheel ativo, o primeiro ciclo acompanha a [prévia sozinha](../../runs/new_truck_airhorn-review/pair01/A23.png). No segundo, compare o [repouso](../../runs/new_truck_airhorn-review/pair01/B3.png), o [toque simultâneo](../../runs/new_truck_airhorn-review/pair01/B23.png) e a [volta](../../runs/new_truck_airhorn-review/pair01/B116.png). Cada ciclo tem 120 quadros, com acionamento no quadro 8 e soltura no 55. As capturas locais usam 1440 × 960, luz de meio-dia e campo de visão de 38° no estúdio e 70° na bancada. O vídeo é mudo, amostrado a 20 quadros por segundo. A colisão foi comparada por geometria, sem caminhada manual nesta sessão.

[Sem Flywheel em repouso](../../runs/new_truck_airhorn-review/pairFallback/B3.png) · [Toque](../../runs/new_truck_airhorn-review/pairFallback/B24.png) · [Retorno](../../runs/new_truck_airhorn-review/pairFallback/B112.png)

## Diagnóstico da original

**A diferença de comprimento e a abertura em sequência identificam a dupla.** Vale limpar os tubos e destacar o contorno de cada tampa fechada. A mira atual cobre o espaço entre elas.

[Vista e ângulos offline](../models/previews/truck_airhorn.png) · [Toque no jogo, arquivo local](../../videos/public/clips/t3_truck_airhorn.mp4) · [Ficha](../models/truck_airhorn.md) · [Matriz](matriz.md)

## Original e comparação

Revisão do original em `495ba6d`, mod 0.3.0-beta.1, Minecraft 1.21.1, NeoForge 21.1.236, Create 6.0.10 e Java 21. Montar na parede, para norte. De frente, identificar a grave por X 4 e a aguda por X 12. A Mechanical Pump usa dois encaixes largos de 3 px nas extremidades do corpo. A extensão da Steam Whistle pequena termina em uma borda de 2 px. Ambas ajudam a avaliar onde concentrar os detalhes de união.

```mcfunction
/give @s create_horns:truck_airhorn
```

## 1 · Concentrar o latão na união · média

No topo da prancha, o tubo da [aguda](../../shared/src/main/resources/assets/create_horns/models/block/truck_airhorn/horn_right.json) mede só 3 px de comprimento, de Z 9 a 12. A cinta de Z 10 a 11 deixa dois filetes cromados de 1 px. O mesmo detalhe ocupa uma fração menor dos 6 px da [grave](../../shared/src/main/resources/assets/create_horns/models/block/truck_airhorn/horn_left.json). A crítica geral ao excesso de peças faz sentido neste trecho curto. As dobradiças explicam a abertura e devem permanecer.

- [x] Testar as cintas junto ao distribuidor como encaixes, ou pintar a transição no tubo. Manter o desnível de 3 px em profundidade e o vão de 2 px entre as tampas. Verificar o contato durante o recuo antes de alongar a raiz.
- **Aceite** — distinguir os dois comprimentos pelo topo e ver a ligação de cada tubo ao distribuidor de perfil, sem brilho de fundo na junção.

## 2 · Separar tampa e aro · alta

No clipe em 0,5 s, o cromo da tampa ocupa todo o quadrado de 6 × 6 px. As laterais da corneta prolongam as faixas claras e escuras da chapa. Em 3,5 s a abertura preta e o latão da dobradiça já explicam o mecanismo.

- [x] Dar à chapa fechada um reflexo superior curto e uma sombra inferior discreta. Alinhar o cromo na expansão. Escurecer a parede interna do aro sem desenhar uma boca falsa na tampa.
- **Aceite** — reconhecer duas chapas móveis de frente em repouso e duas cavidades abertas no toque, inclusive a quatro blocos. Na barra rápida, o latão deve indicar as duas dobradiças.

## 3 · Preservar a sequência das tampas · alta

A [sequência offline](../models/previews/truck_airhorn_anim.png) mostra a trajetória. O vídeo registra as duas tampas elevadas em 1,5 s e fechadas em 7,5 s. O jato branco ocupa a parte baixa da abertura durante o toque, sem esconder as dobradiças na maior parte das amostras.

- [x] Conservar a abertura de 75°, o atraso de dois ticks da aguda, a oscilação e o retorno com ressalto. Manter pivôs em Y 13,5 e Z 0,5/3,5, emissores em Y 10 e Z 1/4, notas e tempos 8/10/19.
- **Aceite** — em câmera lateral fixa, acompanhar ataque, sustentação e assentamento sem desencaixe do eixo. Confirmar os jatos na ordem das tampas e o fechamento sobre cada aro.

## 4 · Separar as duas saídas na seleção · alta

A caixa das cornetas ocupa X 1–15, Y 7–14 e Z 0–12. A de trás ocupa a mesma largura em Y 2–15 e Z 12–16. A mira frontal em X 8, Y 10 encontra a forma em Z 0, embora o primeiro sólido seja o distribuidor em Z 12. Acima do tubo curto, a seleção começa antes da própria tampa.

- [x] Definir os perfis em repouso de cada tampa, expansão e tubo, mais o distribuidor, a placa, a válvula e a entrada. Preservar as duas caixas de colisão.
- **Aceite** — o raio central deve alcançar o distribuidor. Em Y 10, os centros das tampas devem responder em Z 0 e Z 3. Um raio vertical em X 8, Z 5 passa livre. Repetir nas seis direções com verificação independente da passagem.

## Fontes e limites

As medidas em pixels usam o modelo norte em repouso. Conferi o [gerador](../../blockbench/tools/build_horns.py), a [montagem do item](../../shared/src/main/resources/assets/create_horns/models/block/truck_airhorn/item.json), o [animador](../../common/src/main/java/com/radaeli/create_horns/client/anim/TruckAirhornAnimator.java) e as [partículas](../../shared/src/main/java/com/radaeli/create_horns/client/render/HornParticles.java). A seleção parte de [HornDefinitions](../../shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java), com rotação em [HornShapes](../../shared/src/main/java/com/radaeli/create_horns/content/HornShapes.java) e consulta em [HornBlock](../../shared/src/main/java/com/radaeli/create_horns/content/HornBlock.java).

O clipe do catálogo mostra a original numa gravação anterior. A versão exata da captura não está confirmada. Os tempos indicam amostras aproximadas do vídeo. As referências do Create vêm dos modelos instalados. As previsões da mira vêm da geometria. Manter o original disponível e reservar a NEW para comando, sem promoção.

## Rodada NEW · implementação e revisão offline

[Prancha da prévia](../models/previews/truck_airhorn.png) · [Sequência offline](../models/previews/truck_airhorn_anim.png) · [Ficha da prévia](../models/truck_airhorn.md) · [Raios de seleção](../../targets/1.21.1/neoforge/src/test/java/com/radaeli/create_horns/content/TruckAirhornShapeTest.java)

- [x] **1 e 2.** As cintas passaram a encaixes fixos em Z 11–12 no distribuidor. Cada tubo entra 0,25 px na peça em repouso. Na vista superior, o cromo corre até os dois encaixes e as dobradiças permanecem separadas. As chapas têm um brilho curto perto do alto e uma linha de sombra na base.
- [x] **3.** A prancha animada usa ataque de 8 ticks e saída de 19, com 30 ticks de sustentação simulada. No ataque +2 a esquerda já passou de 85° e a direita ainda repousa. No ataque +4 a direita ultrapassa 83°. No último quadro ambas voltam a 0°. O perfil leste sobrepõe parte dos dois eixos, o que limita a inspeção de folgas. Pivôs, emissores e animador do jogo continuam os originais.
- [x] **4.** A seleção acompanha as tampas fechadas e suas dobradiças. O teste prevê impactos frontais em Z 0, 3 e 12 e um raio vertical livre em X 8, Z 5 nas seis orientações. A colisão continua delegada ao original.

A exportação passou pela verificação de sobreposição do gerador. Os 30 volumes do item correspondem aos do conjunto montado. As 165 faces dos modelos de bloco e peças móveis têm UVs dentro do atlas na escala de um texel por pixel do modelo. As poses offline não comprovam as partículas nem o aceite no cliente.

## Reflexos no latão da prévia

O latão da prévia estava sem brilho na [cena compare](../../runs/brass-flat-diag/prancha_07_truck_airhorn.jpg). O acabamento testado na Coiled Brass Bugle e na 5-Chime Train Horn chegou a esta horn.

Retoque nos dois encaixes e nas dobradiças de latão. As cornetas cromadas não mudaram.

Os pixels de latão do tom 4,5 para cima passaram de 1,8% para 12,3% (4,5% na original). O contraste médio por face foi de 1,36 para 1,81 (2,67 na original).

[Antes e depois na cena compare](../../runs/brass-final/antes_depois_07_truck_airhorn.jpg) · [Prancha offline](../models/previews/truck_airhorn.png) · [Ficha atualizada](../models/truck_airhorn.md). A geometria e os movimentos permanecem iguais.

As capturas usam o cliente com Flywheel, só com o Create, ao meio-dia e sem shader. A aparência com shader e o renderizador alternativo estão pendentes.

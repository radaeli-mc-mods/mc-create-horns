# Corneta Espiral de Latão · polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria Coiled Brass Bugle (`create_horns:brass_bugle`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

**Quatro pontos implementados na [prévia NEW](../models/brass_bugle.md).** O aro ganhou um reflexo contínuo e a faixa de cobre pintada deixa mais espaço para a válvula.

[Original em jogo](../../runs/brass_bugle-review/diag02/principal.png) · [NEW em jogo](../../runs/new_brass_bugle-review/pair01/principal.png) · [Par em repouso](../../runs/new_brass_bugle-review/pair01/B3.png) · [Ciclo do par](../../runs/new_brass_bugle-review/pair01/ciclo.mp4) · [Galeria da original](../../runs/brass_bugle-review/diag02/index.html) · [Galeria da NEW](../../runs/new_brass_bugle-review/pair01/index.html)

## Comparação no cliente

Na [bancada](../../runs/new_brass_bugle-review/pair01/bancada.png) e na sequência B, a original fica à esquerda e a NEW à direita. A Brass Casing ocupa o extremo esquerdo e a Mechanical Pump, o direito. Os dois comandos entregaram os itens nessa ordem nos primeiros espaços do [inventário](../../runs/new_brass_bugle-review/pair01/inventario.png).

1. **Espiral e latão.** Na [frente da original](../../runs/brass_bugle-review/diag02/frente.png), a variação de cor percorre as laterais da boca. Na [NEW](../../runs/new_brass_bugle-review/pair01/frente.png) a luz se concentra no alto e o fundo escuro continua delimitado mesmo junto à saída mais larga de cobre da bomba. Pelo [topo](../../runs/new_brass_bugle-review/pair01/topo.png) e pelo [lado oposto à manopla](../../runs/new_brass_bugle-review/pair01/esquerda.png), a faixa superior já não engrossa o trecho reto. No [perfil da válvula](../../runs/new_brass_bugle-review/pair01/direita.png), a manopla fechada ainda se alinha à faixa. A [quatro blocos](../../runs/new_brass_bugle-review/pair01/perfil4.png), o vão da espiral permanece reconhecível.
2. **Toque.** Na [original](../../runs/brass_bugle-review/diag02/B40.png) e na NEW, o gesto mais claro é o giro. Comparando o [repouso](../../runs/new_brass_bugle-review/pair01/A3.png), a [abertura](../../runs/new_brass_bugle-review/pair01/A10.png), o [jato](../../runs/new_brass_bugle-review/pair01/A23.png) e a [volta](../../runs/new_brass_bugle-review/pair01/A61.png), o punho se afasta do tubo e volta à posição horizontal sem fresta visível junto ao eixo. O [par em atividade](../../runs/new_brass_bugle-review/pair01/B15.png) mantém a saída voltada para a frente.
3. **Seleção.** A [caixa original](../../runs/brass_bugle-review/diag02/selecao.png) contorna também a área livre abaixo da boca. Na [mira em repouso](../../runs/new_brass_bugle-review/pair01/selecao.png) e na [mira durante o toque](../../runs/new_brass_bugle-review/pair01/mira_toque.png), o cliente identificou a NEW. O contorno acompanha o aro e a entrada inferior em repouso.

**Alcance da revisão.** O ângulo frontal da mira não atravessa o centro da espiral. O raio lateral está coberto pelo teste de geometria. Não medi o atraso da onda pelo vídeo. As tomadas locais `diag02` e `pair01` usaram Flywheel ativo, luz de meio-dia e resolução de 1440 × 960. O campo de visão foi de 38° no estúdio e 70° na bancada. A sequência A de `pair01` acompanha a NEW sozinha. A B registra as duas versões, com acionamento no quadro 8 e soltura no 55. As imagens mostram a seleção na orientação fotografada. A colisão permanece delegada à original, sem teste de caminhada nesta sessão.

## Diagnóstico da original

**A abertura lateral da espiral é o detalhe que distingue esta corneta.** A válvula já gira de forma perceptível. O cobre fixo junto à alavanca dificulta reconhecer o que se move.

[Vista e ângulos offline](../models/previews/brass_bugle.png) · [Toque no jogo, arquivo local](../../videos/public/clips/t2_brass_bugle.mp4) · [Ficha](../models/brass_bugle.md) · [Matriz](matriz.md)

### Montagem e referências

Revisão do original em `495ba6d`, mod 0.3.0-beta.1, Minecraft 1.21.1, NeoForge 21.1.236, Create 6.0.10 e Java 21. Fixar as duas versões na mesma parede com as bocas para norte e a alavanca acessível pelo leste. Comparar com a Hand Crank, que separa o punho do eixo por um braço exposto, e com a Steam Whistle pequena, que concentra o ressalto no extremo do tubo.

```mcfunction
/give @s create_horns:brass_bugle
```

## 1 · Dar espaço à válvula · alta

No perfil leste da prancha, a faixa superior de cobre termina em Z 9,5. A manopla ocupa o mesmo intervalo de profundidade, Z 8,5–9,5, em outro plano de X. No clipe, entre 0,5 e 1,5 s, o punho sobe e se destaca da faixa. Fechado, volta a formar uma mancha de cobre com ela. O excesso de detalhes apontado para o catálogo se concentra aqui. Os quatro trechos do tubo desenham a volta e precisam do vão central.

- [x] Pintar a faixa superior diretamente no [tubo](../../shared/src/main/resources/assets/create_horns/models/block/brass_bugle/loop.json). Manter a curva, o encaixe lateral, o bocal de entrada e a manopla projetada.
- **Aceite** — a quatro blocos pelo lado da válvula, reconhecer o punho fechado, o giro e a volta. Ver a parede por dentro da espiral de perfil e distinguir entrada e campânula no ícone.

## 2 · Unir a luz do latão · média

Na frente offline, as barras verticais da [boca](../../shared/src/main/resources/assets/create_horns/models/block/brass_bugle/bell.json) alternam tons várias vezes nos 6 px da abertura. O topo repete o brilho nos degraus. A borda de 1 px e a profundidade de 2 px já separam a boca do fundo escuro.

- [x] Usar um reflexo curto no alto, laterais de tom estável e sombra interna. Fazer a luz acompanhar os cotovelos da espiral sem reiniciar em cada segmento.
- **Aceite** — manter a abertura de 6 × 6 px destacada de frente. Nos dois perfis e no topo, a transição entre trechos deve acompanhar a dobra, sem faixas alternadas.

## 3 · Conferir a onda e o retorno · média

O clipe mostra o punho aberto em 3,5 s e fechado em 7,5 s. A haste começa em X 10, onde termina o cubo da válvula. A espiral expande e o eixo gira separadamente. A tomada oblíqua não resolve a folga durante essa transição.

- [x] Preservar o giro de 35° em (10,5 / 10 / 12), a onda na espiral seguida pela boca dois ticks depois, o emissor em (8 / 10 / 1), as notas e os tempos 10/8/15. Inspecionar a junta no ataque com câmera fixa.
- **Aceite** — nenhuma faixa de luz entre haste e cubo, pulso para a frente e retorno do punho ao repouso. O ar continua saindo pelo centro.

## 4 · Liberar a espiral na mira · alta

A caixa de (4 / 0 / 1) a (13 / 14 / 16) inclui o centro vazio. Na direção de X, um raio em Y 7 e Z 9 passa entre os dois tubos e também entre as curvas, mas intercepta a caixa original.

- [x] Separar placa, entrada, quatro trechos da espiral, comando e expansão. Conservar a colisão original.
- **Aceite** — liberar o raio lateral e acertar os tubos em Y 4 e 10, a válvula, a flange inferior e a borda da boca. Repetir nas seis orientações e comparar a passagem separadamente.

## Fontes e limites

As medidas em pixels usam o modelo norte em repouso. Conferi o [gerador](../../blockbench/tools/build_horns.py), a [montagem do item](../../shared/src/main/resources/assets/create_horns/models/block/brass_bugle/item.json), o [animador](../../common/src/main/java/com/radaeli/create_horns/client/anim/BrassBugleAnimator.java) e as [partículas](../../shared/src/main/java/com/radaeli/create_horns/client/render/HornParticles.java). A seleção parte de [HornDefinitions](../../shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java), com rotação em [HornShapes](../../shared/src/main/java/com/radaeli/create_horns/content/HornShapes.java) e consulta em [HornBlock](../../shared/src/main/java/com/radaeli/create_horns/content/HornBlock.java).

O clipe do catálogo é anterior à rodada. A versão exata da gravação não está confirmada. Os tempos em segundos são aproximados. Os números de quadro acima referem-se às novas tomadas no cliente. As medições de profundidade dos raios usam a geometria em repouso.

## Rodada NEW · implementação e revisão offline

[Prancha da prévia](../models/previews/brass_bugle.png) · [Ficha da prévia](../models/brass_bugle.md) · [Raios de seleção](../../targets/1.21.1/neoforge/src/test/java/com/radaeli/create_horns/content/BrassBugleShapeTest.java)

- [x] **1 e 2.** A cinta superior virou uma faixa de cobre de um texel no centro do tubo. A inferior continua em relevo. Na vista superior, a manopla fica separada do tubo. No perfil leste fechado, a manopla ainda se projeta sobre a faixa pintada. O reflexo do aro se concentra no alto e a parede interna escurece em torno do vão de 6 × 6 px.
- [x] **3.** Os pivôs, o emissor e o animador continuam compartilhados com a original. As poses offline mostram o braço erguido e a expansão da boca. Não demonstram a folga ao longo do ciclo completo.
- [x] **4.** A seleção estática acompanha a dobra e o interior da campânula em repouso. O teste prevê o raio lateral livre em Y 7, Z 9 e separa a comparação da colisão nas seis direções.

A exportação passou pela verificação de sobreposição do gerador. Os 22 volumes do item correspondem aos do conjunto montado. As 126 faces dos modelos de bloco e peças móveis têm UVs dentro do atlas na escala de um texel por pixel do modelo.

## Renderizador alternativo

[Sem Flywheel em repouso](../../runs/new_brass_bugle-review/pairFallback/B3.png) · [Toque](../../runs/new_brass_bugle-review/pairFallback/B24.png) · [Retorno](../../runs/new_brass_bugle-review/pairFallback/B112.png)

## Reflexos no latão da prévia

O primeiro ajuste ainda deixava o latão sem brilho na [cena compare](../../runs/brass-flat-diag/prancha_06_brass_bugle.jpg). Este é o piloto do novo acabamento, que toma a Cargo Ship Foghorn como referência.

Um único reflexo percorre a corneta da garganta ao lábio e atravessa os degraus sem reiniciar. O tom mais claro fica na fileira da abertura e no piso interno da boca, que antes era um marrom liso. Na espiral, metade de cada tubo acompanha a luz nas curvas. A cinta pintada continua de cobre.

Os pixels de latão do tom 4,5 para cima passaram de 0% para 7,6% (13,4% na original). O contraste médio por face foi de 0,51 para 1,20 (2,04 na original). As faces sem reflexo são os outros lados do lábio, as sombras internas da boca e as pontas ou lados de baixo dos tubos.

[Antes e depois na cena compare](../../runs/brass-pilot/antes_depois_06_brass_bugle.jpg) · [Prancha offline](../models/previews/brass_bugle.png) · [Ficha atualizada](../models/brass_bugle.md). A geometria e os movimentos permanecem iguais.

As capturas usam o cliente com Flywheel, só com o Create, ao meio-dia e sem shader. O piloto foi aprovado e o acabamento seguiu para as outras seis. A aparência com shader e o renderizador alternativo estão pendentes.

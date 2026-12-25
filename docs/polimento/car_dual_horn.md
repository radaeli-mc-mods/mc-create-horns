# Dual Snail Horn · polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria Dual Snail Horn (`create_horns:car_dual_horn`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

**Cinco pontos implementados na [NEW Dual Snail Horn](../models/car_dual_horn.md).** Na [comparação de frente](../../runs/new_car_dual_horn-review/finish01/P4.png) e na [vista em perspectiva](../../runs/new_car_dual_horn-review/finish01/par.png), a original está à esquerda e a prévia à direita. O relé fica mais visível entre as conchas e a luz deixou de atravessar a junta na tomada inferior. O formato continua quadrado, com um único recuo no alto de cada caracol.

[Galeria da prévia](../../runs/new_car_dual_horn-review/finish01/index.html) · [Toque simultâneo](../../runs/new_car_dual_horn-review/finish01/par.mp4) · [Ciclo da NEW](../../runs/new_car_dual_horn-review/finish01/ciclo.mp4) · [Matriz](matriz.md)

## Como comparar

Coloque as duas na mesma face de uma parede, lado a lado. Os dois comandos foram testados. A prévia só está disponível por comando, sem receita, aba criativa, drop ou coleta pelo botão do meio. A original continua nos mundos e nas receitas.

```mcfunction
/give @s create_horns:car_dual_horn
```

## Resultado na prévia

1. **Perfil e centro.** As duas tampas internas viraram pintura de cobre no ferro. Cada tambor recua 1 px no canto superior traseiro. O ressalto de latão continua do lado de fora. A [grave](../../runs/new_car_dual_horn-review/finish01/esquerda.png) e a [aguda](../../runs/new_car_dual_horn-review/finish01/direita.png) mantêm bocas e pescoços nas posições originais. Na [bancada a quatro blocos](../../runs/new_car_dual_horn-review/finish01/bancada.png) e no [inventário](../../runs/new_car_dual_horn-review/finish01/inventario.png), os aros continuam separados. São 23 cubos, cinco fixos e nove por concha. Dois recortes de perfil e o eixo interno compensam a remoção das duas tampas.
2. **Apoio dos braços.** Haste e braços avançam até Z 11. Os braços têm 2 px de profundidade e um eixo de 4 × 1 × 1 px fica embutido 1 px em cada extremidade. A solução mantém texels inteiros e contato durante a abertura. No [recorte C4, C55 e C80](../../runs/new_car_dual_horn-review/finish01/junta.png), a separação aparece como uma sombra estreita, sem o filete claro da [original](../../runs/car_dual_horn-review/diag01/junta.png). Os pivôs permanecem em X 7 e 9.
3. **Materiais.** A [frente](../../runs/new_car_dual_horn-review/finish01/bocas.png) recebe um reflexo curto no alto, borda inferior mais escura e sombra nas paredes internas. O [topo](../../runs/new_car_dual_horn-review/finish01/topo.png) e o [pescoço](../../runs/new_car_dual_horn-review/finish01/grave.png) usam tons contínuos. A prévia tem atlas próprio de 32 × 32 e preserva a escala de um texel por pixel de modelo.
4. **Toque.** As duas versões usam a mesma definição e o mesmo animador. Mantidos os emissores, as notas, os tempos 5/8/8, a amplitude e as partículas. A alternância entre [grave](../../runs/new_car_dual_horn-review/finish01/A16.png) e [aguda](../../runs/new_car_dual_horn-review/finish01/A20.png) continua visível. [Os braços voltam ao repouso](../../runs/new_car_dual_horn-review/finish01/C80.png).
5. **Seleção.** A [mira dentro da aguda](../../runs/new_car_dual_horn-review/finish01/selecao.png) alcança o fundo da boca. [Acima do relé](../../runs/new_car_dual_horn-review/finish01/contorno.png), seleciona o painel atrás. O contorno acompanha a malha em repouso e fica estático durante o toque. A colisão continua usando a caixa da original.

## Verificação da prévia

Os [resultados no cliente](../../runs/new_car_dual_horn-review/finish01/verificacao.txt) mostram `111000` nas seis orientações, na ordem dos raios descrita no ponto 5 do diagnóstico. As duas bocas e a haste respondem. Os dois vãos e o exterior ficam livres. A varredura de 41 posições por face reproduziu as 17 livres e 24 bloqueadas da original. Uma segunda varredura de 25 × 25 posições por face confirmou o comportamento esperado da colisão em 3.750 consultas estáticas.

A tomada `finish01` usou Flywheel ativo, parede ao sul, saídas ao norte, luz de meio-dia e 1440 × 960. FOV 38° no estúdio e no par, 70° na bancada e 44° na mira próxima. O ciclo reúne 420 quadros em quatro ângulos, com retorno completo. O vídeo do par reúne 68 quadros. Os dois são locais, sem áudio e amostrados a 20 quadros por segundo. O modelo conserva as frequências originais, que não podem ser aferidas por essa amostragem.

**Renderizador alternativo.** A sessão [fallback01](../../runs/new_car_dual_horn-review/fallback01/review.log) registrou `VISUALIZATION false`. Na [comparação lado a lado](../../runs/new_car_dual_horn-review/fallback01/par.png), a iluminação das conchas ficou mais clara que em `finish01`. As duas bocas e o relé continuam distintos. O [ciclo frontal](../../runs/new_car_dual_horn-review/fallback01/ciclo.mp4) mostra o jato na [grave](../../runs/new_car_dual_horn-review/fallback01/A16.png), depois na [aguda](../../runs/new_car_dual_horn-review/fallback01/A20.png) e o [retorno](../../runs/new_car_dual_horn-review/fallback01/A78.png). A tomada não cobre a junta por baixo nesse renderizador.

As capturas de 21/12/2026 usam o mod 0.2.0. Os modelos, o estado de bloco e as texturas da prévia no diretório de recursos da revisão conferem com `495ba6d`. O [teste dedicado](../../targets/1.21.1/neoforge/src/test/java/com/radaeli/create_horns/content/CarDualHornShapeTest.java) verifica o apoio dos braços ao longo do movimento, o contorno nas seis faces, os raios e a preservação da colisão.

## Diagnóstico inicial da original

**A dupla já funciona de frente. O primeiro ajuste deve ficar no perfil e no encaixe dos braços.** A quatro blocos, as duas cavidades de cobre e a diferença de tamanho continuam claras. De lado, cada caracol parece uma caixa de ferro com uma tampa de latão e um tubo baixo. Por baixo, uma linha de luz aparece na junção móvel. A mira também captura ar acima do relé.

[Galeria local](../../runs/car_dual_horn-review/diag01/index.html) · [Ciclo em quatro vistas](../../runs/car_dual_horn-review/diag01/ciclo.mp4) · [Ficha do modelo](../models/car_dual_horn.md) · [Matriz](matriz.md)

![Dual Snail Horn na parede, vista de três quartos](../../runs/car_dual_horn-review/diag01/principal.png)

**Escopo.** Original `create_horns:car_dual_horn` (Buzina Caracol Dupla), tier 2, versão 0.2.0, revisão de jogo `f68d890`. Esta etapa registrou a original antes da criação da prévia. Para repetir, use `/give @s create_horns:car_dual_horn` na face norte de uma parede. Na [frente](../../runs/car_dual_horn-review/diag01/frente.png), a grave fica à **direita da imagem** (X menor) e a aguda à esquerda. A ficha usa os lados do modelo. Medidas em pixels de modelo, 16 por bloco.

## Leitura na bancada

Na [bancada sem HUD](../../runs/car_dual_horn-review/diag01/bancada.png), a **Hand Crank** à esquerda serve de referência para a ligação entre um eixo e um braço. A **Analog Lever** à direita mostra como separar uma haste fina da base de parede. As duas usam poucos planos, com o metal claro na ponta e madeira mais escura no apoio. Na buzina, aros largos e escuros por dentro indicam a saída com a mesma clareza. A concentração de cobre entre eles dificulta distinguir o relé das tampas internas. No [inventário](../../runs/car_dual_horn-review/diag01/inventario.png), terceiro espaço da barra, os dois aros ainda se separam, mas a haste some.

A crítica de excesso de modelagem veio do catálogo. Aqui, a redundância mais plausível está nas tampas internas. Os 22 cubos exportados se dividem em quatro fixos e nove por conjunto móvel. O item repete as mesmas posições e dimensões. Quatro barras por boca mantêm profundidade real e justificam o espaço que ocupam. Preservar a assimetria, a paleta de ferro, cobre e latão, a placa de andesito, a direção das saídas e os dois movimentos independentes.

## 1 · Recuperar o perfil de caracol e limpar o centro · alta

**Evidência e impacto.** No [perfil da grave](../../runs/car_dual_horn-review/diag01/esquerda.png) e no [da aguda](../../runs/car_dual_horn-review/diag01/direita.png), os tambores de 5 × 5 e 4 × 4 terminam em ângulo reto sobre o pescoço. As tampas externas de 3 × 3 e 2 × 2 dão um bom ponto de referência para o eixo, mas o olho perde o caminho do ar até a boca. Na [oblíqua](../../runs/car_dual_horn-review/diag01/obliqua.png) e no [topo](../../runs/car_dual_horn-review/diag01/topo.png), as tampas internas de cobre avançam 1 px de cada lado em direção ao relé. De frente, os três acentos quase se unem.

- [x] Testar as duas tampas internas pintadas no ferro, com menos contraste. Manter o relevo externo de latão e o relé central. Comparar com o original antes de remover qualquer outro volume.
- [x] Sugerir a volta da concha com uma sombra curta na borda traseira que continue pela parte baixa até o pescoço. Se a leitura lateral continuar retangular, testar um único recuo de 1 px no canto superior traseiro da grave antes de adaptar a aguda. Evitar empilhar anéis ou desenhar uma espiral inteira.
- **Aceite** — no perfil, a saída baixa parece parte do tambor. Em três quartos e a quatro blocos, o relé fica separado dos dois corpos. Manter os aros externos de 5 e 4 px, os vãos de 3 e 2 px e a grave 1 px mais avançada.

## 2 · Dar apoio aos dois braços móveis · alta

**Evidência e impacto.** A [vista inferior](../../runs/car_dual_horn-review/diag01/inferior.png) mostra dois braços retos saindo de uma haste curta. A bifurcação descrita como Y se parece com uma travessa. No [recorte ampliado](../../runs/car_dual_horn-review/diag01/junta.png), há pontos claros em [C4](../../runs/car_dual_horn-review/diag01/C4.png), um filete vertical na junta à direita da imagem em [C55](../../runs/car_dual_horn-review/diag01/C55.png) e fechamento em [C80](../../runs/car_dual_horn-review/diag01/C80.png). O defeito é pequeno na bancada e reproduzível de perto.

![Junta inferior em repouso, vibração e retorno, na mesma escala](../../runs/car_dual_horn-review/diag01/junta.png)

Na [geometria](../../blockbench/tools/build_horns.py), os braços ocupam Z 12–13 e terminam em X 7 e 9. A haste começa em Z 13 e cobre X 7–9. Cada braço só toca a haste por uma aresta de 2 px em Y. Os pivôs (7, 6, 13) e (9, 6, 13) estão nessas arestas. A [traseira oblíqua](../../runs/car_dual_horn-review/diag01/traseira.png) mostra a posição do relé junto à parede.

- [x] Testar primeiro uma extensão da haste existente até Z 12,5, mantendo os pivôs. Isso dá meio pixel de contato lateral em repouso. Se a vibração reabrir a emenda, testar um encaixe interno mais estreito que os braços, sem faces externas coincidentes. Não aumentar o volume visível da base.
- **Aceite** — repetir a vista inferior dos dois lados durante ataque, sustentação e retorno. Nenhum ponto de fundo atravessa as juntas e nenhum braço pisca ou parece soldado ao tambor vizinho.

## 3 · Unificar os reflexos do cobre e do ferro · média

**Evidência e impacto.** O [detalhe da grave](../../runs/car_dual_horn-review/diag01/grave.png) mostra faixas no pescoço e uma nova faixa clara em cima do aro. Na [vista das bocas](../../runs/car_dual_horn-review/diag01/bocas.png), o piso interno é tão claro quanto parte do lábio. Esse efeito reduz a profundidade percebida em ângulo, sobretudo na aguda. Os fundos escuros funcionam bem de frente.

O atlas de 32 × 32 mantém um texel por pixel de modelo nas faces dos aros. As barras de cima e de baixo reutilizam as mesmas UVs frontais em cada boca. O [gerador](../../blockbench/tools/horn_kit.py) usa `flat` na frente e calcula `tube` por barra nas faces transversais ao eixo. A repetição frontal e a das laterais têm origens diferentes.

- [x] Distribuir um brilho curto pelo alto de cada aro, aproximar os tons nas quinas e escurecer discretamente o piso interno. Amortecer a faixa do pescoço junto à carcaça. Preservar a distinção do latão externo e a sombra no fundo das duas saídas.
- **Aceite** — conferir as duas laterais, topo, frente, ícone e ciclo com a mesma luz. O brilho acompanha cada peça sem reiniciar nas emendas. A boca menor permanece aberta no ícone.

## 4 · Conservar a alternância do toque · baixa, verificação

**Evidência e impacto.** Na câmera frontal fixa, comparar [repouso](../../runs/car_dual_horn-review/diag01/A8.png), [ataque da grave](../../runs/car_dual_horn-review/diag01/A14.png), [leque à direita](../../runs/car_dual_horn-review/diag01/A16.png), [leque à esquerda](../../runs/car_dual_horn-review/diag01/A20.png), [sustentação](../../runs/car_dual_horn-review/diag01/A30.png) e [retorno](../../runs/car_dual_horn-review/diag01/A75.png). O ar cruza momentaneamente uma cavidade por vez. A outra continua legível. A alternância ajuda a identificar a função dupla.

O [animador](../../common/src/main/java/com/radaeli/create_horns/client/anim/CarDualHornAnimator.java) abre os braços em sentidos opostos, com alvo de 2° por lado. A grave oscila mais e a aguda mais rápido. As [partículas](../../shared/src/main/java/com/radaeli/create_horns/client/render/HornParticles.java) alternam a cada quatro ticks na sustentação. Os emissores em (3,5 / 7 / 4) e (12 / 7,5 / 5) acompanham a orientação do bloco, sem a transformação instantânea das conchas. É um risco se as bocas mudarem de posição. A captura atual não mostra jato claramente fora da saída.

- [x] Manter notas, tempos de ataque, ciclo e fim (5, 8 e 8 ticks), amplitude e densidade. Se a malha deslocar uma boca, rever o emissor correspondente e a ficha.
- **Aceite** — os leques continuam partindo de dentro das duas aberturas, alternados, com retorno completo dos braços. Conferir também de [perfil](../../runs/car_dual_horn-review/diag01/B15.png).

## 5 · Ajustar a seleção com a malha fechada · alta

**Evidência e impacto.** O mesmo paralelepípedo aparece com a [mira na aguda](../../runs/car_dual_horn-review/diag01/selecao.png) e [no ar acima do relé](../../runs/car_dual_horn-review/diag01/contorno.png). O segundo raio passa pelo centro em X 8 e Y 10,72, acima do pino que termina em Y 10. O jogador vê o painel e ainda assim aponta para a buzina.

A [definição](../../shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java) cobre de (0, 3, 4) a (15, 12, 16). A caixa acerta os extremos, mas inclui o vão superior, a área sob a aguda e o espaço à frente do suporte. Em projeção frontal ortogonal, a união dos cubos em repouso ocupa 97,5 dos 135 px² do retângulo. Cerca de 28% da área enquadra ar. O cálculo usa uma malha de meio pixel sobre os JSONs, sem perspectiva. [HornShapes](../../shared/src/main/java/com/radaeli/create_horns/content/HornShapes.java) gira essa caixa para as seis faces e [HornBlock](../../shared/src/main/java/com/radaeli/create_horns/content/HornBlock.java) consulta o resultado em `getShape`.

**Teste no cliente integrado.** A [vista com HUD](../../runs/car_dual_horn-review/diag01/contexto.png) confirma o contorno na bancada. A segunda sessão incluiu [parede](../../runs/car_dual_horn-review/diag01/face_north.png), [piso](../../runs/car_dual_horn-review/diag01/face_up.png) e [teto](../../runs/car_dual_horn-review/diag01/face_down.png). Os [resultados por direção](../../runs/car_dual_horn-review/diag01/formas.txt) foram idênticos nas seis faces.

| Verificação | Resultado no original |
| --- | --- |
| Seis raios por face, paralelos ao eixo das bocas | `111110` na ordem grave, aguda, haste, vão acima do pino, vazio sob a aguda e exterior da caixa. Os dois vazios internos também selecionam a buzina. |
| Colisão independente da mira | Seleção e colisão usam a mesma caixa. Em cada orientação, 17 posições livres e 24 bloqueadas em uma varredura lateral da caixa do jogador, de −20 a +20 px em passos de 1 px, com os pés na base do bloco isolado. As 246 consultas a `noCollision` coincidiram com a interseção prevista. O teste é estático e não cobre caminhada ou salto. |

- [x] Depois de fechar a geometria, aproximar separadamente os dois tambores, pescoços, bocas, braços e apoio central. Usar o contorno em repouso. Manter as bocas fáceis de acionar e deixar os raios livres alcançarem o bloco de fundo. Preservar explicitamente a caixa de colisão original ao separar o contorno.
- **Aceite** — nas seis orientações, acertar as duas bocas e a haste. Errar a buzina acima do pino e sob a aguda. Repetir o teste de passagem com a mesma caixa de jogador e comparar com a original.

## Captura e limites

Minecraft 1.21.1, NeoForge 21.1.236, Create 6.0.10, Java 21. Mundo descartável, luz de meio-dia, sem shaders externos. Estúdio em espectador, FOV 38°, parede ao sul e saídas para norte. Painel de Andesite Casings a cerca de quatro blocos, FOV 70°, e seleção de perto em criativo, FOV 44°. A [prévia ortográfica](../models/previews/car_dual_horn.png) serve para conferir as peças fora do jogo. Os PNGs, a galeria e o vídeo ficam em `runs/car_dual_horn-review/diag01/`, fora do Git.

| Trecho do vídeo | Câmera | Leitura |
| --- | --- | --- |
| 0–5,5 s | A · frente | Abertura e leques alternados |
| 5,5–11 s | B · perfil da grave | Projeção da boca e movimento do tambor |
| 11–16 s | C · inferior | Contato entre braços e haste |
| 16–19,1 s | D · lateral baixa | Apoio sob o tambor até o início da soltura |

O vídeo reúne 382 quadros a 20 amostras por segundo, 1440 × 960, sem áudio. A câmera desviou em D63. O corte termina em D61 e as três primeiras vistas incluem o retorno completo. A amostragem por tick permite ler a abertura e o retorno, mas não medir a frequência da vibração aguda de 14–17 Hz. Sem avaliação do uso na mão ou do renderizador alternativo.

**Decisão após a comparação.** Manter os recuos de 1 px, o cobre pintado nas faces internas e o eixo embutido na prévia. A substituição da original aguarda pedido explícito.

## Comparação em jogo · 0.3.0-beta.1

[Prévia](../../runs/new_car_dual_horn-review/pair01/principal.png) · [Galeria](../../runs/new_car_dual_horn-review/pair01/index.html) · [Ciclo](../../runs/new_car_dual_horn-review/pair01/ciclo.mp4) · [Inventário](../../runs/new_car_dual_horn-review/pair01/inventario.png)

Os recuos no alto preservam os dois perfis e deixam o relé visível. As saídas de cobre mantêm profundidades distintas durante a alternância dos jatos. A comparação inferior detalhada permanece em `finish01`.

Na [bancada a quatro blocos](../../runs/new_car_dual_horn-review/pair01/bancada.png), a Brass Casing e a Mechanical Pump do Create enquadram a original à esquerda e a NEW à direita. O cliente entregou os dois itens por comando. A [mira em repouso](../../runs/new_car_dual_horn-review/pair01/selecao.png) e a [mira durante o toque](../../runs/new_car_dual_horn-review/pair01/mira_toque.png) identificaram a NEW.

Em `pair01`, com Flywheel ativo, o primeiro ciclo acompanha a [prévia sozinha](../../runs/new_car_dual_horn-review/pair01/A23.png). No segundo, compare o [repouso](../../runs/new_car_dual_horn-review/pair01/B3.png), o [toque simultâneo](../../runs/new_car_dual_horn-review/pair01/B23.png) e a [volta](../../runs/new_car_dual_horn-review/pair01/B116.png). Cada ciclo tem 120 quadros, com acionamento no quadro 8 e soltura no 55. As capturas locais usam 1440 × 960, luz de meio-dia e campo de visão de 38° no estúdio e 70° na bancada. O vídeo é mudo, amostrado a 20 quadros por segundo. A colisão foi comparada por geometria, sem caminhada manual nesta sessão.

[Sem Flywheel em repouso](../../runs/new_car_dual_horn-review/pairFallback/B3.png) · [Toque](../../runs/new_car_dual_horn-review/pairFallback/B24.png) · [Retorno](../../runs/new_car_dual_horn-review/pairFallback/B112.png)

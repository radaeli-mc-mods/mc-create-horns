# Scooter Horn · polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria Scooter Horn (`create_horns:scooter_beep`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

**Quatro pontos implementados na [NEW Scooter Horn](../models/scooter_beep.md).** O bloco original continua disponível. A prévia compartilha a definição, as notas, os tempos, as partículas e o animador da original. É um bloco sem receita, drop, coleta pelo botão do meio ou entrada na aba criativa.

```mcfunction
/give @s create_horns:scooter_beep
```

## Comparação da prévia

No [painel lado a lado](../../runs/new_scooter_beep-review/finish01/P4.png), a original está à esquerda e a NEW à direita. As duas apontam para norte, na mesma parede de Andesite Casings. O [vídeo do par](../../runs/new_scooter_beep-review/finish01/par.mp4) mostra um toque simultâneo. A [galeria](../../runs/new_scooter_beep-review/finish01/index.html) reúne os ângulos da NEW e o [ciclo em quatro vistas](../../runs/new_scooter_beep-review/finish01/ciclo.mp4).

1. **Grade.** As duas fendas ocupam a primeira e a última linha da face de 4 × 4. Cada uma deixa um pixel de ferro nas pontas. A tampa continua com 2 × 2 e a frente permanece em Z=7. Na [bancada a quatro blocos](../../runs/new_scooter_beep-review/finish01/bancada.png), há espaço escuro visível acima e abaixo do latão.
2. **Aro.** As quatro barras têm UVs independentes. O reflexo curto fica na parte superior e o tom escurece gradualmente nas laterais até o pé. A segunda passada fechou as faces expostas nos degraus e suavizou a borda interna junto à [grade recuada](../../runs/new_scooter_beep-review/finish01/detalhe2.png).
3. **Seleção.** O [contorno](../../runs/new_scooter_beep-review/finish01/selecao.png) acompanha a malha em repouso. A [mira no vão](../../runs/new_scooter_beep-review/finish01/contorno.png) alcança o fundo. O contorno é estático durante o toque. A caixa de colisão permanece igual à da original, inclusive no vão.
4. **Junta e vibração.** A [vista do ataque](../../runs/new_scooter_beep-review/finish01/C9.png) mostra a ligação central de ferro. O prolongamento direto da bobina criava faces sobrepostas. Um único encaixe de 3 × 3 × 1 px, interno em repouso, mantém a ligação durante o avanço sem engrossar o perfil. São 15 cubos no total. A grade recua 0,1875 px para acomodar os 0,12 px de vibração sem cruzar a frente cromada.

## Validação da prévia

- **Cliente.** Os dois comandos entregaram os itens. Conferidos [inventário](../../runs/new_scooter_beep-review/finish01/inventario.png), [barra rápida](../../runs/new_scooter_beep-review/finish01/contexto.png) e [item de bloco em primeira pessoa](../../runs/new_scooter_beep-review/finish01/mao.png). A Scooter permanece uma buzina de instalação. Não há toque portátil. A tomada complementar `south01` mostra [sul](../../runs/new_scooter_beep-review/finish01/sul.png) sem o painel vizinho e a mão com FOV de 70°.
- **Renderização.** [Flywheel ativo](../../runs/new_scooter_beep-review/finish01/principal.png) e [alternativo](../../runs/new_scooter_beep-review/finish01/alternativo.png) exibem as mesmas peças. A iluminação das partes móveis é mais clara no alternativo, especialmente no latão. As capturas a 20 quadros/s verificam o avanço e o retorno, sem resolver os 38 Hz da vibração.
- **Passagem.** Em cada orientação, 625 posições da caixa do jogador foram consultadas no mundo isolado. Houve 355 livres e nenhuma divergência entre a consulta de colisão e os volumes esperados. A verificação foi feita por amostragem com a caixa do jogador, sem caminhada manual.
- **Regressão.** [VIS-05](../matriz-regressao.md) cobre a malha, os raios de seleção, a colisão original e o contraste das fendas. Ferrovia e build passaram nos 154 testes. Voo passou em 147 e Base em 145, com 7 e 9 testes de integrações ausentes ignorados, respectivamente. Os oito recursos específicos da prévia foram conferidos no JAR. As capturas em `runs/` ficam fora do Git.

## Diagnóstico original em `8a5ed0f`

**Prioridade para a grade e a seleção.** A [Scooter Horn original](../models/scooter_beep.md) tem uma silhueta compacta e um suporte convincente. De frente, a tampa esconde a única fenda pintada. Por baixo, a mira seleciona a buzina no espaço vazio. Rodada de diagnóstico em `8a5ed0f`, sem prévia ou mudanças no mod.

[Perspectiva](../../runs/scooter_beep-review/diag01/principal.png) · [Galeria local](../../runs/scooter_beep-review/diag01/index.html) · [Quatro toques em vídeo](../../runs/scooter_beep-review/diag01/ciclo.mp4)

### Comparação original no jogo

No [painel a quatro blocos](../../runs/scooter_beep-review/diag01/bancada.png), a **Hand Crank** à esquerda e a **Analog Lever** à direita são controles compactos do Create montados na mesma face de três Andesite Casings. A manivela se reconhece pelo braço deslocado e a alavanca pela haste inclinada sobre o rasgo escuro. No centro, a buzina ocupa menos largura. O aro claro destaca bem o disco contra a madeira, mas a tampa quadrada é a única pista em relevo de frente. A [vista oblíqua](../../runs/scooter_beep-review/diag01/obliqua.png) recupera a profundidade da carcaça, a bobina de cobre e o apoio em L.

A crítica geral ao excesso de modelagem não se confirmou aqui. Dos 14 cubos, cinco formam o conjunto fixo, sete desenham o disco com aro e dois compõem a grade móvel. Os recortes dos cantos dão forma ao disco. A [porca traseira](../../runs/scooter_beep-review/diag01/topo.png) é discreta e não disputa atenção na frente. Preservar proporções, montagem e paleta. A crítica à seleção genérica se reproduziu no teste abaixo. Ambas são avaliações desta rodada, sem atribuir comentários do catálogo à Scooter Horn.

## Pontos de polimento e critérios do diagnóstico

### 1. Silhueta e função da grade · alta

- [x] Tornar a saída de som visível mantendo o disco de 6 × 6 px.

Na [frente](../../runs/scooter_beep-review/diag01/frente.png), o centro de latão parece um botão. A causa aparece no [modelo da grade](../../shared/src/main/resources/assets/create_horns/models/block/scooter_beep/grille.json) e no [atlas](../../shared/src/main/resources/assets/create_horns/textures/block/scooter_beep/atlas.png). A face de 4 × 4 usa as colunas 24–27 e linhas 0–3 do atlas, contando do zero. Os dois texels quase pretos da fenda ficam em (25, 1) e (26, 1). **A tampa de 2 × 2 cobre os dois.** Como tampa e grade se movem juntas, a vibração não revela a fenda de frente.

Primeiro, testar duas fendas horizontais curtas nas fileiras expostas acima e abaixo da tampa. Manter um pixel de ferro nas pontas e conferir se as fendas se distinguem da sombra inferior. Evitar barras adicionais. Se o centro ainda dominar, comparar uma variante com a tampa menos saliente.

**Aceite.** Na mesma bancada a quatro blocos, as duas fendas aparecem separadas pelo latão. De perto, continuam visíveis em repouso e durante o toque. Na barra rápida ainda se distinguem o aro claro e o centro dourado.

### 2. Acabamento do aro · média

- [x] Distribuir o brilho pelo aro inteiro.

No [detalhe](../../runs/scooter_beep-review/diag01/detalhe2.png), as quatro barras cromadas alternam tons claros e escuros. A [vista frontal ampliada](../../runs/scooter_beep-review/diag01/grade.png) mostra a mesma sequência em cima e embaixo. Isso divide o contorno em segmentos de igual destaque. É uma preferência de acabamento. A quatro blocos o aro ainda cumpre sua função.

Testar uma base prateada estável com um reflexo curto no alto e sombra leve embaixo. As barras opostas compartilham UVs em cada par. Separá-las na prévia apenas se necessário para orientar a luz. **Aceite.** O olho acompanha um aro único nos dois [perfis](../../runs/scooter_beep-review/diag01/esquerda.png) e na [vista oposta](../../runs/scooter_beep-review/diag01/direita.png), sem perder os cantos recortados ou confundir o cromo com o ferro.

### 3. Seleção sob o disco · alta, após estabilizar a malha

- [x] Recortar o vazio entre a frente e o pé do suporte.

Na [mira sob o disco](../../runs/scooter_beep-review/diag01/contorno.png), aparece “Pitch: Middle” mesmo com a cruz no vão. A [seleção oblíqua](../../runs/scooter_beep-review/diag01/selecao.png) mostra o contorno até a parede. Para norte, `HornDefinitions` cobre (5, 3, 7) a (11, 12, 16). O disco só começa em Y=6 e o pé só chega à frente até Z=12. `HornShapes` gira essa caixa para as seis direções e `HornBlock.getShape` escolhe a orientação.

Aproximar disco, bobina, haste e placa com caixas simples. **Aceite.** Repetir a mira no vão e alcançar o fundo sem selecionar a buzina. Tampa, extremos do aro, haste e placa continuam selecionáveis nas seis orientações. Preservar a colisão original e testar passagem separadamente.

### 4. Movimento e encaixe · verificação

- [x] Conferir a junta entre disco e bobina depois de retocar a grade.

No [vídeo](../../runs/scooter_beep-review/diag01/ciclo.mp4), comparar C4 em repouso, C9–11 no ataque, C30 em sustentação e C80 após soltar. Uma linha fina se abre junto ao cobre durante o avanço e fecha no retorno. O perfil oposto D5, D10, D35 e D85 confirma o movimento. A câmera fica fixa em cada tomada. As faces se encontram em Z=11 no repouso, sem sobreposição longitudinal. O risco de o disco parecer solto é mais evidente na ampliação. Na bancada, não há motivo para engrossar a peça.

O animador usa pivôs (8, 9, 11) e (8, 9, 8,5), avanço nominal de 0,4 px e sustentação de 0,15 px. A grade acompanha o disco e vibra até ±0,12 px em Z, com expansão de até 3%. Em B16, o ar segue para fora da frente, a partir do emissor (8, 9, 7), sem encobrir a tampa. Preservar o impulso, a parada e as partículas.

**Aceite.** Conferir de perfil se a junta mantém contato visual durante o toque e se a grade não pisca ao cruzar o plano do aro. Só testar um encaixe interno curto se a separação distrair a distância normal.

## Evidências e limites do diagnóstico original

Minecraft 1.21.1, NeoForge 21.1.236, Create 6.0.10 e Horns & Whistles 0.2.0. Sessão local `diag01` em cópia descartável, montagem de parede voltada ao norte, luz de meio-dia, FOV de 38° e 1440 × 960. Para reproduzir, usar `/give @s create_horns:scooter_beep` na face norte de um suporte.

Foram 14 vistas e 420 quadros, um por tick. O vídeo sem áudio dura 21 s. A, B, C e D começam em 0, 5,5, 11 e 16 s. Cada tomada mantém o toque por 50–52 ticks, cobrindo o ataque, a sustentação e o retorno do modo de três partes (6/6/8 ticks). A amostragem não permite julgar a fluidez da vibração de 38 Hz. A [traseira oblíqua](../../runs/scooter_beep-review/diag01/traseira.png) é parcialmente oculta pelo suporte.

Na [barra rápida](../../runs/scooter_beep-review/diag01/contexto.png), a Scooter Horn ocupa o terceiro espaço. O item na mão é outra buzina. Inventário aberto, uso na mão, passagem, outras cinco orientações em jogo e renderizador alternativo ficam pendentes. Galeria e vídeo em `runs/` são locais e ficam fora do Git.

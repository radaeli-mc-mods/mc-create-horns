# Foghorn de Cargueiro · plano de polimento

Proposta para revisão. O objetivo é reconhecer uma buzina naval pesada pela abertura, pelo corpo pressurizado e pelo movimento, inclusive a quatro blocos de distância. Manter o cobre na campânula, o latão nas cintas e o ferro escuro na estrutura.

## Referência e limites

A [ficha do modelo](../models/ship_foghorn.md) descreve os pivôs e a montagem. A primeira sessão local está em `runs/ship-foghorn-review/` (fora do Git). Abrir `index.html` ou `ship-foghorn.mp4`. O vídeo mostra a vista geral a 0 s, o escape a 5,5 s, o pistão a 11 s e o encaixe a 16 s. Capturas de Minecraft 1.21.1, NeoForge 21.1.236, Create 6.0.10, sem shaders externos.

Preservar ID, orientação, dois blocos no chão, colisão, notas, áudio e tempos atuais. Manter a origem no bloco traseiro, com a boca ao norte em −Z e o plano de união em Z = 0. Trabalhar apenas em `ship_foghorn`. Todas as medidas abaixo usam pixels do modelo, com 16 por bloco. As dimensões novas são propostas para prototipagem.

## 1 · Corrigir a união móvel primeiro

**Defeito reproduzido** — Em `C59.png`, por volta de 13,95 s, aparece uma fresta vertical entre as cintas. Os dois pescoços de 6 × 6 terminam no mesmo plano. A mola desloca a campânula em até +0,5 no ataque e tem impulso de −0,2 ao soltar. A rotação agrava a abertura nas quinas.

- [ ] Criar uma luva fixa na junção, com o tubo móvel entrando nela. Começar com 1 px de sobreposição em repouso e folga radial para a oscilação. Evitar faces externas coplanares. Conferir também a cinta inferior contra o poste do berço.
- [ ] Examinar de ambos os lados e por baixo durante ataque, sustentação, retorno e novo toque. Aprovar quando não passar luz pela junta nem aparecerem cintilação, degrau súbito ou interpenetração visível no apoio.

## 2 · Dar profundidade à boca e integrar a grade

**Leitura atual** — Em `boca.png` e `grade.png`, seis barras dominam a frente. As horizontais terminam 1 px à frente do aro, presas apenas às verticais. A abertura acaba numa face escura plana. De perfil, três caixas de cobre com seções de 8, 10 e 12 formam uma escada.

- [ ] Preservar a boca larga de 14 px. Prototipar cantos chanfrados e uma expansão mais contínua, com transições menores perto do pescoço e abertura maior junto ao aro. Comparar a silhueta lateral em tamanho de jogo.
- [ ] Substituir a tampa escura por paredes internas recuadas em pelo menos dois níveis, com garganta estreita e fundo escuro fechado. Conservar espessura na borda. Eliminar faces internas ocultas sem abrir buracos nas diagonais.
- [ ] Encaixar a grade dentro do aro. Experimentar primeiro três montantes com uma travessa central, todos terminando em suportes visíveis. Comparar com a grade atual no mesmo ângulo. Manter grade, aro e interior no mesmo grupo móvel.
- [ ] Aprovar quando a abertura dominar a frente, a parede interna revelar profundidade ao girar a câmera e nenhuma ponta parecer suspensa de perfil. Conferir o ícone de inventário.

## 3 · Unificar corpo, base e mecanismo

Usar `topo.png`, `traseira.png`, `direita.png` e `esquerda.png` para comparar.

- [ ] Suavizar a seção quadrada da câmara com cantos escalonados menores. Fazer as cintas acompanharem o contorno, com flanges e rebites alinhados. Preservar o diafragma traseiro e distinguir seu centro de cobre dos reforços radiais.
- [ ] Igualar visualmente as espessuras das bases, hoje 1 e 2 px. Prolongar os trilhos até a divisão entre blocos, com junta intencional. Redesenhar os apoios para sustentar o conjunto sem travar a campânula. Manter cada metade estática no espaço do próprio bloco.
- [ ] Dar ao pistão uma guia no cilindro e um batente ou alavanca ligada à válvula. A haste percorre 2 px e a campânula apenas 0,5 px. Evitar uma ligação rígida entre elas. Verificar o percurso junto às nervuras.
- [ ] Substituir o cubo de escape com um ponto preto por um bocal com flange, lábio e cavidade central. Alinhar o emissor lateral à saída, dentro do limite do bloco.
- [ ] Aprovar quando os dois blocos parecerem uma máquina só, com apoio contínuo, e for possível identificar o que o pistão aciona em repouso e recolhido.

## 4 · Diferenciar os metais

- [ ] **Cobre** — distribuir reflexos ao longo do alargamento, escurecer o interior progressivamente e quebrar manchas repetidas entre seções.
- [ ] **Latão** — criar filete iluminado no topo e sombra de contato nas bordas das cintas e no aro.
- [ ] **Ferro** — separar rebites regulares do ruído da chapa por um par de luz e sombra. Dar à grade uma aresta clara e uma lateral escura.
- [ ] **Haste** — aplicar reflexo longitudinal frio, distinguindo o cromo do ferro fosco. Se a face tiver só um texel de largura, distribuir o contraste entre faces.
- [ ] Revisar UVs, orientação e densidade de um texel por pixel. Aprovar com luz diurna e em sombra, de perto e a quatro blocos. Não introduzir sangramento do atlas ou costuras entre peças.

## 5 · Dar peso ao toque e controlar o vapor

- [ ] Comparar `C3.png` com `C10.png`. Preservar o curso de 2 px e testar a leitura da guia e do batente antes de mudar a velocidade. Fazer o impacto coincidir com o início do toque e amortecer o retorno.
- [ ] Comparar com a oscilação atual de ±0,6° e expansão de até 2%. Testar primeiro um recuo curto mais legível e uma vibração direcional decrescente. Evitar aparência elástica e repetir a prova da luva. Conferir com e sem tremor de câmera.
- [ ] Em `A14.png`, a nuvem cobre a grade. Afastar o anel inicial para além da borda e reduzir a sobreposição das partículas, preservando o centro aberto. Na sustentação, manter pulsos leves. Em `B66.png`, reduzir a descarga lateral até que o jato tenha origem identificável no bocal.
- [ ] Conferir os emissores em movimento. Hoje as partículas usam os pontos de repouso rotacionados pela orientação do bloco. Se a nova boca se deslocar visivelmente, acompanhar a transformação da campânula. Manter o escape preso ao corpo.
- [ ] Aprovar quando o ataque, a sustentação e a despressurização forem distintos sem esconder o mecanismo, inclusive em toques curtos e repetidos.

## Execução e validação futura

1. Alterar a função `ship_foghorn()` em [build_horns.py](../../blockbench/tools/build_horns.py). Isolar novos tratamentos de textura em variantes usadas só por esta horn. Gerar com `python blockbench/tools/build_horns.py ship_foghorn`. Conferir o BBModel, os JSONs estáticos, parciais e item, os atlas e a ficha. Evitar a regeneração global.
2. Conferir pivôs e emissores em [ShipFoghornAnimator.java](../../src/main/java/com/radaeli/create_horns/client/anim/ShipFoghornAnimator.java) e restringir ajustes de vapor à rotina da Foghorn em [HornParticles.java](../../src/main/java/com/radaeli/create_horns/client/render/HornParticles.java). Atualizar a prévia animada se a pose mudar.
3. Rodar o build e repetir as vistas da referência com a skill `$create-horn-visuals`. Verificar quatro orientações, item, transição entre blocos, Flywheel e renderização alternativa quando disponível. Registrar testes pendentes.
4. Apresentar pares antes/depois para a frente, o perfil, a traseira e o retorno, além do ciclo completo. Conferir o diff contra o estado inicial e preservar as mudanças de áudio já presentes. A aprovação visual fica com o usuário.

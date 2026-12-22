# Classic Klaxon · polimento visual

## Proposta aprovada para a prévia

Dar um pouco mais de visibilidade ao rotor sem aumentar a silhueta de 9 × 12 × 14 px. Recuar a face interna do tambor de ferro de Z 13 para 13,5. A janela passa de 2 para 2,5 px. Centralizar quatro pás de cobre em Z 11,75–12,75, ampliar o diâmetro de 6 para 6,5 px e iluminar discretamente as pontas contra o interior escuro. Esta medida substitui o primeiro teste de Z 11,5–12,5 proposto abaixo.

Preservar o diâmetro da carcaça, as quatro barras, o terminal, a corneta, os pivôs, os efeitos e os tempos. Ajustar o latão e as fendas, liberar o vão na seleção e rever a junta durante o toque. A colisão continua igual à da original.

## Diagnóstico inicial

**A boca quadrada já funciona. O motor é a parte que mais vale testar.** Na [perspectiva](../../runs/klaxon_horn-review/diag01/principal.png), as duas fendas pretas da placa de latão chamam mais atenção que o rotor de cobre. De perfil, é a janela entre as placas que distingue esta buzina de uma corneta passiva. A primeira comparação proposta é abrir espaço visual para as pás. O defeito de interação mais claro é a seleção no vazio sob o pescoço.

[Galeria local](../../runs/klaxon_horn-review/diag01/index.html) · [Cinco toques em vídeo](../../runs/klaxon_horn-review/diag01/ciclo.mp4) · [Ficha do modelo](../models/klaxon_horn.md) · [Medições no cliente](../../runs/klaxon_horn-review/diag01/verificacao.txt)

## Original no jogo

Rodada de 21/12/2026 com a malha de `f68d890`, mod 0.2.0, Minecraft 1.21.1, NeoForge 21.1.236 e Create 6.0.10, com Flywheel ativo e sem shaders externos. Apenas o original `klaxon_horn` foi analisado. Para repetir a montagem, colocar o bloco na face norte de uma Andesite Casing.

```mcfunction
/give @s create_horns:klaxon_horn
```

Na [bancada a quatro blocos](../../runs/klaxon_horn-review/diag01/bancada.png), a **Hand Crank** à esquerda serve de referência para uma peça mecânica pequena com espaço livre em torno do eixo. A **Mechanical Pump** à direita permite comparar duas saídas quadradas de metal. A bomba tem uma borda de cobre mais larga e tons progressivamente mais escuros até o fundo. A Klaxon se separa bem pelo latão claro, pela borda fina e pelo fundo quase preto. De frente, o aro esconde quase todo o motor. A [vista oblíqua](../../runs/klaxon_horn-review/diag01/painel.png) devolve o comprimento da corneta e deixa claro para onde ela aponta.

Na [barra rápida](../../runs/klaxon_horn-review/diag01/contexto.png) e no [inventário](../../runs/klaxon_horn-review/diag01/inventario.png), o vão entre a boca e o motor ajuda a reconhecer o item. Preservar essa separação, a boca de 8 × 8 px com abertura de 6 × 6 e profundidade de 2 px, o colar de cobre, a gaiola aberta e o terminal superior. O feedback sobre excesso de modelagem e seleção genérica se refere ao catálogo. Nesta inspeção, o excesso de detalhes se concentra no motor. A paleta e a silhueta combinam com os vizinhos do Create.

## 1 · Dar espaço ao rotor dentro da gaiola · alta

- [ ] Comparar as oito pás atuais com quatro pás de cobre no mesmo eixo, mantendo o cubo central, os apoios e as dimensões externas.

**Evidência e impacto.** Nos perfis [esquerdo](../../runs/klaxon_horn-review/diag01/esquerda.png) e [direito](../../runs/klaxon_horn-review/diag01/direita.png), há apenas 2 px de janela entre a placa frontal e o tambor de ferro. O [rotor](../../src/main/resources/assets/create_horns/models/block/klaxon_horn/rotor.json) intercala quatro pás em Z 11–12 e quatro diagonais em Z 11,5–12,5. Nos quadros [C22](../../runs/klaxon_horn-review/diag01/C22.png), [C23](../../runs/klaxon_horn-review/diag01/C23.png) e [C24](../../runs/klaxon_horn-review/diag01/C24.png), o cobre muda de posição, mas as pontas se sobrepõem na projeção lateral. A quatro blocos, entre o [repouso](../../runs/klaxon_horn-review/diag01/E3.png) e o [toque](../../runs/klaxon_horn-review/diag01/E35.png), a variação aparece como pequenos pontos de cobre. O pulso do cone e o ar são sinais mais claros de ativação. A malha tem 14 cubos fixos, nove no cone e nove no rotor. A folga radial mínima calculada entre as pontas e os cantos das barras é de aproximadamente 0,49 px. A sobreposição vista de lado é visual.

**Teste mínimo.** Retirar primeiro as diagonais e centralizar as quatro restantes em Z 11,5–12,5. Isso deixa meio pixel livre de cada lado. Preservar a velocidade e o pivô para isolar o efeito da geometria. A [traseira oblíqua](../../runs/klaxon_horn-review/diag01/traseira.png) mostra também a ponta de latão na lateral do ferro. Da cinta de 9 px, 8 ficam dentro do tambor. Se a ponta continuar parecendo um rebite solto após o ajuste do rotor, testar pintá-la na lateral.

**Aceite.** Nos dois perfis devem alternar cobre e fundo escuro durante o giro. A quatro blocos deve ser possível distinguir o motor parado do motor em movimento mesmo sem olhar as partículas. De perto, conferir a folga das pás em relação às placas e às quatro barras, inclusive na desaceleração. Manter as oito pás se a redução não melhorar a leitura.

## 2 · Unificar o latão e reduzir o contraste das fendas · média

- [ ] Ajustar primeiro as texturas do aro, da expansão e da placa ventilada, mantendo a geometria da boca.

**Evidência e impacto.** Na [boca de frente](../../runs/klaxon_horn-review/diag01/boca.png), as laterais repetem dois tons alternados por seis linhas. No [topo](../../runs/klaxon_horn-review/diag01/topo.png) e na [junta](../../runs/klaxon_horn-review/diag01/junta.png), o brilho recomeça em cada degrau. O [cone exportado](../../src/main/resources/assets/create_horns/models/block/klaxon_horn/cone.json) reutiliza os mesmos UVs nas barras opostas. No [atlas](../../src/main/resources/assets/create_horns/textures/block/klaxon_horn/atlas.png), a face frontal das duas laterais alterna `#E4B763` e `#F7CB6C`. O perfil `tube` também se repete por peça nas faces externas e internas. De perto, o reflexo na borda interna inferior atrai o olhar para o pé da abertura. À distância, o maior contraste concorrente vem das fendas pretas do motor.

**Teste mínimo.** Distribuir um reflexo curto pela parte alta do conjunto, baixar o brilho interno e escurecer gradualmente até o pé do aro. Manter o centro escuro e experimentar um tom de sombra menos profundo nas fendas da placa. Conservar a expansão de 3, 4, 6 e 8 px enquanto os degraus ajudarem a indicar a direção. Evitar acrescentar aros ou grades.

**Aceite.** A boca continua sendo o ponto de maior profundidade percebida junto à bomba. Em ambos os perfis e no topo, o brilho atravessa os degraus sem reiniciar a cada peça. A frente mantém um aro contínuo, sem listras regulares, e o ícone ainda separa motor, colar e boca.

## 3 · Ajustar a seleção com a malha definida · alta

- [ ] Separar placa, motor, pescoço e expansão em volumes simples de seleção, preservando a colisão original.

**Evidência e impacto.** A [caixa em perspectiva](../../runs/klaxon_horn-review/diag01/selecao.png) ocupa X 3–13, Y 2–14, Z 2–16 no norte. Na [mira lateral](../../runs/klaxon_horn-review/diag01/contorno.png), o jogo selecionou a Klaxon em X 13, Y 3,20 e Z 6,34 px. Nesse corte do cone, a geometria só começa em Y 6,5. O raio atravessaria um vão de mais de 3 px abaixo dela. Ao mirar de frente no pé do suporte, o acerto ocorreu em Z 2, embora a placa comece em Z 15. A forma vem de [HornDefinitions](../../src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java), passa pelas seis rotações de [HornShapes](../../src/main/java/com/radaeli/create_horns/content/HornShapes.java) e chega a [HornBlock.getShape](../../src/main/java/com/radaeli/create_horns/content/HornBlock.java).

**Teste mínimo.** Partir do perfil em repouso, com o aro em Z 2–4, a expansão em Z 4–7, o pescoço com colar em Z 7–10, o motor em Z 10–15 e a placa em Z 15–16. Incluir o terminal acessível. Tratar o motor como um conjunto sem seguir pás individuais. A separação entre seleção e colisão precisa ser explícita na futura prévia.

**Aceite.** O raio lateral sob o pescoço atravessa o vazio. A mira continua alcançando o [aro](../../runs/klaxon_horn-review/diag01/aro.png), o motor, o colar e o [pé da placa](../../runs/klaxon_horn-review/diag01/suporte.png) na profundidade correta. Repetir nas seis orientações e conferir o contorno durante o pulso. A passagem do jogador deve permanecer idêntica à original.

## 4 · Preservar o pulso e conferir o encaixe em movimento · baixa

- [ ] Repetir o ciclo após o ajuste do motor. Intervir na junta ou no emissor apenas se surgir uma separação visível.

**Evidência e impacto.** A câmera permanece fixa entre [repouso](../../runs/klaxon_horn-review/diag01/A8.png), [ataque](../../runs/klaxon_horn-review/diag01/A15.png), [sustentação](../../runs/klaxon_horn-review/diag01/A43.png), [soltura](../../runs/klaxon_horn-review/diag01/A65.png) e [repouso final](../../runs/klaxon_horn-review/diag01/A100.png). O cone pulsa em relação à placa fixa e o [leque de ar](../../runs/klaxon_horn-review/diag01/B14.png) sai para a frente sem encobrir o motor. [C2](../../runs/klaxon_horn-review/diag01/C2.png) e [C85](../../runs/klaxon_horn-review/diag01/C85.png) mostram posições diferentes do rotor antes e depois do toque. Na outra lateral, entre [D4](../../runs/klaxon_horn-review/diag01/D4.png), [D28](../../runs/klaxon_horn-review/diag01/D28.png) e [D72](../../runs/klaxon_horn-review/diag01/D72.png), não identifiquei fresta visível, cintilação ou contato das pás com as barras.

**Risco deduzido.** O pescoço termina exatamente na placa em Z 10. O [animador](../../src/main/java/com/radaeli/create_horns/client/anim/KlaxonAnimator.java) inclina o cone em torno de (8, 8, 10) e pulsa a 9 Hz. O [emissor](../../src/main/java/com/radaeli/create_horns/client/render/HornParticles.java) usa a posição de repouso (8, 8, 2) rotacionada pela orientação do bloco. O pulso longitudinal de 6% sobre os 8 px até a boca já desloca a borda em até 0,48 px, sem contar o impulso inicial. A diferença geométrica por si só não justifica mudar as partículas.

**Aceite.** Sem luz atravessando a ligação durante o ciclo, sem salto do rotor ao parar e com os arcos saindo pela abertura. Preservar o pivô do rotor (8, 8, 12), a rotação de até 720°/s, as notas e os tempos de 7, 8 e 14 ticks para ataque, trecho repetido e soltura.

## Cobertura e limites

- **Capturas.** Cliente de desenvolvimento em cópias descartáveis do mundo de teste, luz de meio-dia e 1440 × 960. Estúdio em espectador com FOV de 38°. Painel em FOV de 70°, com passagem em criativo e HUD visível. A primeira sessão forneceu as vistas de estúdio, o painel oblíquo e as sequências A–C. A segunda forneceu D–E, bancada frontal, inventário, seleção e [seis orientações](../../runs/klaxon_horn-review/diag01/index.html#faces). O vídeo reúne 530 quadros em 26,5 s. Arquivos locais em `runs/klaxon_horn-review/diag01/`, fora do Git.
- **Colisão.** Para cada orientação, a caixa de seleção original coincidiu com a de colisão. Em um bloco isolado, 625 posições da caixa do jogador por orientação foram consultadas no mundo. As 3.750 consultas concordaram com a interseção calculada, com 188 posições livres por direção horizontal e 226 por direção vertical. A amostragem não inclui caminhada manual.
- **Movimento.** Um quadro por tick, sem áudio. A amostragem é limitada para avaliar a suavidade do pulso de 9 Hz ou a velocidade aparente das pás. Sem validação do renderizador alternativo, de contraptions ou de sincronismo audiovisual.
- **Escopo.** Diagnóstico do bloco e do ícone originais. Sem mudanças no mod ou criação de prévia. As propostas permanecem em aberto.

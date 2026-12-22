# Bike Bell · plano de polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria Bike Bell (`create_horns:bike_bell`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

**Pontos 1 a 5 concluídos em [NEW Bike Bell](../models/bike_bell.md).** A prévia mantém o som e o mecanismo do original. A cúpula tem uma única faixa cromada acima da aba e o contorno deixa livre o espaço sobre a alavanca. [Comparação no cliente](../../runs/new_bike_bell-review/polish01/index.html) · [Ciclo lado a lado](../../runs/new_bike_bell-review/soft01/ciclo.mp4).

## Comparação no jogo

Coloque a [Bike Bell original](../models/bike_bell.md) e a NEW sobre dois Andesite Casings vizinhos. Na [vista frontal](../../runs/new_bike_bell-review/polish01/front.png), a original fica à esquerda e a NEW à direita. A ordem se inverte na [traseira](../../runs/new_bike_bell-review/polish01/A79.png). A prévia só está disponível por comando, sem receita, aba criativa, drop ou coleta pelo botão do meio.

```mcfunction
/give @s create_horns:bike_bell
```

Na [bancada a quatro blocos](../../runs/bike_bell-review/diag01/bancada.png), a **Hand Crank** à esquerda e a **Analog Lever** à direita oferecem duas referências do Create para controles manuais compactos. A manivela separa a empunhadura do eixo pela altura. A alavanca destaca a haste contra a abertura escura da base. Na Bike Bell, a ponta de latão quase se confunde com a extremidade da manivela, enquanto as faixas claras da cúpula dominam a vista.

A escala e a paleta funcionam no conjunto. A crítica geral ao excesso de modelagem se aplica principalmente à repetição dos degraus. A comparação não indica necessidade de ampliar a campainha ou acrescentar ornamentos. Essas observações são da inspeção, sem atribuir à Bike Bell comentários feitos sobre o catálogo.

## Evidências e limites do diagnóstico original em `d915f51`

[Galeria local](../../runs/bike_bell-review/diag01/index.html) · [Perspectiva](../../runs/bike_bell-review/diag01/principal.png) · [Frente](../../runs/bike_bell-review/diag01/frente.png) · [Traseira](../../runs/bike_bell-review/diag01/traseira.png) · [Topo](../../runs/bike_bell-review/diag01/topo.png) · [Quatro toques](../../runs/bike_bell-review/diag01/ciclo.mp4)

Minecraft 1.21.1, NeoForge 21.1.236 e Create 6.0.10. Sessão `diag01` em cópia descartável, montagem para cima, meio-dia, FOV de 38° e 1440 × 960. São 14 vistas e 420 quadros de animação. O vídeo tem 21 segundos sem áudio, com um quadro por tick. As tomadas A, B, C e D começam em 0, 5,5, 11 e 16 segundos. Os arquivos em `runs/` ficam fora do Git.

Na sessão inicial, o cliente mostrou a montagem vertical e a [barra rápida](../../runs/bike_bell-review/diag01/contexto.png). Nas outras cinco orientações, a conferência se limitou às rotações declaradas. Inventário aberto, uso na mão, passagem do jogador e renderizador alternativo ficaram para a validação da prévia.

**Preservar** o ID original, as seis orientações, o uso na mão, a colisão, as três notas e o toque único de 19 ticks com intervalo de repetição de 9 ticks. As medidas usam 16 px por bloco no modelo orientado para norte.

## 1 · Simplificar a cúpula — prioridade alta

**Evidência** — na [vista oblíqua](../../runs/bike_bell-review/diag01/obliqua.png), quatro camadas cromadas de 6, 5, 4 e 2 px de largura têm 1 px de altura cada. O recuo de meio pixel entre as primeiras camadas cria bordas iluminadas repetidas. Em perspectiva, a cúpula parece uma pilha de placas.

- [x] Testar a fusão dos níveis de 5 e 4 px em uma faixa de 2 px de altura. Manter a aba de 6 px, a tampa de 2 px e o parafuso de latão. Comparar a mesma câmera com o original.
- [x] Conferir os [perfis oeste](../../runs/bike_bell-review/diag01/esquerda.png) e [leste](../../runs/bike_bell-review/diag01/direita.png). Se o centro ficar pesado, testar a malha original com menos contraste nas bordas.
- **Aceite** — a quatro blocos, a cúpula parece uma peça contínua, com aba visível e parafuso central distinto. A silhueta continua baixa e deixa a ponta de latão visível do lado do acionamento.

## 2 · Separar suporte e alavanca — prioridade média

**Evidência** — no [detalhe lateral](../../runs/bike_bell-review/diag01/detalhe1.png), o cubo móvel e o colar fixo têm a mesma seção de 3 × 3 px. O eixo de 2 × 2 px fica encoberto em repouso. No [detalhe da haste](../../runs/bike_bell-review/diag01/detalhe2.png), a ligação com a ponta está visível. A sobreposição com a manivela depende do ângulo.

- [x] Repetir a bancada com a manivela virada para fora antes de alterar a haste. Testar uma sombra de contato entre colar e cubo móvel.
- [x] Verificar se o eixo aparece durante o giro antes de considerar sua remoção. Manter a placa de apoio e a folga sob a alavanca.
- **Aceite** — em repouso, a haste liga visualmente a ponta ao centro. No giro, o apoio permanece fixo, sem frestas nem interseções visíveis com a ponta.

## 3 · Unificar o reflexo do metal — prioridade média

**Evidência** — na [frente](../../runs/bike_bell-review/diag01/frente.png), a faixa clara atravessa boa parte da cúpula. Na [perspectiva](../../runs/bike_bell-review/diag01/principal.png), o reflexo recomeça em cada degrau. O latão se distingue bem do cromado.

- [x] Após definir a silhueta, alinhar a faixa clara entre as faces e reduzir os realces horizontais intermediários. Preservar o contraste na aba inferior e a base escura.
- **Aceite** — comparar frente, topo, perspectiva e ícone. O metal mantém um reflexo legível sem listras repetidas, costuras de UV ou perda de contraste com o latão.

## 4 · Preservar o toque — prioridade de verificação

**Evidência** — no [ciclo](../../runs/bike_bell-review/diag01/ciclo.mp4), A13–A14 mostram a alavanca pressionada, A15 mostra a centelha e A16–A19 mostram o retorno. Do lado oposto, a cúpula esconde a ponta em B9. A ponta aparece em B13 e o brilho em B15 ajuda a comunicar o toque.

- [x] Manter o giro de −45° em torno de (8, 8, 13,5), a mola e a vibração da cúpula em torno de (8, 8, 13). Conferir a centelha no topo em (8, 8, 8) após alterar a malha.
- **Aceite** — em toques isolados e repetidos, o retorno fica visível do lado da haste e o brilho sinaliza o impacto do lado oposto sem cobrir o mecanismo.

## 5 · Ajustar a seleção — prioridade alta, após estabilizar a malha

**Evidência** — a [seleção em perspectiva](../../runs/bike_bell-review/diag01/selecao.png) sobe até a altura do parafuso sobre toda a alavanca. O [topo](../../runs/bike_bell-review/diag01/contorno.png) mostra os cantos vazios ao lado da haste. A caixa de `HornDefinitions.java` vai de (5, 5, 8) a (14, 11, 16). A união dos 11 cubos em repouso ocupa 134 de 432 px³, cerca de 31%. Essa proporção mede volume, sem indicar a frequência de cliques no vazio.

- [x] Aproximar apoio, cúpula e alavanca em repouso por caixas simples. Preservar a colisão original separadamente ao revisar `HornBlock.getShape` e as rotações de `HornShapes`.
- [x] Mirar na ponta, na base, no topo e no ar acima da haste nas seis orientações. Comparar separadamente a passagem do jogador.
- **Aceite** — a ponta e o apoio continuam selecionáveis. A mira passa pelo vazio acima da ponta e a passagem do jogador permanece igual à do original.

## Resultado da prévia

[Galeria comparativa](../../runs/new_bike_bell-review/polish01/index.html) · [NEW em perspectiva](../../runs/new_bike_bell-review/polish01/principal.png) · [Bancada com as duas versões](../../runs/new_bike_bell-review/polish01/deck.png) · [Inventário](../../runs/new_bike_bell-review/polish01/inventory.png)

### 1 a 3 · Silhueta, montagem e materiais

A [comparação frontal](../../runs/new_bike_bell-review/polish01/front.png) mostra a faixa central de 5 × 5 × 2 px. Ela elimina uma borda horizontal e mantém a aba de 6 px, o topo de 2 px e o parafuso de 1 px. Na primeira prévia, o reflexo percorria a parede inteira. A sombra de contato separa o colar fixo do cubo móvel. A malha passou de 11 para 9 cubos. O eixo interno de 2 px ficava coberto mesmo no giro máximo, pois sua diagonal mede 2,83 px dentro do cubo de 3 px.

Na [bancada com a manivela próxima](../../runs/new_bike_bell-review/polish01/context.png), a ponta de latão ainda se projeta contra a extremidade da manivela. [Virando a manivela para fora](../../runs/new_bike_bell-review/polish01/outward.png), a ponta aparece isolada. Mantivemos as dimensões da haste. As duas vistas foram feitas a quatro blocos com Flywheel.

**Ajuste do cromado.** A [comparação das duas texturas da NEW](../../runs/new_bike_bell-review/soft01/comparacao.png) mostra a anterior à esquerda e a atual à direita. Um reflexo curto em dois níveis quebra a repetição das colunas. A aba tem um tom médio contínuo e cantos mais escuros. A geometria e a seleção permanecem iguais. [Bancada](../../runs/new_bike_bell-review/soft01/deck.png) · [Toque com o novo acabamento](../../runs/new_bike_bell-review/soft01/ciclo.mp4).

### 4 · Animação e item

O [vídeo comparativo](../../runs/new_bike_bell-review/polish01/ciclo.mp4) registra 240 quadros em 12 s. São três toques separados por 9 ticks e mais um toque em cada uma das outras três vistas. Compare [A18, pressão](../../runs/new_bike_bell-review/polish01/A18.png), [A20, retorno com centelha](../../runs/new_bike_bell-review/polish01/A20.png) e [A208, perfil](../../runs/new_bike_bell-review/polish01/A208.png). A mola retorna sem abertura visível no apoio. A centelha continua acima do parafuso. O [renderizador alternativo](../../runs/new_bike_bell-review/polish01/fallback.png) também carrega a nova cúpula e o mecanismo.

Na [primeira revisão do item](../../runs/new_bike_bell-review/polish01/maos.mp4), o ajuste de escala evitou que a alavanca saísse da tela na mão esquerda. A rodada seguinte substituiu essa pose pelo apoio na palma.

#### Item em pé e toque com as duas mãos

O [ícone no inventário](../../runs/new_bike_bell-review/grip03/G58.png) usa a montagem para cima. Na [primeira pessoa](../../runs/new_bike_bell-review/grip03/gesto.png), a palma sustenta a placa e a ponta de latão fica voltada para a outra mão. Na [terceira pessoa](../../runs/new_bike_bell-review/grip03/G182.png), o pulso compensa a elevação do braço para manter a base nivelada.

- Um clique no ar inicia o alcance de 4 ticks. A outra mão puxa a alavanca por 2 ticks e o servidor dispara o som ao final da puxada. Soltar durante o alcance ainda completa o primeiro toque. Trocar o item antes da batida cancela o toque pendente.
- Segurar mantém os dois braços elevados. A mão livre acompanha a mola e volta a puxar a cada 9 ticks, respeitando o intervalo mínimo configurado. Soltar encerra as repetições e permite a volta ao repouso.
- Com duas campainhas equipadas, apenas a mão que iniciou o uso sustenta a campainha ativa. A outra guarda o item durante o gesto e volta a exibi-lo ao baixar os braços. O inventário permanece intacto. Em terceira pessoa, as duas ficam de pé [em repouso](../../runs/new_bike_bell-review/grip03/G356.png) e só uma aparece [durante o toque](../../runs/new_bike_bell-review/grip03/G370.png).

[Vídeo da verificação](../../runs/new_bike_bell-review/grip03/gesto.mp4) · [Mão secundária](../../runs/new_bike_bell-review/grip03/G247.png) · [Duas equipadas](../../runs/new_bike_bell-review/grip03/G329.png)

### 5 · Seleção e colisão

[Contorno em perspectiva](../../runs/new_bike_bell-review/bolt01/outline.png) · [Topo](../../runs/new_bike_bell-review/bolt01/above.png) · [Ponta](../../runs/new_bike_bell-review/polish01/paddle.png) · [Vazio acima da ponta](../../runs/new_bike_bell-review/polish01/gap.png)

**Correção do parafuso superior.** Na [primeira prévia](../../runs/new_bike_bell-review/polish01/outline.png), o contorno prolongava a largura da tampa até o topo do parafuso. Agora a [tampa cromada](../../runs/new_bike_bell-review/bolt01/profile.png) mede 2 × 2 × 1 px e o [parafuso de latão](../../runs/new_bike_bell-review/bolt01/bolt.png) tem seleção própria de 1 × 1 × 1 px. O recuo de 0,5 px em cada lado elimina os 3 px³ excedentes. As oito caixas coincidem com os 143 px³ da malha em repouso. O contorno permanece estático durante o toque e a colisão continua com os 432 px³ do original.

Nas seis orientações, o teste de mira com VoxelShape.clip atingiu a ponta, o apoio e o topo e passou pelo vazio acima da ponta. Um teste geométrico separado cobriu também o vazio sobre a haste. O teste no mundo comparou as caixas de colisão e deslocou o volume do jogador por 41 posições por orientação. Em todas as seis direções, 23 posições ficaram livres e 18 ocupadas em cada versão. Nenhuma das 246 comparações divergiu. A galeria inclui as seis montagens.

### Validação e limites

O build com Java 21 inclui cinco testes de compatibilidade com Loconautics e três testes de ciclo da campainha. Estes verificam o atraso até a batida, a repetição sem alternância e o cancelamento ao trocar de item. A validação visual usou o cliente integrado. A sincronização entre dois clientes permanece sem teste. As capturas são locais, em 1440 × 960, sem áudio. A comparação do bloco usa FOV de 38°, a primeira pessoa usa 70° e a terceira usa 32°. O modelo original, os arquivos de áudio, as notas e as receitas permanecem intactos.

A NEW continua separada. A promoção para o ID original depende de solicitação explícita.

# Jericho: modos Redstone e Velocidade

A Jericho é a única buzina com seleção de modo, na tela de afinação. O modo é salvo com a afinação e copiado pela Prancheta. Sirenes já colocadas em mundos ficam em Redstone, que é o padrão.

- **Redstone:** toca pelo sinal, como as outras buzinas, com os três tipos de toque.
- **Velocidade:** toca pelo movimento de um veículo do Aeronautics (Sable), e o redstone arma e desarma.

A escolha só aparece quando há um mod que faz veículos de blocos, hoje o Sable no NeoForge 1.21.1. Sem ele, inclusive no 1.20.1, a sirene toca sempre pelo redstone, mesmo que tenha sido salva em Velocidade.

## Modo Velocidade

- **Redstone** só arma e desarma. A força do sinal não importa.
- **Velocidade** é medida como no Velocity Sensor do Aeronautics: deslocamento do bloco no último tick, projetado no eixo da sirene, que se inclina com o veículo. Num mergulho, a velocidade inteira conta. Voar de ré não conta.
- **Toque** começa em 15 blocos/s e sobe em 15 níveis iguais até 35, equivalente ao sinal 15 no Expressivo. Já tocando, só para abaixo de 14, para não ligar e desligar na borda. O tipo de toque escolhido fica guardado para o modo Redstone.
- **Hélice** gira com o vento também desarmada, até 256 RPM em 35 blocos/s.
- **Obstrução:** os 4 blocos em volta da hélice e os 16 à frente precisam estar livres. Lajes, painéis e blocos inteiros obstruem. Cercas, alavancas e links de redstone não.
- Os óculos de engenheiro mostram o modo, se está armada, a velocidade e a obstrução.
- Clique, tecla `H`, apito de trem e contraptions do Create não a tocam neste modo.

## Quando a obstrução é checada

Uma vez quando o veículo passa de 2 blocos/s, e de novo só se um bloco vizinho ou o sinal mudar, no máximo uma vez por segundo. Isso cobre montagem, recarga do mundo e bloco colocado depois ao lado.

Não cobre: bloco posto longe da sirene durante o voo (vale na próxima partida ou ao rearmar), sala fechada com mais de 16 blocos livres à frente, terreno e outros veículos.

## Onde ajustar

| O quê | Onde |
|---|---|
| 15, 35 e a folga de 1 bloco/s | `WindCurve` |
| Girar desarmada, alcance da obstrução, suavização | `WindSirenBlockEntity` |
| Rotação máxima e perda de giro | `JerichoSirenAnimator` |
| Modelo | `jericho_siren()` em `blockbench/tools/build_horns.py` |

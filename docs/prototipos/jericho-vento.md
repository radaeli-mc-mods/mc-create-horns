# Jericho a vento (protótipo)

Bloco `create_horns:jericho_siren_prototype`, só no NeoForge 1.21.1. Não tem receita: use a aba criativa ou `/give @s create_horns:jericho_siren_prototype`. A Jericho original não muda.

## Comportamento

- **Redstone** só arma e desarma. A força do sinal não importa.
- **Velocidade** é medida como no Velocity Sensor do Aeronautics: deslocamento do bloco no último tick, projetado no eixo da sirene, que se inclina com o veículo. Num mergulho, a velocidade inteira conta. Voar de ré não conta.
- **Toque** começa em 15 blocos/s e sobe em 15 níveis iguais até 35, equivalente ao sinal 15. Já tocando, só para abaixo de 14, para não ligar e desligar na borda.
- **Hélice** com o dobro do tamanho. Gira com o vento também desarmada, até 256 RPM em 35 blocos/s.
- **Obstrução:** os 4 blocos em volta da hélice e os 16 à frente precisam estar livres. Lajes, painéis e blocos inteiros obstruem. Cercas, alavancas e links de redstone não.
- Os óculos de engenheiro mostram se está armada, a velocidade e a obstrução.
- Clique, tecla `H`, apito de trem e contraptions do Create não a tocam.

## Quando a obstrução é checada

Uma vez quando o veículo passa de 2 blocos/s, e de novo só se um bloco vizinho ou o sinal mudar, no máximo uma vez por segundo. Isso cobre montagem, recarga do mundo e bloco colocado depois ao lado.

Não cobre: bloco posto longe da sirene durante o voo (vale na próxima partida ou ao rearmar), sala fechada com mais de 16 blocos livres à frente, terreno e outros veículos.

## Onde ajustar

| O quê | Onde |
|---|---|
| 15, 35 e a folga de 1 bloco/s | `WindCurve` |
| Girar desarmada, alcance da obstrução, suavização | `WindSirenBlockEntity` |
| Rotação máxima e perda de giro | `WindSirenAnimator` |
| Definição do bloco | `HornPrototypes` |
| Modelo da hélice, loot | `targets/1.21.1/neoforge/src/prototype/resources` |

O modelo foi gerado ampliando o da Jericho, sem fonte no Blockbench. Os pixels da hélice ficam maiores que os do corpo.

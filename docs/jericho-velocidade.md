# Jericho: modos Redstone e Velocidade

A Jericho é a única buzina com seleção de modo, na tela de afinação. O modo é salvo com a afinação e copiado pela Prancheta. Sirenes já colocadas em mundos ficam em Redstone, que é o padrão.

- **Redstone:** toca pelo sinal, como as outras buzinas, com os três tipos de toque.
- **Velocidade:** toca pelo movimento de um veículo do Aeronautics (Sable), e o redstone desarma ou arma.

A escolha só aparece quando há um mod que faz veículos de blocos, hoje o Sable no NeoForge 1.21.1. Sem ele, inclusive no 1.20.1, a sirene toca sempre pelo redstone, mesmo que tenha sido salva em Velocidade.

## Modo Velocidade

- **Redstone:** por padrão, a sirene fica armada e o sinal a desarma. Um botão na tela, visível só neste modo, inverte isso: ela fica desarmada e o sinal a arma. A força do sinal não importa. A escolha fica salva na sirene, também ao ir para o modo Redstone e voltar, e a Prancheta a copia.
- **Velocidade** é medida como no Velocity Sensor do Aeronautics: deslocamento do bloco no último tick, projetado no eixo da sirene, que se inclina com o veículo. Num mergulho, a velocidade inteira conta. Voar de ré não conta.
- **Toque** começa em 15 blocos/s e sobe em 15 níveis iguais até 35, equivalente ao sinal 15 no Expressivo. Já tocando, só para abaixo de 14, para não ligar e desligar na borda. O tipo de toque escolhido fica guardado para o modo Redstone.
- **Hélice** gira com o vento também desarmada, até 256 RPM em 35 blocos/s.
- **Blocos em volta** não atrapalham: ela toca em qualquer lugar do veículo.
- **Alcance:** 448 blocos em linha reta, contando a altura. Acima de 320, o Sable não envia o veículo ao cliente, e o servidor manda a posição e a força do som. Sem ninguém a bordo, o Sable descarrega o veículo quando ele sai da distância de simulação dos jogadores (na horizontal), e o som para.
- **Câmera:** é a única Colossal que não a faz tremer, em nenhum modo, porque o piloto fica ao lado dela o mergulho todo.
- Os óculos de engenheiro mostram o modo, se está armada e a velocidade.
- Clique, tecla `H`, apito de trem e contraptions do Create não a tocam neste modo.

## Onde ajustar

| O quê | Onde |
|---|---|
| 15, 35 e a folga de 1 bloco/s | `WindCurve` |
| Girar desarmada, suavização | `WindSirenBlockEntity` |
| Rotação máxima e perda de giro | `JerichoSirenAnimator` |
| Modelo | `jericho_siren()` em `blockbench/tools/build_horns.py` |

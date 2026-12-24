# Jericho • Estudo 01

**Prioridade 1 de 3** na próxima rodada de desenvolvimento.

## Modelo final

Bloco `create_horns:jericho_siren`, com som sintetizado. [Contrato do rig](../models/jericho_siren.md) · [Prévia](../models/previews/jericho_siren.png)

- **Montagem.** Placa de 6 × 8 em Z 15–16. De frente, some atrás do tambor e as pás dominam o contorno.
- **Janela.** Quatro postes de 1 × 1 deixam 3 px livres em Z 8–11, com o rotor de cobre à vista dos dois lados. O aro ficou menos brilhante que as pontas das pás.
- **Hélice.** 22,5° em repouso, já aplicados na malha. Pivô (8, 8, 2), raio 7,28 e folga de 0,72 até a borda do bloco. O rotor passa a mais de 0,24 dos postes.
- **Movimento.** Segue o tom da sirene, até 256 RPM. No Expressivo, o pico é proporcional ao sinal de redstone. Para junto com o som, em meia-volta, e fica nessa pose: o contorno é igual ao do repouso, mas os pixels do eixo não são.
- **Emissão.** (4, 8, 9,5) e (12, 8, 9,5), para os lados.
- **Interação.** O contorno é desenhado sobre a hélice parada, com a mesma inclinação dela, e some da hélice enquanto ela gira (`DrawnShape`). A área clicável continua feita de caixas retas, escalonadas nas pás. A colisão cobre tambor e cubo, e as pás ficam livres.

Falta conferir em veículo em movimento, com dois clientes e sem Flywheel.

## Refinamento V2

Plano que orientou o modelo final. As escolhas estão na seção anterior.

[Plano comum](../concepts/refinamento.md) · [Comparação com o Classic Klaxon](klaxon_horn.md)

1. **Silhueta e montagem.** A V1 tem uma placa de 6 × 10 atrás do tambor de 8 × 8. Na vista frontal, a placa aparece acima e abaixo da carcaça.
   - [ ] Comparar a placa atual com uma de 6 × 8, centrada, mantendo Z 15–16 e o mancal. Na lateral de uma aeronave, exigir uma ligação contínua à estrutura. De frente, as pás devem dominar o contorno. Preservar o vão de ventilação lateral ao simplificar as colunas.
2. **Hélice.** O grupo já contém o ângulo de 24° em repouso. Aplicar esse deslocamento uma única vez na exportação ou no animador.
   - [ ] Preservar o pivô (8, 8, 2) e manter o conjunto de pás, cubo e porca em uma única peça móvel. Comparar com a hélice do Encased Fan pela relação entre centro e pás. Não aumentar o raio antes de verificar a folga de 0,72. Percorrer uma volta e conferir também aceleração e retorno sem salto. A tampa e a carcaça permanecem fixas.
3. **Leitura e interação.** A ponta de latão e o aro concorrem por atenção.
   - [ ] Testar o aro menos brilhante sem alterar a geometria. Conferir a 4 blocos se a ponta indica o giro. Para a mira, aproximar as duas diagonais em repouso com caixas escalonadas e manter os quadrantes vazios livres. Comparar uma colisão de placa, tambor e cubo central com a passagem real junto às pás.

## Evidência da V1

[Modelo Blockbench](../concepts/jericho/v01.bbmodel) · [Visualizador](http://127.0.0.1:18746/concepts/viewer.html#jericho/v01) · [GitHub #24](https://github.com/radaeli-mc-mods/mc-mods-issues/issues/24)

Protótipo da oficina para Minecraft 1.21.1. A primeira referência do cartão orienta a escolha de duas pás e a janela lateral. A segunda dá contexto de montagem. A placa traseira ocupa Z 15–16 e o eixo aponta para norte, conforme a convenção da Classic Klaxon. O ventilador do Create 6.0.10 serviu de referência para a proporção entre o cubo central e a hélice.

1. **Silhueta.** A V1 separa Fixação, Sirene e Hélice em 33 cubos. Na vista de três quartos, a posição inicial da pá ocultava parte da janela. O repouso a 24° mantém o vão lateral visível. Conferir em uma montagem no veículo antes de decidir a proporção final.
2. **Materiais.** O atlas da Classic Klaxon fornece andesito, ferro, latão e cobre. O primeiro recorte de UV das pás repetia os rebites da placa. A revisão usa uma área contínua com as pontas de latão para acompanhar o giro.
3. **Folga.** O centro da hélice fica em (8, 8, 2). O raio máximo de 7,28 deixa 0,72 unidade até o limite do bloco. As pás terminam em Z 3 e a tampa começa em Z 5. Apenas o eixo chega ao cubo central. O giro no visualizador é ilustrativo. O arquivo preserva a posição de repouso e o pivô.

Foram verificados o encaixe entre os cubos, os limites de UV, a ausência de sobreposição, as cinco vistas, o controle de giro e a integridade do download. A prévia é externa ao jogo. Abertura no Blockbench, renderização no Minecraft, seleção, colisão e comportamento sonoro ficam pendentes.

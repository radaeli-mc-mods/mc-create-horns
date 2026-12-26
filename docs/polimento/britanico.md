# Britânico • Estudo GWR 01

**Prioridade 3 de 3** na próxima rodada de desenvolvimento.

## Modelo final

Bloco `create_horns:british_whistle`, com som sintetizado. [Contrato do rig](../models/british_whistle.md) · [Prévia](../models/previews/british_whistle.png)

- **Par.** Grave de 6 px em X 5 e agudo de 4 px em X 13, com vão de 3. A 29° restam 1,17. As alturas continuam 16 e 13.
- **Base.** Placa de cobre de 14 × 8 e caixa escura de 12 × 4 por cima. O degrau ajuda a separar a montagem da caldeira.
- **Bocas.** Cada campânula fica 2 px acima da própria concha de latão.
- **Movimento.** A alavanca entre os tubos tem pivô (9,5, 8, 14) e curso de 24°. Com o vapor, cada campânula sobe 0,25 px e treme em torno do pé da haste, a grave mais devagar (±0,8°) e a aguda mais depressa (±1,1°). No Expressivo, o tremor segue a pressão.
- **Emissão.** Frente e verso das duas fendas.
- **Interação.** Seleção igual à malha, com o vão entre os tubos livre. A colisão usa três caixas.

A linha dos tubos segue um eixo fixo no chão, como no Transatlântico. Falta conferir em veículo, com dois clientes e sem Flywheel.

## Refinamento V2

Plano que orientou o modelo final. As escolhas estão na seção anterior.

[Plano comum](../concepts/refinamento.md) · [Comparação com o Multi-Tone Steam Whistle](steam_chime_whistle.md)

1. **Proporção do par.** A V1 tem 2 unidades livres entre os tubos, reduzidas a 0,29 na projeção a 29°.
   - [ ] Manter o grave no centro X 5 e deslocar todo o grupo agudo de X 12 para X 13, incluindo o pivô. Isso abre um vão de 3 sem alterar a placa. Conferir se a borda do agudo em X 15 ainda parece apoiada. Comparar os dois lados em três quartos e preservar as alturas 13 e 16.
2. **Conchas e base.** A combinação de sapata de ferro e placa de cobre ocupa duas unidades de altura.
   - [ ] Depois do teste de espaçamento, comparar a base atual com uma placa única de duas unidades, pintando a divisão. Manter o degrau se ele ajudar a distinguir a montagem sobre a caldeira. Usar a boca do Steam Whistle pequeno do Create como referência de contraste. As duas aberturas de 2 unidades devem continuar legíveis sem partículas.
3. **Leitura ferroviária e interação.**
   - [ ] Comparar com o Clássico e o apito triplo do mod no inventário e no teto de uma locomotiva. A dupla deve ser identificável pelas alturas, porcas e conchas. Manter o conjunto rígido e ensaiar vapor em cada boca. Testar seleção em cada tubo e no vão acima da placa, sem fechar o espaço com uma caixa única.

## Evidência da V1

[Modelo editável](../concepts/britanico/v01.bbmodel) · [Pedido original](https://www.youtube.com/watch?v=71wm8rYBcTk&lc=UgxnpP3E_PSeS5CAept4AaABAg) · [GitHub #20](https://github.com/radaeli-mc-mods/mc-mods-issues/issues/20)

Protótipo da oficina para Minecraft 1.21.1. As duas fotos da Great Western Railway no cartão orientam a diferença de diâmetro, os centros expostos e os encaixes independentes. A segunda orienta a placa comum. O modelo tem três grupos editáveis, Montagem, Agudo e Grave.

1. **Silhueta.** Os tubos de 4 e 6 unidades terminam nas alturas 13 e 16. As conchas ficam duas unidades abaixo das campânulas, com haste de ferro no vão. A abertura física segue a leitura da boca do Steam Whistle pequeno do Create 6.0.10. Na próxima rodada, conferir se as duas bocas continuam legíveis a quatro blocos.
2. **Materiais.** A v01 reutiliza o atlas incorporado do Multi-Tone Steam Whistle. O latão domina as duas campânulas. A placa e as porcas usam cobre. O recorte UV da placa foi ajustado após a inspeção superior para evitar marcas junto às bases.
3. **Verificação.** 23 cubos, 580 células ocupadas, volume externo 14 × 16 × 8. A malha forma um conjunto conectado, sem interpenetrações, dentro de um bloco. Foram conferidos os UVs, os grupos, as cinco vistas do visualizador e a integridade do download. Faltam validação no Blockbench e inspeção no Minecraft. Seleção, colisão, movimento e sons ficam fora deste estudo.

Para abrir a oficina a partir da raiz, execute `node docs/oficina-horns.cjs` e acesse [o estudo](http://127.0.0.1:18746/concepts/viewer.html#britanico/v01). Para uma nova iteração, salve outro arquivo em `docs/concepts/britanico/` e acrescente sua versão à lista `prototypes[1]` da oficina. O visualizador atual lê cubos alinhados aos eixos com um atlas incorporado.

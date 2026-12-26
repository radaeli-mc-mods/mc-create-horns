# Transatlântico • Estudo 01

**Prioridade 2 de 3** na próxima rodada de desenvolvimento.

## Modelo final

Bloco `create_horns:ocean_liner_whistle`, com som sintetizado. [Contrato do rig](../models/ocean_liner_whistle.md) · [Prévia](../models/previews/ocean_liner_whistle.png)

- **Separação.** Centro de 6 × 6 e laterais de 3 × 3, em X 0–3 e 13–16. O vão projetado a 29° passou de −0,58 para 0,05. As laterais não têm chanfro, para não parecerem hastes. A 45° ainda há sobreposição de 1,06, resolvida pelas alturas.
- **Peso.** Coletor escuro de 15 × 2 × 2 sobre caixa de cobre e flange de 8 × 8. Cada campânula tem concha própria.
- **Movimento.** A alavanca tem pivô (8, 5,5, 13) e curso de −20°. O limite antes de tocar o convés é −24°. Com o vapor, cada campânula sobe 0,25 px e treme em torno do pé da haste, da central (±0,75°, mais lenta) à menor (±1,3°, mais rápida). No Expressivo, o tremor segue a pressão.
- **Emissão.** Frente e verso do tubo central e lado externo de cada lateral.
- **Interação.** Seleção igual à malha. Os canais entre os tubos ficam livres na mira. A colisão usa cinco caixas.

Um bloco bastou para ler três tubos a quatro blocos ou mais. A linha dos tubos segue um eixo fixo no chão, porque o bloco só guarda a direção da face. Falta conferir em veículo, com dois clientes e sem Flywheel.

## Refinamento V2

Plano que orientou o modelo final. As escolhas estão na seção anterior.

[Plano comum](../concepts/refinamento.md) · [Comparação com o Multi-Tone Steam Whistle](steam_chime_whistle.md)

1. **Separação da tríade.** Os tubos laterais ocupam X 0–4 e 12–16. O central ocupa X 5–11. A 29°, cada lateral se sobrepõe ao centro em 0,58 unidade na projeção horizontal.
   - [ ] Manter o tubo central de 6 × 6 e as três alturas. Testar laterais de 3 × 3 em X 0–3 e 13–16, centradas em Z 8. Realinhar conchas, hastes e pés com os novos centros. Conferir se o chanfro deixa uma face frontal larga o suficiente. Se o tubo parecer uma haste, reduzir o chanfro antes de aumentar a escala.
2. **Peso naval.** O distribuidor mede 14 × 2 × 2 e sustenta as três campânulas.
   - [ ] Avaliar a largura do coletor em perfil junto a uma chaminé. Só engrossar a conexão se o suporte parecer frágil. Manter as três bocas abertas e a cinta central visível. Comparar com o apito triplo do mod, que agrupa os tubos numa concha comum. O Transatlântico deve ser reconhecível pelo coletor e pelas três conchas separadas.
3. **Decisão de escala e interação.**
   - [ ] Conferir de frente e a ±29° se três tubos são contáveis a quatro blocos. Se faltarem presença ou separação, comparar uma alternativa de dois blocos em estudo separado antes de escolher uma montagem grande. Manter as campânulas fixas. Testar vapor nas três fendas sem cobrir o topo central. Na mira, preservar os canais entre tubos e o espaço sob as extremidades do coletor.

## Evidência da V1

[Blockbench](../concepts/transatlantico/v01.bbmodel) · [Visualizador](http://127.0.0.1:18746/concepts/viewer.html#transatlantico/v01) · [GitHub #21](https://github.com/radaeli-mc-mods/mc-mods-issues/issues/21)

Protótipo da oficina para Minecraft 1.21.1. A V1 usa 29 cubos e o atlas do Multi-Tone Steam Whistle.

1. **Silhueta.** A réplica do conjunto do Titanic orienta o coletor comum e o tubo central mais largo. A foto do Queen Mary serve como referência de implantação em altura.
2. **Materiais e mecanismo.** Os três apitos de latão atingem 11, 16 e 13 unidades de altura. O coletor escuro destaca os encaixes de cobre. A montagem é estática.
3. **Próxima revisão.** Ver se os três tubos continuam distintos no convés e se a largura de um bloco basta para comunicar a escala.

Conferidos na oficina o encaixe dos cubos, os limites de um bloco, as vistas ortográficas e o download. O arquivo contém a malha em repouso. A inspeção no Blockbench e no Minecraft e a definição de seleção, colisão e som ficam para outra etapa.

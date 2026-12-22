---
name: create-horn-visuals
description: >-
  Diagnosticar, planejar e implementar o polimento visual de uma buzina por vez em Create Horns. Comparar o original e a prévia new_ lado a lado no Minecraft. Use para inspeção in-game, excesso de modelagem, estilo Minecraft/Create, malha, UVs, texturas, VoxelShapes, animações e partículas. Para produção de áudio use create-horn-sfx.
---

# Revisão visual de uma horn

Toda análise inicial ou diagnóstico visual inclui um relatório individual salvo em `docs/polimento/<id>.md`, mesmo sem pedido explícito de arquivo. Use o ID original, inclusive ao revisar uma prévia. Só altere o mod quando solicitado e limite o trabalho à horn e aos pontos escolhidos. Preserve alterações anteriores, inclusive áudio e timings.

## Regra de polimento e promoção

- Use `<id>` para a horn original e `new_<id>` para a prévia. Ao implementar o primeiro ajuste, crie a prévia a partir do original. Se já existir, continue nela, preservando o progresso. Nunca recrie a prévia por cima do trabalho anterior nem duplique o prefixo.
- Durante todo o polimento, altere exclusivamente a prévia. Mantenha o bloco original disponível e inalterado para comparação no mesmo mundo. Isso vale também para pedidos que mencionem só o nome da horn ou um ponto do plano.
- **Nunca promova sem solicitação explícita do usuário para substituir o original pela prévia daquela horn**, como “tombe a nova Ship Foghorn”. Aprovação visual, conclusão do plano, testes, commit ou release não autorizam a troca. Sem esse pedido, mantenha os dois blocos.
- Na promoção solicitada, transfira o resultado para o ID original, preservando mundos, receitas e progressão. Confira a geração e o funcionamento pelo ID original. Considere referências existentes ao ID de teste antes de removê-lo.

## Identificar e capturar

1. Resolva o nome ou apelido pelo catálogo, idiomas e `HornDefinitions.java`. Confira montagem em `ShowcaseScenes.java`, modo de toque, duração, pivôs e emissores em `docs/models/<id>.md`, geometria exportada e animador em uso. Verifique o estado inicial do Git.
2. Siga [captura no cliente](references/captura.md) se precisar de novas imagens. Para planejar a partir de uma inspeção recente, reutilize evidências que ainda representem a versão atual. Identifique claramente prévias offline.
3. Inspecione PNGs originais em perspectiva, frente, perfil dos dois lados, topo, traseira acessível e detalhes. Compare repouso, ataque, sustentação quando aplicável e retorno quadro a quadro. Diferencie movimento da câmera e das peças. Confira o uso na mão se fizer parte do pedido.

## Direção artística e feedback do lançamento

Priorize uma silhueta reconhecível, poucos volumes funcionais, materiais legíveis e movimento com propósito. Antes de sugerir mais peças, identifique o que pode ser removido, fundido ou representado na textura sem perder função, profundidade ou identidade.

Use os comentários como hipóteses a verificar em cada horn. No arquivo local `comments-71wm8rYBcTk.jsonl`, quatro comentários criticaram modelos ou texturas do catálogo. Dois apontaram excesso de modelagem, um deles também criticou a distância estética em relação ao Minecraft e ao Create e as caixas de seleção genéricas. Consulte [a crítica sobre modelagem](https://www.youtube.com/watch?v=71wm8rYBcTk&lc=Ugx-vWt0mDGYcfncqDN4AaABAg) e [a crítica sobre estilo e contorno](https://www.youtube.com/watch?v=71wm8rYBcTk&lc=UgxM0FBvxTwg1cmzYs94AaABAg) quando precisar da formulação original. São sinais qualitativos, sem evidência de consenso.

Ao citar feedback, distinga crítica à horn específica, crítica ao catálogo, pedido de recurso e interpretação própria. Não conte respostas do autor como opiniões independentes. A brincadeira sobre vapor da Ship Foghorn mostra que o efeito chama atenção. Ela não pede redução. Pedidos de afinação, duração, alimentação ou variantes e percepção de volume ficam separados do diagnóstico visual.

### Brilhos e transições sutis

- Trate cada superfície contínua como uma peça única, mesmo quando o modelo a divide em barras, anéis ou degraus. Mantenha uma base estável, um brilho curto e localizado no lado iluminado e uma transição suave para a sombra. Reserve o contraste forte para cavidades, contatos e mudanças de material.
- Evite listras claras e escuras alternadas, reflexos repetidos em cada cubo e ruído de dithering em faces pequenas. No gerador, confira se o perfil `tube` reinicia nas emendas. Para aros segmentados, distribua o reflexo pelo conjunto, alinhe os tons nas quinas e escureça discretamente o interior. Preserve o pixel art sem borrar a textura.
- Antes de aprovar, examine frente, dois perfis, topo, movimento e ícone na escala do jogo. Se aparecerem faixas regulares ou costuras, ajuste a textura da prévia e repita a comparação. Use a corneta de `bulb_horn` e a cúpula de `bike_bell` como referências.

## Comparar em contexto

1. Escolha um ou dois blocos originais do Create instalado com função, escala ou materiais comparáveis. Por exemplo, Steam Whistle para a abertura, Fluid Tank para um reservatório ou Mechanical Pump para conexões. Explique a escolha. Compare proporções, quantidade de camadas, espessuras, paleta, bordas e densidade de detalhes, sem copiar os assets.
2. Além do estúdio, observe a horn instalada junto às referências em uma construção plausível. Use a mesma iluminação, distância e campo de visão. Confira a cerca de quatro blocos e no inventário antes de ampliar detalhes. Verifique se a função e a direção da saída continuam claras, se o mecanismo principal se destaca e se o conjunto combina com os blocos vizinhos.
3. A captura padrão usa espectador e HUD oculto. Para as vistas de contexto e seleção, faça uma passagem complementar na cópia de teste, em criativo com HUD visível e mira na peça. Adapte somente o diretor temporário ou use o cliente manualmente. Registre como pendente qualquer vista não obtida.

## Procurar problemas em ordem de leitura

- **Excesso de modelagem** — identifique onde cintas, degraus, barras, rebites ou suportes disputam atenção, viram ruído à distância ou escondem a peça principal. Aponte a função de cada volume questionado. Prefira remover redundâncias, fundir volumes ou pintar detalhes planos. Reserve geometria para mudanças visíveis de contorno, encaixes, cavidades e peças móveis. Não imponha uma cota de cubos nem suavize toda forma quadrada.
- **Texturas** — verifique se os materiais se separam em escala de jogo. Observe contraste local, direção da luz, repetição, ruído e coerência com as referências. Evite trocar excesso de malha por excesso de grafismos. Teste se uma borda simples ou sombra de contato resolve antes de propor outra camada física.
- **Seleção e colisão** — compare o contorno ao mirar nas extremidades, nos vazios e no suporte. Confira `HornDefinitions.java`, `HornShapes.java` e `getShape` em `HornBlock.java` ou `LargeHornBlock.java`. Inspecione as orientações suportadas e as duas metades quando aplicável. Busque aproximações simples dos volumes principais, sem reproduzir cada rebite. Teste a passagem do jogador separadamente. Uma imagem do contorno só comprova a seleção. Alterações de colisão exigem escopo explícito.
- **Animação e efeitos** — confira se o movimento comunica a função e se as partículas deixam o mecanismo legível no instante decisivo. Considere origem, trajetória e duração antes de alterar a quantidade. Preserve efeitos marcantes quando não interferirem na leitura.

## Avaliar e planejar

- Julgue reconhecimento pela silhueta, proporções, massa, apoios e função das peças. Verifique extremidades suspensas, espessuras, cavidades, alinhamento, frestas, faces sobrepostas, cintilação, colisões visuais, UVs, escala de texel e contraste de materiais. Veja de perto e a distância.
- Cruze o que aparece no jogo com a malha, os pivôs e a trajetória. Observe leitura do movimento, peso, sincronismo, visibilidade dos mecanismos e direção, início e densidade das partículas. Separe defeitos reproduzidos, riscos deduzidos e preferências estéticas.
- Entregue uma vista representativa, links locais para ângulos e vídeo, prioridades e limites do teste. Para cada achado indique vista ou quadro, impacto em escala de jogo, evidência, mudança mínima e critério de aceite. Destaque o que preservar. Registre quando a crítica do catálogo não se reproduzir na horn. Não generalize um defeito para o catálogo.

## Relatório obrigatório por horn

1. Crie ou atualize o relatório seguindo [o exemplo da Ship Foghorn](../../../docs/polimento/ship_foghorn.md). Preserve decisões, evidências e etapas concluídas em rodadas anteriores. Registre versão, comparação no jogo, evidências, limites, restrições e decisões em aberto. Se faltar uma captura, indique a pendência no relatório.
2. Organize os achados em pontos numerados com prioridade, evidência, impacto, ação proposta e critério de aceite verificável. Comece pela silhueta e pelas redundâncias, depois trate o acabamento e reavalie a seleção com a malha estável. No diagnóstico, deixe as propostas desmarcadas. Ao planejar ou implementar, atualize o mesmo arquivo com as decisões e os resultados verificados.
3. Antes de concluir, confira se o arquivo existe e se os links funcionam. Atualize a linha da horn na [matriz](../../../docs/polimento/matriz.md) com o estado e o link relativo para o relatório. Inclua o link do relatório na resposta. A matriz e o resumo no chat não substituem o arquivo individual.

## Quando a alteração for solicitada

1. Registre bloco e item `create_horns:new_<id>` com prefixo visível `NEW` nos idiomas suportados. Disponibilize a prévia somente por `/give`, sem receita, aba criativa, drop ou coleta pelo botão do meio. Para um exemplo completo de registro em `ModBlocks` e `ModItems`, consulte o commit `03e13a7`, anterior à promoção das 12 prévias.
2. Confirme a fonte de cada peça. Isole gerador, BBModel, blockstate, modelos de bloco e item, atlas e parciais da prévia. Reutilize a definição original para manter som, notas e timings. Se precisar mudar comportamento visual compartilhado, isole a mudança pelo ID da prévia. Confira a escolha das parciais em `HornPartials`, no Flywheel e no renderizador alternativo.
3. Para modelos gerados, crie ou edite a função `new_<id>()` em `blockbench/tools/build_horns.py`. Passe explicitamente `new_<id>` a esse gerador, a `render_preview.py` e, quando aplicável, a `render_anim.py`. Atualize a fonte da ficha e chame apenas `build_docs.doc("new_<id>")` no diretório das ferramentas. Mantenha o plano em `docs/polimento/<id>.md`.
4. Sincronize pivôs, emissores e parciais. Rode o build, confira no diff que o original permaneceu intacto e teste os dois comandos `/give`. Compare os blocos lado a lado em repouso e durante o toque, com a mesma luz, orientação e escala. Identifique cada versão na entrega e inclua os comandos. Verifique item, orientações e renderizadores pertinentes. Registre limitações.

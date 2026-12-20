---
name: create-horn-visuals
description: >-
  Renderizar no Minecraft, diagnosticar, planejar e comparar o polimento visual de uma buzina por vez em Create Horns. Use para inspeção in-game, excesso de modelagem, estilo Minecraft/Create, malha, UVs, texturas, VoxelShapes, animações e partículas. Para produção de áudio use create-horn-sfx.
---

# Revisão visual de uma horn

Respeite a etapa solicitada. Diagnóstico termina na avaliação. Plano termina na proposta salva. Só altere o mod quando solicitado e limite o trabalho à horn e aos pontos escolhidos. Preserve alterações anteriores, inclusive áudio e timings.

## Identificar e capturar

1. Resolva o nome ou apelido pelo catálogo, idiomas e `HornDefinitions.java`. Confira montagem em `ShowcaseScenes.java`, modo de toque, duração, pivôs e emissores em `docs/models/<id>.md`, geometria exportada e animador em uso. Verifique o estado inicial do Git.
2. Siga [captura no cliente](references/captura.md) se precisar de novas imagens. Para planejar a partir de uma inspeção recente, reutilize evidências que ainda representem a versão atual. Identifique claramente prévias offline.
3. Inspecione PNGs originais em perspectiva, frente, perfil dos dois lados, topo, traseira acessível e detalhes. Compare repouso, ataque, sustentação quando aplicável e retorno quadro a quadro. Diferencie movimento da câmera e das peças. Confira o uso na mão se fizer parte do pedido.

## Direção artística e feedback do lançamento

Priorize uma silhueta reconhecível, poucos volumes funcionais, materiais legíveis e movimento com propósito. Antes de sugerir mais peças, identifique o que pode ser removido, fundido ou representado na textura sem perder função, profundidade ou identidade.

Use os comentários como hipóteses a verificar em cada horn. No arquivo local `comments-71wm8rYBcTk.jsonl`, quatro comentários criticaram modelos ou texturas do catálogo. Dois apontaram excesso de modelagem, um deles também criticou a distância estética em relação ao Minecraft e ao Create e as caixas de seleção genéricas. Consulte [a crítica sobre modelagem](https://www.youtube.com/watch?v=71wm8rYBcTk&lc=Ugx-vWt0mDGYcfncqDN4AaABAg) e [a crítica sobre estilo e contorno](https://www.youtube.com/watch?v=71wm8rYBcTk&lc=UgxM0FBvxTwg1cmzYs94AaABAg) quando precisar da formulação original. São sinais qualitativos, sem evidência de consenso.

Ao citar feedback, distinga crítica à horn específica, crítica ao catálogo, pedido de recurso e interpretação própria. Não conte respostas do autor como opiniões independentes. A brincadeira sobre vapor da Ship Foghorn mostra que o efeito chama atenção. Ela não pede redução. Pedidos de afinação, duração, alimentação ou variantes e percepção de volume ficam separados do diagnóstico visual.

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
- Quando pedido, salve `docs/polimento/<id>.md` com evidências, restrições, etapas ordenadas, ação e critério verificável por achado, incluindo decisões em aberto. Resolva silhueta e redundâncias antes de adicionar acabamento. Reavalie as formas de seleção após estabilizar a malha. Consulte [o exemplo da Ship Foghorn](../../../docs/polimento/ship_foghorn.md) para o formato. Evite transferir soluções específicas entre mecanismos.

## Quando a alteração for solicitada

Confirme a fonte de cada peça antes de editar. Para os modelos gerados use a função da horn em `blockbench/tools/build_horns.py` e execute o gerador com o ID explícito. Confira BBModel, JSONs, item, atlas e parciais. Isole variantes de textura com impacto local. `build_docs.py` percorre o catálogo inteiro, portanto chame apenas `build_docs.doc(id)` no diretório das ferramentas depois de atualizar a fonte da ficha. Passe o ID a `render_preview.py` e, se aplicável, `render_anim.py`.

Sincronize pivôs, emissores e parciais. Rode a suíte automatizada (`$env:GRADLE_USER_HOME = "$PWD\.gradle-create_horns"; .\gradlew test` — valida modelos, texturas, parciais, animadores e partículas) e o build, repita a captura com a mesma câmera, luz e escala e compare antes/depois por critério. Verifique orientações, item e renderizadores pertinentes. Registre limitações e confira o diff sem desfazer mudanças de terceiros.

---
name: create-horn-visuals
description: >-
  Renderizar no Minecraft, diagnosticar, planejar e comparar o polimento visual de uma buzina por vez em Create Horns. Use para inspeção in-game, modelo, malha, UVs, texturas, animações e partículas. Para produção de áudio use create-horn-sfx.
---

# Revisão visual de uma horn

Respeite a etapa solicitada. Diagnóstico termina na avaliação. Plano termina na proposta salva. Só altere o mod quando solicitado e limite o trabalho à horn e aos pontos escolhidos. Preserve alterações anteriores, inclusive áudio e timings.

## Identificar e capturar

1. Resolva o nome ou apelido pelo catálogo, idiomas e `HornDefinitions.java`. Confira montagem em `ShowcaseScenes.java`, modo de toque, duração, pivôs e emissores em `docs/models/<id>.md`, geometria exportada e animador em uso. Verifique o estado inicial do Git.
2. Siga [captura no cliente](references/captura.md) se precisar de novas imagens. Para planejar a partir de uma inspeção recente, reutilize evidências que ainda representem a versão atual. Identifique claramente prévias offline.
3. Inspecione PNGs originais em perspectiva, frente, perfil dos dois lados, topo, traseira acessível e detalhes. Compare repouso, ataque, sustentação quando aplicável e retorno quadro a quadro. Diferencie movimento da câmera e das peças. Confira o uso na mão se fizer parte do pedido.

## Avaliar e planejar

- Julgue reconhecimento pela silhueta, proporções, massa, apoios e função das peças. Verifique extremidades suspensas, espessuras, cavidades, alinhamento, frestas, faces sobrepostas, cintilação, colisões visuais, UVs, escala de texel e contraste de materiais. Veja de perto e a distância.
- Cruze o que aparece no jogo com a malha, os pivôs e a trajetória. Observe leitura do movimento, peso, sincronismo, visibilidade dos mecanismos e direção, início e densidade das partículas. Separe defeitos reproduzidos, riscos deduzidos e preferências estéticas.
- Entregue uma vista representativa, links locais para ângulos e vídeo, prioridades e limites do teste. Para cada problema indique onde olhar e em qual fase. Não generalize um defeito para o catálogo.
- Quando pedido, salve `docs/polimento/<id>.md` com evidências, restrições, etapas ordenadas, ação e critério verificável por achado, incluindo decisões em aberto. Consulte [o exemplo da Ship Foghorn](../../../docs/polimento/ship_foghorn.md) para o formato. Evite transferir soluções específicas entre mecanismos.

## Quando a alteração for solicitada

Confirme a fonte de cada peça antes de editar. Para os modelos gerados use a função da horn em `blockbench/tools/build_horns.py` e execute o gerador com o ID explícito. Confira BBModel, JSONs, item, atlas e parciais. Isole variantes de textura com impacto local. `build_docs.py` percorre o catálogo inteiro, portanto chame apenas `build_docs.doc(id)` no diretório das ferramentas depois de atualizar a fonte da ficha. Passe o ID a `render_preview.py` e, se aplicável, `render_anim.py`.

Sincronize pivôs, emissores e parciais. Rode a suíte automatizada (`$env:GRADLE_USER_HOME = "$PWD\.gradle-create_horns"; .\gradlew test` — valida modelos, texturas, parciais, animadores e partículas) e o build, repita a captura com a mesma câmera, luz e escala e compare antes/depois por critério. Verifique orientações, item e renderizadores pertinentes. Registre limitações e confira o diff sem desfazer mudanças de terceiros.

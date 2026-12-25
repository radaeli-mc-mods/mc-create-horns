# Da oficina ao primeiro bloco jogável

**Concluído em 23/12/2026 para os três modelos, exceto o áudio.** Eles entraram direto com o ID final, sem passar pela prévia `new_<id>`. Decisões e pendências estão nas fichas e na [matriz visual](../polimento/matriz.md). O texto abaixo é o plano original.

Ordem de trabalho para Minecraft 1.21.1, NeoForge 21.1.236 e Create 6.0.10. Refinar um modelo de cada vez. Começar pela Jericho, que permite validar a montagem e a separação de peças móveis antes de repetir o processo nos dois apitos.

| Prioridade | V1 e plano individual | Manter | Primeira decisão da V2 |
| --- | --- | --- | --- |
| 1 | [Jericho](../polimento/jericho.md#refinamento-v2) | Duas pás e abertura lateral | A carcaça continua reconhecível com a hélice parada e girando? |
| 2 | [Transatlântico](../polimento/transatlantico.md#refinamento-v2) | Três alturas e coletor único | Três bocas legíveis cabem em um bloco? |
| 3 | [Britânico](../polimento/britanico.md#refinamento-v2) | Par assimétrico e conchas independentes | Quanto espaço deixar entre os apitos sem alargar a base? |

## 1. Medir antes de remodelar

As V1 em `docs/concepts/<nome>/v01.bbmodel` são a referência fixa. Cada unidade abaixo equivale a 1/16 de bloco. O [comparador](http://127.0.0.1:18746/#colecao) usa projeção ortográfica. Iniciar a oficina com `node docs/oficina-horns.cjs` na raiz.

| Intervalo entre campânulas | Frente | A 29° | A 45° |
| --- | ---: | ---: | ---: |
| Transatlântico, cada lateral em relação ao centro | 1,00 | −0,58 | −1,41 |
| Britânico, entre os dois tubos | 2,00 | 0,29 | −0,71 |

Para reproduzir, projetar os cantos dos cubos de cada tubo em `x cos(θ) + z sen(θ)`. Ordenar os intervalos e subtrair o fim de um do início do próximo. Valor negativo indica sobreposição horizontal na projeção. As alturas e a iluminação ainda podem distinguir as peças. A medida ajuda a escolher o teste visual e não comprova interseção física.

**Previsão a 29°.** Com chanfros de uma unidade e as posições propostas nas fichas, a folga projetada seria de 0,54 no Transatlântico e 1,17 no Britânico. A conta considera somente os corpos dos tubos. Verificar separadamente as conchas, os encaixes e a leitura na resolução do jogo.

## 2. Passar da V1 para a V2

- [ ] Criar uma cópia `v02.bbmodel` na pasta do conceito e acrescentar `v02` à entrada correspondente em `prototypes` na [oficina](../oficina-horns.html). Preservar a V1 inclusive no seletor de versões.
- [ ] Fazer primeiro o ensaio de silhueta descrito na ficha. Manter a mesma câmera e escala, com frente, perfis, topo, verso e três quartos dos dois lados. Comparar também os ícones a 16 e 32 px. Voltar à peça anterior se o ajuste apagar o traço distintivo.
- [ ] Depois de escolher a forma, revisar encaixes, faces internas e UVs. Reservar geometria para o contorno, as cavidades e as peças móveis. Pintar rebites e emendas rasas. Manter um único brilho por tubo e sombras de contato curtas. Conferir o modelo reaberto no Blockbench com o atlas incorporado.
- [ ] Registrar nas fichas as dimensões finais, a face de apoio, os pivôs, o curso máximo, os pontos de emissão e as capturas comparáveis. A V2 pode continuar estática quando o mecanismo real não precisa mover a carcaça.

## 3. Converter apenas a forma escolhida

1. **Referencial.** Usar como primeira hipótese um bloco simples para cada modelo. [HornBlock](../../shared/src/main/java/com/radaeli/create_horns/content/HornBlock.java) deriva a direção da face clicada. O modelo de referência aponta para norte, com apoio em Z = 16. A Jericho já segue a convenção. Para converter os dois apitos da vista em pé para norte, usar `(x,y,z) → (x,z,16−y)`. Transformar extremos e reordenar mínimos e máximos. Levar junto pivôs, UVs orientados e emissores. Conferir se a rotação para cima recupera a V2.
2. **Exportação.** Reproduzir a V2 aprovada no [gerador do mod](../../blockbench/tools/build_horns.py), com fonte e atlas próprios. Separar corpo fixo, peças realmente móveis e modelo de item completo em repouso. Conferir a equivalência com a referência antes de regenerar só o ID novo. Manter o arquivo da oficina separado da saída do gerador.
3. **Prévia jogável.** Registrar uma prévia isolada `create_horns:new_<id>` com bloco e item obtidos por comando, sem receita, aba criativa ou coleta pelo botão do meio. Ligar recursos, animador e parciais quando necessários. Definir som provisório de teste separadamente. A referência do YouTube serve para escuta. Tier, alcance, notas e áudio final permanecem em aberto.
4. **Interação.** Definir o contorno de seleção em repouso e uma colisão simples independente. Usar [HornShapes](../../shared/src/main/java/com/radaeli/create_horns/content/HornShapes.java) nas seis direções. Testar raios que atingem peças e raios que devem chegar ao bloco atrás. Conferir passagem do jogador em separado. Não atualizar caixas a cada quadro.
5. **Orientação da dupla e da tríade.** O estado atual só contém direção e água. Na posição vertical, conferir se a linha dos tubos fica bem em cabines e conveses nos dois eixos. Se for necessário girar a montagem sobre a própria base, decidir esse comportamento antes do registro definitivo.

## 4. Critérios para sair da prévia

- [ ] Ampliar `WorkshopModelTest` e as entradas de teste do Gradle, que hoje leem apenas V1. Validar também o espaço ocupado após as rotações de grupo, a continuidade dos apoios e a ausência de faces sobrepostas durante o movimento.
- [ ] Cobrir registro, item, recursos no JAR, contornos e rotação com JUnit 5. Atualizar a [matriz de regressão](../matriz-regressao.md) e executar Ferrovia, Voo, Base e build. Resolver o conflito de pacote do showcase se ainda estiver presente no ambiente usado.
- [ ] No cliente de desenvolvimento, comparar a prévia e os pares indicados nas fichas com a mesma luz e câmera. Capturar inventário, mão, perto e a quatro blocos, em estrutura fixa e móvel. Conferir Flywheel e renderização alternativa, repouso, ataque, sustentação e retorno.
- [ ] Repetir a interação com dois clientes. Registrar resultados e pendências na [matriz visual](../polimento/matriz.md). A passagem para o catálogo público depende de decisão explícita.

As medidas acima vêm das V1 da oficina.

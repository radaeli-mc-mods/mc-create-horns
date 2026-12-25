# Foghorn de Cargueiro · plano de polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria Cargo Ship Foghorn (`create_horns:ship_foghorn`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

Proposta revisada para `ship_foghorn`. A meta é uma máquina naval pesada, reconhecível a quatro blocos pela campânula de cobre, pelo corpo pressurizado e pela base. Priorizar poucos volumes funcionais, materiais legíveis e movimento com propósito.

## Comparação no jogo

Coloque os dois blocos no chão, na mesma direção, com um bloco livre à frente de cada um. O primeiro comando entrega o modelo original e o segundo entrega a [versão em polimento](../models/ship_foghorn.md), identificada por **NEW**.

```mcfunction
/give @s create_horns:ship_foghorn
```

O ID original continua nos mundos existentes e na receita. A prévia não tem receita, aba criativa, coleta pelo botão do meio ou drop. Som, notas e movimento são compartilhados.

## Evidências e limites

A [ficha do modelo](../models/ship_foghorn.md) documenta montagem e pivôs. A sessão local em `runs/ship-foghorn-review/` contém `index.html`, `ship-foghorn.mp4` e PNGs originais. As vistas `principal.png`, `boca.png`, `grade.png`, `direita.png`, `esquerda.png`, `topo.png` e `traseira.png` servem de referência. `C59.png` mostra a junta durante o retorno, `C3.png` e `C10.png` mostram o ataque, e `A14.png` e `B66.png` mostram vapor. Capturas anteriores em Minecraft 1.21.1, NeoForge 21.1.236 e Create 6.0.10, sem shaders externos.

A crítica do catálogo sobre excesso de modelagem e distância estética do Minecraft/Create é uma hipótese de revisão. Na Foghorn, a grade projetada e as cintas altas competem com a boca; a expansão em degraus reforça a leitura de caixas. A brincadeira sobre vapor não pede redução do efeito. A sobreposição observada em `A14.png` merece teste pela legibilidade, independentemente desse comentário. Não há evidência de consenso sobre a Foghorn.

### O que mudou após a comparação no convés

[Galeria de estúdio](../../runs/ship-foghorn-review/index.html) · [Ciclo em vídeo](../../runs/ship-foghorn-review/ship-foghorn.mp4) · [Convés](../../runs/ship-foghorn-review/context/deck.png) · [Frente](../../runs/ship-foghorn-review/context/front.png). Arquivos locais em `runs/`, fora do Git.

Segunda sessão em criativo, HUD visível, montagem norte sobre tábuas com guarda-corpo, luz de meio-dia, FOV 70°, 1440 × 960 e câmera a cerca de quatro blocos do centro. Na mesma cena, a **Mechanical Pump** permite comparar a profundidade da saída e o **Fluid Tank** permite comparar a massa do reservatório. A Steam Whistle fica como referência opcional.

- A bomba usa uma borda larga de cobre e um interior escuro contínuo. Na Foghorn, duas camadas de barras de 1 px à frente do aro recortam o fundo em 16 pequenas áreas. De frente, a grade parece a peça principal. **Prioridade alta** para devolver profundidade à boca e fechar a [junta móvel](../../runs/ship-foghorn-review/C59.png).
- O tanque concentra detalhe na janela e nas bordas. A câmara intercala três cintas altas com fileiras de pontos. Na barra rápida, o latão e o cobre ainda distinguem a Foghorn, mas as fileiras se confundem. **Prioridade média** para reduzir a cinta central e o contraste dos rebites. Preservar as duas cintas de latão e a massa escura entre elas.
- A paleta de cobre combina com os vizinhos. A crítica de excesso de detalhes se sustenta em áreas específicas. A comparação não justifica trocar a paleta, arredondar toda a campânula ou acrescentar peças ao pistão.

Preservar ID, orientação, dois blocos no chão, origem traseira, áudio em três fases (16/24/39 ticks), notas e colisão atual. A boca aponta para −Z, com união em Z = 0. Manter cobre na campânula, latão nos pontos de união e ferro na estrutura. Medidas em pixels de modelo (16 por bloco).

## 1 · Simplificar a silhueta e a grade

**Evidência** — `principal.png`, `boca.png` e `direita.png` mostram três degraus de expansão e barras horizontais à frente do aro, com pontas salientes. A grade disputa a leitura da abertura.

- [x] **Primeiro protótipo** — manter o aro externo de 14 px e remover as três travessas horizontais. Encurtar os três montantes até a borda interna, presos em cima e embaixo. Na coordenada local da frente, as travessas ocupam Z 0–1, os montantes 1–2 e o aro 2–4. Testar montantes em Z 2,5–3,5, com o fundo escuro em Z 4. O aro deve ser a primeira superfície vista de perfil.
- [x] Comparar com a mesma boca sem grade. Se os montantes ainda esconderem a cavidade, preferir a versão aberta. Recuperar uma travessa central somente se faltar a leitura de proteção naval. Evitar cruzamentos coplanares.
- [x] Manter inicialmente a expansão de cobre de 8, 10 e 12 px. No perfil, ela indica a direção mesmo sem vapor. Suavizar o contraste entre os degraus pela textura e só então testar a fusão de dois estágios se ainda parecerem caixas independentes.
- **Aceite** — a quatro blocos, a boca e a direção de saída dominam a frente. Nenhuma ponta fica solta no perfil. Comparar o item e a vista oblíqua com o original.

## 2 · Resolver a junta e reduzir a competição no corpo

**Evidência** — `C59.png` mostra uma fresta na junta móvel. Em `traseira.png` e `topo.png`, cintas, nervuras e rebites competem pelo destaque. As bases têm alturas diferentes e terminam antes da divisão.

- [x] Os dois pescoços de 6 px apenas se tocam em Z = 0. O impulso de soltura de −0,2 px e a inclinação podem separá-los. Testar primeiro um encaixe interno mais estreito prolongando o pescoço móvel em 1 px para dentro do fixo. Se a linha persistir, adaptar o flange existente como luva. Conferir C58–C60 e o lado oposto durante todo o curso, sem faces coplanares.
- [x] Preservar as cintas dianteira e traseira funcionais. Testar representar a cinta central e os reforços radiais secundários na textura, mantendo o centro do diafragma em relevo. Rejeitar a simplificação se a traseira perder identidade.
- [x] Igualar a leitura das bases e aproximar suas extremidades da divisão, respeitando o espaço de cada bloco. Simplificar os apoios em degraus para um berço legível com folga para a campânula.
- **Aceite** — sem luz pela junta durante o ciclo, sem cintilação ou contato visual indevido no apoio. A máquina parece contínua nos dois blocos e mantém o diafragma identificável.

### Implementação dos pontos 1 e 2

[Comparação antes e depois](../../runs/ship-foghorn-review/polish12/index.html) · [Vídeo do ciclo](../../runs/ship-foghorn-review/polish12/ciclo.mp4) · [Convés atualizado](../../runs/ship-foghorn-review/polish12/deck.png)

A comparação offline entre boca aberta e três montantes favoreceu os montantes pela proteção naval. No cliente, a quatro blocos, o aro permanece inteiro e a cavidade aparece entre as barras. Mantidos os três estágios de cobre, com contraste menor nos ressaltos. A malha passou de 48 para 35 cubos. O aro está 2 px atrás da origem do vapor, que permanece na face do bloco.

A luva fixa de 7 px recebe o pescoço móvel de 6 px com 1 px de sobreposição em repouso. As bases de 2 px se encontram na divisão. Um único berço fica sob o estágio de 10 px. A cinta central e os reforços do diafragma passaram para a textura. A tampa e o centro de cobre continuam em relevo.

O build passou. Conferidos os recursos no JAR, os UVs, a vista norte no estúdio e no convés, a barra rápida e o retorno dos dois lados. A fresta de C59 não reapareceu. Nas poses amostradas de ±0,6°, escala transversal de 1 a 1,02 e deslocamento de −0,25 a +0,55 px, a folga mínima estimada no apoio foi de 0,18 px. Outras orientações, inventário aberto e renderização alternativa continuam pendentes.

## 3 · Tornar o acionamento legível

**Evidência** — `pistao.png`, `C3.png` e `C10.png` permitem comparar a haste em repouso e recolhida. `escape.png` mostra um bocal pequeno que pode parecer um cubo solto.

- [x] Preservar o curso de 2 px. A haste já contrasta com o cilindro. Testar apenas uma sombra de entrada pintada se a haste se perder contra o latão. Dispensar guia e batente adicionais na primeira rodada.
- [x] O escape já tem uma face escura em 2 × 2 px. Conferir primeiro a descarga em `B66.png`. Se parecer desconectada, ajustar a sombra de contato e o alinhamento da origem em (0, 11, 10,5), voltada para oeste na montagem norte.
- **Aceite** — haste e cilindro se distinguem em escala de jogo, o pistão recolhe sem atravessar volumes visíveis e o vapor lateral parece sair da abertura.

## 4 · Ajustar materiais após estabilizar a malha

**Evidência** — nas vistas laterais, o cobre se separa do ferro, mas manchas repetidas e cintas claras podem dominar a leitura.

- [x] Reduzir a repetição no cobre e no ferro. Usar luz no topo e sombra de contato nas uniões de latão. Os rebites das bases e fileiras da câmara já são textura. Reduzir seu contraste onde competirem com a haste, sem pintar de volta todas as nervuras removidas.
- [x] Distinguir a haste com reflexo longitudinal discreto. Conferir UVs, escala de texel e costuras em luz e sombra.
- **Aceite** — materiais distinguíveis a quatro blocos e no inventário, sem ruído adicional ou sangramento de atlas.

## 5 · Preservar o peso do toque e testar a leitura do vapor

**Evidência** — `A14.png` mostra a nuvem cobrindo a grade; `B66.png` permite avaliar a descarga lateral. O movimento atual inclui recuo da campânula de até 0,5 px, oscilação e expansão leves.

- [x] **Preservar o efeito atual.** Em A8 a boca está livre, A14 registra o pico branco e em A20 a grade já reaparece. Em A32 e A40 a nuvem avança e a abertura continua visível. Repetir essa sequência após recuar a grade. Cada quadro amostra um tick.
- [x] Se a abertura continuar encoberta por tempo perceptível, testar primeiro a origem e a trajetória do anel além do aro. Preservar o vapor característico. Ajustar densidade apenas se a trajetória não resolver a sobreposição.
- [x] A origem (8, 9, −16) coincide com a antiga travessa externa. Na prévia, o aro em Z = −14 fica 2 px atrás da origem. Conferir de perfil se o anel nasce separado. Só nesse caso aproximar a origem do aro e sincronizar o localizador e o animador. Testar toque curto, sustentação, retorno e repetição.
- **Aceite** — ataque e retorno têm peso, a abertura volta a ficar legível durante o toque e a junta permanece fechada. Qualquer alteração de movimento exige repetir a prova da junta.

## 6 · Seleção e comparação em contexto

**Evidência** — [campânula](../../runs/ship-foghorn-review/context/bell.png), [corpo](../../runs/ship-foghorn-review/context/body.png) e [apoio](../../runs/ship-foghorn-review/context/base.png). O contorno dianteiro mantém a altura total do aro sobre o vazio acima do pescoço e inclui o espaço sob a grade. Atrás, a caixa cheia passa pelos cantos vazios da câmara. A crítica ao contorno genérico se reproduz nessa orientação.

- [x] Verificar a montagem norte e a barra rápida. `HornDefinitions.java` define bloco cheio atrás e caixa (1, 0, 0) a (15, 16, 16) na frente. `HornShapes.allDirections` gira cada conjunto e `LargeHornBlock.getShape` escolhe a metade e a orientação.
- [x] Com a malha final, aproximar a frente por aro, expansão, pescoço e berço. Atrás, separar base, câmara e anexos laterais. Conferir a ponta do pistão em repouso, que chega a Z = −1 e ultrapassa a divisão. Manter a colisão original separada da nova seleção antes de alterar `getShape`.
- [x] Repetir no mesmo convés e abrir o inventário. Mirar em extremidades, vazios e apoios das duas metades nas quatro orientações. Testar separadamente a passagem do jogador antes e depois. As capturas de contorno só demonstram a seleção.
- **Aceite** — saída e apoio claros no conjunto com o Create, contorno coerente nas duas metades e comportamento de passagem documentado. Não reproduzir rebites ou barras na forma de seleção.

### Resultado dos pontos 3 a 6 na prévia

[Comparação no cliente](../../runs/ship-foghorn-review/polish36/index.html) · [Ciclo completo](../../runs/ship-foghorn-review/polish36/ciclo.mp4) · [Toque curto e repetição de perfil](../../runs/ship-foghorn-review/polish36/perfil.mp4) · [Inventário](../../runs/ship-foghorn-review/polish36/inventory.png)

- **Acionamento** — a haste avançava 0,5 px para dentro da cinta dianteira. Um recorte de 2 px libera o trajeto, sem adicionar guia ou batente. A cinta ganhou dois segmentos, levando a prévia a 37 cubos. As 43 posições amostradas da haste e da cabeça ficaram livres, exceto pela entrada prevista no cilindro. O curso continua em 2 px. Em B66, a descarga coincide com o escape.
- **Materiais** — reflexo no topo da haste, sombra pintada na entrada do cilindro, variações distintas de cobre nos três estágios, sombra de contato junto às cintas e borda clara contínua na base. Os quatro atlas de 32 × 32 mantêm um texel por pixel de modelo. O gerador passou na verificação de faces sobrepostas.
- **Vapor** — o anel já aparece junto ao aro em E6 e se afasta nos quadros seguintes. A abertura volta a ficar visível em A20. A repetição volta a produzir o anel e a descarga lateral. Mantidos os emissores, a densidade, os tempos e o movimento.
- **Seleção** — [HornOutlines](../../shared/src/main/java/com/radaeli/create_horns/registry/HornOutlines.java) usa contornos locais rotacionados. A ponta do pistão em repouso ocupa o último pixel da metade dianteira. O contorno representa a posição de repouso durante todo o ciclo. A colisão continua usando as caixas da original. No servidor integrado, as caixas coincidiram nas oito combinações de metade e direção. A consulta de colisão com a caixa do jogador em 41 posições transversais por combinação deu o mesmo resultado nas 328 comparações.

A segunda passagem com [Flywheel desligado](../../runs/ship-foghorn-review/polish36/fallback/pair.png) mostrou as peças móveis mais claras em ambas as versões. Nas quatro direções, a mira atingiu o aro e a base dianteira, atravessou o espaço acima do pescoço e selecionou a traseira no diafragma, na região do flange e na base. A primeira seleção ainda cobria o vazio entre as cintas.

### Correção do contorno da câmara

Na [vista superior](../../runs/ship-foghorn-review/outline/chamber.png) e no [perfil](../../runs/ship-foghorn-review/outline/side.png), o contorno da prévia acompanha a câmara de ferro até Y = 15 e sobe a Y = 16 apenas nas cintas de latão. A seleção também respeita o recorte da haste, a tampa escalonada, o encaixe e a cinta do pescoço. A comparação da metade traseira com a malha em repouso cobriu 4.080 regiões por orientação, sem excesso ou falta nas quatro direções. A seleção permanece estática durante a animação. A frente ainda trata a grade e o aro como um volume único.

## Execução futura

1. Alterar `ship_foghorn()` em [build_horns.py](../../blockbench/tools/build_horns.py). Gerar com `python blockbench/tools/build_horns.py ship_foghorn`. Conferir BBModel, JSONs, parciais, item e atlas.
2. Preservar a referência original. Se um ajuste exigir novos pivôs, emissores, partículas ou contornos, isolar o comportamento no bloco de prévia antes de comparar.
3. Atualizar a ficha e gerar prévias offline identificadas como tal. Rodar o build e repetir a captura com `$create-horn-visuals` em mundo descartável. Conferir quatro orientações, item, junta, renderização Flywheel e alternativa quando disponível.
4. Entregar pares antes/depois na mesma câmera, ciclo completo e vistas de contexto e seleção. Registrar testes pendentes e preservar alterações anteriores.

## Decisões em aberto

A prévia continua separada. A aprovação visual e a solicitação explícita de promoção permanecem com o usuário.

# Klaxon de Submarino · polimento visual

> **Promovida em 22/12/2026.** O modelo polido é agora a própria Submarine Klaxon (`create_horns:submarine_klaxon`). O bloco de teste foi removido. O registro abaixo é anterior à troca. Nele, “NEW” e “prévia” são o modelo atual e “original” é o modelo substituído. As pranchas offline e as fichas mostram o modelo atual.

## Comparação em jogo · 0.3.0-beta.1

[Original](../../runs/submarine_klaxon-review/diag02/index.html) · [Prévia](../../runs/new_submarine_klaxon-review/pair01/principal.png) · [Galeria](../../runs/new_submarine_klaxon-review/pair01/index.html) · [Ciclo](../../runs/new_submarine_klaxon-review/pair01/ciclo.mp4) · [Inventário](../../runs/new_submarine_klaxon-review/pair01/inventario.png)

As três venezianas aparecem entre as barras e a tampa cobre os quatro postes. À luz do dia, o giro do refletor vermelho é mais evidente que a mudança de brilho. A tomada cobre o funcionamento no ar. A iluminação submersa e as bolhas ficaram fora desta sessão.

Na [bancada a quatro blocos](../../runs/new_submarine_klaxon-review/pair01/bancada.png), a Brass Casing e a Mechanical Pump do Create enquadram a original à esquerda e a NEW à direita. O cliente entregou os dois itens por comando. A [mira em repouso](../../runs/new_submarine_klaxon-review/pair01/selecao.png) e a [mira durante o toque](../../runs/new_submarine_klaxon-review/pair01/mira_toque.png) identificaram a NEW.

Em `pair01`, com Flywheel ativo, o primeiro ciclo acompanha a [prévia sozinha](../../runs/new_submarine_klaxon-review/pair01/A23.png). No segundo, compare o [repouso](../../runs/new_submarine_klaxon-review/pair01/B3.png), o [toque simultâneo](../../runs/new_submarine_klaxon-review/pair01/B23.png) e a [volta](../../runs/new_submarine_klaxon-review/pair01/B116.png). Cada ciclo tem 120 quadros, com acionamento no quadro 8 e soltura no 55. As capturas locais usam 1440 × 960, luz de meio-dia e campo de visão de 38° no estúdio e 70° na bancada. O vídeo é mudo, amostrado a 20 quadros por segundo. A colisão foi comparada por geometria, sem caminhada manual nesta sessão.

[Sem Flywheel em repouso](../../runs/new_submarine_klaxon-review/pairFallback/B3.png) · [Toque](../../runs/new_submarine_klaxon-review/pairFallback/B24.png) · [Retorno](../../runs/new_submarine_klaxon-review/pairFallback/B112.png)

## Diagnóstico da original

**O sinalizador permanece legível através dos quatro postes.** O ponto crítico fica mais abaixo, onde as lâminas móveis alcançam a proteção frontal. Vale corrigir a folga e ligar a tampa superior aos postes.

[Vista e ângulos offline](../models/previews/submarine_klaxon.png) · [Toque no jogo, arquivo local](../../videos/public/clips/t4_submarine_klaxon.mp4) · [Ficha](../models/submarine_klaxon.md) · [Matriz](matriz.md)

## Original e comparação

Revisão do original em `495ba6d`, mod 0.3.0-beta.1, Minecraft 1.21.1, NeoForge 21.1.236, Create 6.0.10 e Java 21. Montar as duas na parede com a grade para norte. Usar o Encased Fan como referência para uma abertura ampla com moldura em ferro e mecanismo visível. A Hand Crank serve para comparar a distância entre uma peça móvel e o suporte. Repetir com água para conferir a leitura do sinal e das bolhas.

```mcfunction
/give @s create_horns:submarine_klaxon
```

## 1 · Dar curso às venezianas · alta

A [lâmina central](../../shared/src/main/resources/assets/create_horns/models/block/submarine_klaxon/louver_mid.json) mede 10 × 2 × 1 px e gira em torno da borda superior, em Z 3,5. A 50°, a quina inferior dianteira chega a Z ≈ 1,65, calculado por 3,5 − 2 sen(50°) − 0,5 cos(50°). As [barras verticais internas](../../shared/src/main/resources/assets/create_horns/models/block/submarine_klaxon/block.json) ocupam Z 1–2. Há interseção geométrica de cerca de 0,35 px nessa pose. O clipe frontal em 3,5 s mostra as lâminas abertas, mas não permite medir cintilação.

- [x] Afastar a proteção das lâminas sem mudar os pivôs. Testar o recuo da face posterior das barras ou avançar a grade inteira, mantendo as amarrações. Conferir também as posições além do ângulo nominal durante o impulso.
- **Aceite** — acompanhar cada lâmina de perfil e na diagonal durante um ciclo completo, sem atravessar a grade. Preservar as três faixas horizontais visíveis em repouso.

## 2 · Assentar a tampa do sinalizador · alta

Na vista superior, o teto de 4 × 4 px ocupa X 6–10 e Z 7–11. O poste noroeste termina em X 6 e Z 7. No plano Y 15, só um ponto do poste toca a tampa. O mesmo ocorre nos outros três cantos. Em 1,5 e 2,5 s do vídeo a luz vermelha e o reflexo amarelo são visíveis entre os postes. A crítica geral de excesso de peças não justifica retirar a proteção.

- [x] Estender a aba superior até apoiar nos quatro cantos. Manter a altura livre de 3 px e a área de giro da [lâmpada](../../shared/src/main/resources/assets/create_horns/models/block/submarine_klaxon/lamp.json).
- **Aceite** — ver superfície de apoio em cada poste pelo topo. Pela frente e pelos dois perfis, distinguir o sinal apagado, o vermelho ativo e a passagem do refletor sem contato lateral.

## 3 · Diferenciar carcaça, grade e estado ativo · média

Na prancha pelo topo e pelos perfis, o contraste dos rebites e das duas cintas de cobre compete com a borda de latão. No vídeo em 4,5 s, a nuvem atravessa a grade mas o sinal continua visível. Em 7,5 s, a lente voltou ao vermelho escuro.

- [x] Suavizar as fileiras de rebites e o brilho repetido na moldura. Usar sombra atrás das aletas, mantendo o destaque da lente restrito à parte móvel. Preservar a rotação de até 420°/s, o pulso de 1,25 Hz, o emissor em (8 / 6,5 / 1), notas, variante abafada e tempos 10/16/25.
- **Aceite** — identificar alto-falante e farol a quatro blocos e no inventário. Acompanhar abertura, pulsos e fechamento no ar e as bolhas sob a água. A caixa fixa continua sem emissão luminosa própria.

## 4 · Recortar a seleção acima da caixa · alta

A caixa de (1 / 1 / 1) a (15 / 16 / 16) chega à altura do farol em toda a largura. A mira frontal em X 3 e Y 14 atinge a forma original no espaço vazio ao lado da lente. Em X 8 e Y 6,5, entre as duas barras, a primeira superfície de repouso é a lâmina central em Z 3.

- [x] Separar flange, carcaça, moldura, grade, face das venezianas e conjunto superior em repouso. Conservar a colisão da original.
- **Aceite** — liberar o vazio superior, alcançar a lâmina entre as barras e acertar proteção e tampa. Repetir com as seis rotações e testar passagem independentemente.

## Fontes e limites

As medidas em pixels usam o modelo norte em repouso. Conferi o [gerador](../../blockbench/tools/build_horns.py), a [montagem do item](../../shared/src/main/resources/assets/create_horns/models/block/submarine_klaxon/item.json), o [animador](../../common/src/main/java/com/radaeli/create_horns/client/anim/SubmarineKlaxonAnimator.java) e as [partículas](../../shared/src/main/java/com/radaeli/create_horns/client/render/HornParticles.java). A seleção parte de [HornDefinitions](../../shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java), com rotação em [HornShapes](../../shared/src/main/java/com/radaeli/create_horns/content/HornShapes.java) e consulta em [HornBlock](../../shared/src/main/java/com/radaeli/create_horns/content/HornBlock.java).

O clipe do catálogo mostra a original numa gravação anterior. A versão exata da captura não está confirmada. Os tempos indicam amostras aproximadas do vídeo. As referências do Create vêm dos modelos instalados. As previsões da mira vêm da geometria. Manter o original disponível e reservar a NEW para comando, sem promoção.

## Implementação da prévia NEW

[Prancha offline](../models/previews/submarine_klaxon.png) · [Ficha da prévia](../models/submarine_klaxon.md) · [Teste de geometria e seleção](../../targets/1.21.1/neoforge/src/test/java/com/radaeli/create_horns/content/SubmarineKlaxonShapeTest.java)

1. A grade avançou 1 px, para Z 0–1. As quatro amarrações chegam à moldura em Z 3. Mesmo considerando o raio completo da lâmina, a folga é de pelo menos 3,5 − √4,25 − 1 ≈ 0,438 px. O teste reproduz a interseção antiga aos 50° e acompanha as três lâminas com o animador, inclusive durante o impulso.
2. A tampa de 6 × 6 px cobre a seção inteira dos quatro postes. O vão vertical de 3 px permanece livre. O teste compara o contato pontual antigo ao apoio novo e verifica os raios da lente e do refletor em relação aos cantos internos dos postes.
3. A carcaça perdeu as fileiras laterais de rebites. As cintas e a moldura têm brilho mais suave e o fundo atrás das venezianas ficou escuro. Na prancha, as barras deixam visíveis as três faixas fechadas e o perfil mostra o curso a 50°. A prévia mantém o sinalizador emissivo, o pulso a 1,25 Hz, a rotação de até 420°/s, o emissor, a variante abafada e os tempos da original.
4. A seleção estática segue a grade, a face fechada em Z 3, a caixa e o volume da gaiola superior. O espaço entre os postes do farol é aproximado por um único volume. A colisão continua com o recuo original em Z 1.

A prévia permanece exclusiva de comando. A prancha mostra poses isoladas.

## Reflexos no latão da prévia

O latão da prévia estava sem brilho na [cena compare](../../runs/brass-flat-diag/prancha_12_submarine_klaxon.jpg). O acabamento testado na Coiled Brass Bugle e na 5-Chime Train Horn chegou a esta horn.

Retoque na moldura de latão da grade, tratada como um aro único com o brilho no piso interno. Os postes e a base do sinalizador não mudaram.

Os pixels de latão do tom 4,5 para cima passaram de 1,5% para 4,2% (1,5% na original). O contraste médio por face foi de 0,84 para 1,37 (1,38 na original).

[Antes e depois na cena compare](../../runs/brass-final/antes_depois_12_submarine_klaxon.jpg) · [Prancha offline](../models/previews/submarine_klaxon.png) · [Ficha atualizada](../models/submarine_klaxon.md). A geometria e os movimentos permanecem iguais.

As capturas usam o cliente com Flywheel, só com o Create, ao meio-dia e sem shader. A aparência com shader e o renderizador alternativo estão pendentes.

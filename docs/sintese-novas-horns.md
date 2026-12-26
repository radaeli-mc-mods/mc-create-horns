# Plano de síntese: Jericó, Transatlântico e Britânico

Análise de 23/12/2026 das gravações em `Downloads/Horns recortadas`, para gerar o som das três horns novas. **As três estão no mod, com som e receita.** As variantes ficam em `tools/audio/synth/drafts.mjs`.

As gravações são cenas reais. Servem para medir tom, harmônicos e movimento. Não servem como amostra, nem para `analyze.mjs`, `fit.mjs` ou o modo `tracks`, que copiariam também o fundo e a reverberação.

## O que cada arquivo tem

| Arquivo | Horn | O que aproveitar | O que descartar |
| :-- | :-- | :-- | :-- |
| `p2-jerico-9m30-9m48` | Jericó | Tom, harmônicos, rotor, subida e descida. Melhor referência | Reverberação de ~1,5 s, começando ~13 dB abaixo do som direto |
| `p1-jerico-0m05-final` | Jericó | Mergulho longo e o ronco grave | Explosões e motor até ~2 s. Queda de volume do fim, que é o avião se afastando |
| `naval-titanic-0m00-0m08` | Transatlântico | Dois sinos, ataque, sustain de 4 s | Público e ambiente antes de 2,5 s, que continuam durante o apito. **Não tem release** |
| `p3-britanico-3m55-4m00` | Britânico | Ataque com subida de tom, harmônicos (gravação mais próxima) | Locomotiva em 60–600 Hz, reverberação forte |
| `p3-britanico-7m35-7m42` | Britânico | Tom estável, toque curto, corte do som | Segundo tom em ~935 Hz, provável eco |
| `classica-0m16-0m30`, `classica-4m36-4m42` | Nenhuma das três | Apitos de um tom só (~385–408 Hz e ~297 Hz). Guardar para o conceito Clássico | Um deles tem um sino de locomotiva por cima |

## 1. Jericó

### Medidas

- **Um rotor com cinco pulsos por volta.** No trecho estável de `p2` (12,0–15,2 s) o tom é 605,7 Hz, com desvio de 2 cents. Entre os harmônicos há tons fracos em múltiplos exatos de 1/5: 94% deles passam de 12 dB acima do piso, contra 0–9% nas outras divisões testadas (1/10 dá 42% porque contém as mesmas ordens). O eixo gira a ~121 Hz.
- **Faixa.** `p2` vai de 253 a 622 Hz. Sobe a até 0,60 oitava/s e desce a até 0,35 oitava/s.
- **`p1` é outra leitura.** Uma série sobe de 45 a 172 Hz em ~13,5 s, quase sem a fundamental e com força entre 600 e 800 Hz. A faixa coincide com a do eixo de `p2` (51–124 Hz). Pode ser o mesmo tipo de sirene ouvido pelas voltas do eixo, mas não há prova.

Níveis dos harmônicos do tom, em dB, médios sobre a varredura (isso cancela as ressonâncias da sala):

| 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 | 13 | 14 | 15 | 16 |
| --: | --: | --: | --: | --: | --: | --: | --: | --: | --: | --: | --: | --: | --: | --: | --: |
| −3 | −3 | 0 | −1 | −6 | −8 | −10 | −10 | −12 | −15 | −17 | −18 | −18 | −19 | −21 | −22 |

Tons do eixo, em dB abaixo do harmônico mais forte: 1,8× −40 · 2,8× −36 · 3,8× −38 · 4,2× −33 · 4,8× −38 · 5,2× −36 · 6,2× −39 · 6,4× −34. Os outros ficam entre −40 e −49.

### Perfil

- **Voz:** uma só, no eixo. Loop de 4,0 s com 485 ciclos (121,25 Hz). Os harmônicos 5, 10, 15… formam o tom de 606,25 Hz. Os demais usam a tabela do eixo.
- **Subida:** `glide` `[0, −1200] [0,5, −860] [1,0, −510] [1,5, −180] [1,95, 0]`. Respeita a velocidade medida e cabe em 2 s.
- **Descida:** `[0, 0] [0,3, −60] [1,0, −300] [2,0, −720] [2,5, −930]` cents, com o volume caindo junto. **O sintetizador não faz isso hoje** (ver etapa 1).
- **Ronco:** subir os tons do eixo ~10 dB aproxima o som de `p1`. Gerar como variante.
- **Ar:** ruído largo e discreto, seguindo o volume. Nível de ouvido, porque a gravação não permite medir.
- **Timings:** `40 / 10 / 50` (hoje `24 / 20 / 40`). Um toque rápido dura ~5 s, porque o clipe inicial sempre termina antes do release.
- **Não incluir Doppler.** O jogo já aplica o dele.

## 2. Transatlântico

### Medidas

- **Dois sinos.** Grave em 132,4 → 131,5 Hz e agudo em 189,0 → 188,3 Hz ao longo do sustain. Razão de 1,43, ou 6,2 semitons.
- **O terceiro sino não aparece.** Fora das duas séries, a linha mais forte entre 138 e 372 Hz está 29 dB abaixo, e o ambiente antes do apito já era mais forte que isso. As linhas fracas em 246, 435 e 510 Hz são somas e diferenças dos dois tons.
- **Ataque.** O som abre em ~80 ms. No primeiro meio segundo o agudo "estoura" no 3º harmônico (~563 Hz, ~12 dB acima do nível final) e, menos, nos harmônicos 5 a 8 (5–10 dB). O grave só firma depois de 0,5 s, e os harmônicos dele depois de ~0,9 s.
- **Vapor.** Abaixo de 8 kHz o piso é quase o mesmo com e sem apito, então o vapor não é mensurável ali. Entre 8 e 12 kHz o som sobe ~8 dB e fica ~40 dB abaixo do total.

Níveis em dB, relativos à fundamental do grave, medidos acompanhando a queda lenta do tom. Do 5º em diante o ambiente atrapalha, então são aproximados:

| Sino | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 |
| :-- | --: | --: | --: | --: | --: | --: | --: | --: | --: | --: | --: | --: |
| Grave | 0 | −10 | −3 | −8 | −22 | −22 | −24 | −23 | | | | |
| Agudo | 1 | −9 | −4 | −9 | −17 | −9 | −24 | −25 | −31 | −31 | −33 | −38 |

### Perfil

- **Vozes:** loop de 4,0 s. Grave com 528 ciclos (132,0 Hz) e agudo com 755 (188,75 Hz).
- **Ataque do agudo:** faixa própria para o harmônico 3, com até +12 dB em 0,3 s, e +5 a +8 dB do 5º ao 8º. Tudo chega a 0 em 0,95 s.
- **Ataque do grave:** −10 dB em 0,25 s, 0 dB em 0,65 s. Harmônicos mais lentos, até 0,9 s. Tom de −80 cents em 0,05 s, +39 em 0,4 s e 0 em 0,95 s. Na gravação ele ainda leva ~1,5 s para assentar, e aqui é encurtado.
- **Movimento:** `flutter` entre 0,08 e 0,12 nas fundamentais, que variam 0,9 e 1,3 dB.
- **Release:** não há referência. Partir de −20 dB em ~250 ms, entre o corte seco do Britânico e o do `ship_foghorn`, e ajustar de ouvido.
- **Terceiro sino:** o modelo tem três tubos. As alturas 16 e 11 dão razão 1,45, perto da medida. Para o tubo de altura 13, a proposta é uma variante em ~160 Hz, 9 dB abaixo. É criação nossa, não medida.
- **Timings:** `20 / 20 / 30` (hoje `10 / 20 / 20`).

## 3. Britânico

### Medidas

- **Um sino só, em ~909 Hz.** `p3…7m35` fica em 907–912 Hz e `p3…3m55` em ~895 Hz. Entre 600 e 1600 Hz nada passa claramente do fundo, então nenhuma gravação mostra o segundo tubo.
- **O tom em ~935 Hz é provável eco.** Fica 1,8–3% acima do principal, também nos harmônicos, e a variação de volume combina melhor com ~0,4 s de atraso. A correlação é moderada (0,49). Não reproduzir.
- **A pressão muda o tom.** O toque longo começa ~250 cents abaixo e sobe em ~0,6 s. O toque curto não passa de ~860 Hz.
- **O corte é seco.** O som cai ~22 dB em 80 ms. O resto é reverberação.
- **Vapor.** O chiado sobe 8–10 dB com o apito, mas continua depois dele. Pode ser da locomotiva. Entre 9 e 12,5 kHz fica ~31 dB abaixo do total, o que serve como teto.

| Harmônico | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
| :-- | --: | --: | --: | --: | --: | --: | --: | --: |
| `3m55`, mais perto | 0 | −20 | −15 | −18 | −23 | −29 | −34 | −35 |
| `7m35`, mais longe | 0 | −21 | −21 | −25 | −37 | −43 | −48 | −52 |

### Perfil

- **Vozes:** loop de 3,0 s. Agudo com 2728 ciclos (909,3 Hz) e grave com 2273 (757,7 Hz, terça menor abaixo). O grave é criação nossa. A razão das alturas do modelo, 13/16, daria 739 Hz.
- **Harmônicos:** linha `3m55` nas duas vozes.
- **Ataque:** `glide` `[0, −250] [0,1, −185] [0,2, −100] [0,3, −50] [0,4, −17] [0,6, 0]`. O grave entra ~40 ms depois, para os dois não soarem como uma peça só.
- **Movimento:** `flutter` ~0,05. A oscilação maior de `3m55` vem da reverberação.
- **Release:** −22 dB em 80 ms, com cauda curta e baixa.
- **Timings:** `14 / 12 / 12` (hoje `6 / 12 / 14`).

## Etapas

1. **Sintetizador.** Adicionar em `synth.mjs` um glide de release opcional por voz (`releaseGlide`, segundos a partir do fim do loop, começando em `[0, 0]`) e validá-lo em `profile.mjs`. Perfis sem o campo têm de gerar arquivos idênticos aos de hoje. O resto já existe, porque `cycles` aceita tons fora da série e `glide` aceita qualquer valor em cents.
2. **Perfis.** Escrever os três JSON à mão, no modo estatístico, com os números acima. Não rodar `analyze` nem `fit` neles.
3. **Conferência.** Feita nas sete variantes com um script avulso: harmônicos a 0,1 dB das tabelas, tom a menos de 1 cent, subida e descida conforme o perfil e emenda exata. Falta trazer essa conferência para o repositório com os perfis finais. `compare.mjs` não serve, porque mediria também o ruído da cena.
4. **Escuta.** Uma página por horn com o trecho da referência e as variantes no mesmo volume: Jericó limpa e com ronco, Transatlântico com 2 e 3 sinos, Britânico com 1 e 2. **Você escolhe antes de qualquer integração.**
5. **Integração.** Render em `audio-src/<id>/master.wav`, `meta.json` com `equal_gain` e os pontos de loop do perfil, `build_sounds.py`, novos timings e remoção de `.silent()`. Isso libera também o apito de trem. Conferir se a hélice da Jericó acompanha a subida de 2 s.
6. **Notas.** Como nas outras 12: um conjunto de clipes por nota, feito do rascunho por `horn-clips.mjs`, com a tela de afinação.
7. **Fechamento.** Legendas, receitas, `SILENT` em `DistributionAndCatalogTest`, `SilentHornTest`, testes novos, `matriz-regressao.md`, `matriz-audio.md`, créditos, changelog e `mod-docs`. Testes nos perfis Ferrovia, Voo e Base.

Ordem sugerida: Britânico (não precisa da etapa 1), Transatlântico, Jericó.

As gravações ficam fora do repositório e da página publicada, porque a origem e a licença não estão registradas.

## Rodadas de escuta

**Rodada 1, 23/12/2026**

| Horn | Resultado |
| :-- | :-- |
| Britânico | **Escolhido:** os dois tubos |
| Jericó | Uivo com ronco, mas agudo e estridente, com pouco ronco |
| Transatlântico | Sem escolha. Início abrupto, já começa no pico |

**Rodada 2, em escuta.** Substitui os valores das seções 1 e 2 onde houver diferença.

- **Jericó:** tom de 460 ou 375 Hz em vez de 606, dentro da faixa medida. Corte de 4–5 dB por oitava acima de 900 Hz. Tons do eixo 16–18 dB acima da medida e em fase, para o ronco pulsar a cada volta. Aqui o ouvido vale mais que a gravação.
  - *Ajuste depois da rodada 2:* o uivo soava como "i" e deve ser mais grave, como "e". A causa é a energia em 1,4–3,6 kHz, que também domina a gravação. As variantes `e_aberto`, `e_fechado` (410 Hz) e `e_grave` (345 Hz) recebem a envoltória de um "e": primeira ressonância em 430 ou 580 Hz na frente, vale perto de 1,1 kHz, segunda ressonância mais fraca em 1,8–2,0 kHz e corte de 18 dB por oitava acima disso. Uivo e ronco continuam no mesmo eixo, então o ronco também desce (82 ou 69 pulsos por segundo).
  - **Escolhido:** uivo em "é" (`e_aberto`, 410 Hz, 328 voltas em 4 s).
  - *Glitch na passagem para a queda:* o tom caía já dentro do cruzamento de 3 ticks, e no jogo os dois canais ainda entram em fases diferentes do eixo. O nível oscilava vários dB. Agora o tom fica parado a partir de 1,8 s e nos primeiros 200 ms da queda. No jogo, `HornDefinition.pulse(82)` faz o `PulseLock` alinhar os clipes, com cruzamento linear. A variação lenta de rotação caiu de 2 para 0,2 cent, porque se acumula e desfaz o alinhamento (com 2 cents, até 7,4 dB). Soltando em qualquer ponto do loop, a oscilação fica em 0,8 dB na mediana e 1,7 dB no pior caso, a mesma do loop sozinho (0,6 e 1,6 dB). Se a rotação da sirene mudar, mudar também o `pulse`.
  - **Integrado** com tempos `40/10/55` e notas 0,84 / 1 / 1,19. O clipe inicial passa 5 voltas do início do loop, porque nas outras notas o jogo arredonda a troca para ticks.
  - Volume: o ronco pulsa e limita os picos, então o loop fica em −17,3 LUFS, contra cerca de −13,5 das outras horns.
- **Britânico, integrado:** tempos `16/12/13` e as mesmas notas. As duas vozes foram ajustadas em menos de 2 cents, para 910 e 758,3 Hz (6:5 exato), e a sustentação começa 100 ms depois. Assim o som inteiro se repete 151,67 vezes por segundo e usa o mesmo alinhamento (`pulse`).
- **Transatlântico:** sem o estouro do ataque. O vapor sai primeiro, depois o sino grave e o agudo, com o tom subindo 160 cents. Volume cheio em ~0,8 s ou ~1,4 s, o que pede `startTicks` de 20 ou 32. 
  - **Escolhido:** três sinos, início médio.
  - **Integrado** com tempos `22/20/29` e notas 0,84 / 1 / 1,19. Os sinos foram ajustados em até 3 cents, para 132, 160,29 e 188,57 Hz (14:17:20), com loop de 3,5 s. O som inteiro se repete 9,43 vezes por segundo e usa o `pulse`.

**Rodada 3, 26/12/2026, aprovada por enquanto.** O Transatlântico e o Britânico soavam secos perto da `steam_chime_whistle`. Os dois passam a seguir o padrão [Full of air](../tools/audio/synth/README.md#full-of-air), que vale para toda buzina de vapor, ar ou apito. Isto substitui o que as seções 2 e 3 dizem sobre vapor, `flutter` e a medida de −31 dB como teto.

| Medida nos clipes, 25 notas | `steam_chime_whistle` | Transatlântico, antes → agora | Britânico, antes → agora |
| :-- | :-- | :-- | :-- |
| Ar entre os tons (dB) | −11 a −8 | −21 a −16 → −9 a −6 | −31 a −28 → −10 a −7 |

Tom, proporção entre os harmônicos, subida de tom e tempos não mudaram. O ar do Transatlântico desce até mais grave, como os sinos dele, e ainda sai um pouco antes do tom. O sopro do início do Britânico continua.

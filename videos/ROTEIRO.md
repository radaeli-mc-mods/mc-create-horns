# Roteiro Base — YouTube Short: *Create: Horns & Whistles*

> **Objetivo:** Apresentar todas as **12 buzinas mecânicas** do mod em formato curto e dinâmico (**YouTube Shorts**), destacando a variedade sonora, a troca de tons com a Wrench e o alcance realista à distância, mantendo transições polidas, divertidas e fiéis à estética do mod.

---

## 1. Visão Geral e Especificações Técnicas

| Parâmetro | Especificação |
| :--- | :--- |
| **Formato** | Vertical `9:16` (`1080 × 1920`) — YouTube Shorts / Reels / TikTok |
| **Taxa de quadros** | `60 fps` (alinhada ao vídeo bruto) |
| **Duração alvo** | **`~58.0s`** (`~3480` frames — estritamente abaixo de `60s`) |
| **Vídeo bruto** | `videos/raw-footage-complete.mp4` (`1920×1080`, `60 fps`, HEVC + AAC 48 kHz, `189.40s`) |
| **Índice de clipes** | 18 trechos mapeados em `videos/timestamps.txt` e `videos/src/data/clips.ts` |

### Safe Zones (YouTube Shorts)
- **Topo (`0–180px`):** manter livre para barra de status/título da UI do app.
- **Base (`1560–1920px`):** manter livre de textos críticos (área ocupada por canal, título do Short e barra de progresso).
- **Margem direita (`920–1080px`):** evitar textos/badges essenciais na metade inferior (botões de curtir, comentar e compartilhar).

### Estratégia de Enquadramento (`16:9 → 9:16`)
- **Clipes individuais das horns (Ato 1):** recorte vertical centralizado (ou card centralizado com fundo temático do tier) para manter o bloco da horn e as partículas sempre nítidos no centro da tela.
- **Troca de tons (Ato 2):** grid `2×2` simultâneo dentro da área segura central, com cada célula em `16:9` ou `4:3` ajustado.
- **Comparativo de alcance (Ato 3):** atenção especial ao campo de visão horizontal na filmagem `5m → 75m` (enquadramento que preserve a referência visual das duas horns e do deslocamento).

### Assets Disponíveis no Repositório
- **Gravação bruta:** `videos/raw-footage-complete.mp4` (será fatiada/transcodificada em H.264 para `videos/public/clips/` via FFmpeg para preview fluido no Remotion Studio).
- **Renders 3D oficiais:** `tools/media-kit/assets/renders/*.png` (todas as 12 horns, incluindo `ship_foghorn.png` para a transição da intro).
- **Áudios nativos do mod:** `shared/src/main/resources/assets/create_horns/sounds/horns/` (`start.ogg`, `loop.ogg`, `end.ogg`, `oneshot.ogg`), úteis para a queda da **Cargo Ship Foghorn** na intro e micro-feedbacks sonoros de transição.

---

## 2. Identidade Visual & Linguagem de Transições

### Paleta e Tipografia (alinhadas ao Media Kit)
- **Fonte principal:** `Montserrat` (pesos `500` / `700` / `800`, mesma família usada em `docs/gallery/media-kit/preview.html`).
- **Base neutra:** fundo escuro industrial `#161412` e pergaminho quente `#F4ECD0` para textos/cards.
- **Cores por Tier (`tools/media-kit/manifests/media-kit.json`):**
  - **Light (Tier 1):** Accent `#86C9A8` · Wash `#E9F5EE` · Tint `#DDF0E5`
  - **Medium (Tier 2):** Accent `#EFAA7C` · Wash `#FCEEE2` · Tint `#FAE3CF`
  - **Heavy (Tier 3):** Accent `#A99DE3` · Wash `#F0EDFA` · Tint `#E7E2F7`
  - **Colossal (Tier 4):** Accent `#86BCE2` · Wash `#EAF2F9` · Tint `#DBEAF5`

### Linguagem de Transições (Elegante, Polida e Divertida)
1. **Intro → Bloco 1 (Transição Assinatura — Queda da Cargo Ship Foghorn):**
   - O render 3D da **Cargo Ship Foghorn** (`ship_foghorn.png`) cai do topo da tela com aceleração gravitacional e leve inclinação.
   - Ao pousar no centro, aplica *squash-and-stretch*, gera impacto visual (partículas/vapor estilizado) e dispara o som real da `ship_foghorn` (`start.ogg` + `loop.ogg`).
   - Enquanto o loop sustenta, **toda a tela estremece** (*camera shake* crescente, remetendo ao *camera shake* nativo dos horns Tier 4) e ondas sonoras concêntricas se expandem do bocal da horn, limpando a tela em *radial wipe* para revelar o primeiro clipe.
2. **Entre horns do mesmo tier:**
   - Transição rápida e musical (*whip-slide* lateral ou *brass pulse* de `8–10` frames, `~0.15s`) sincronizada com a troca do card/badge inferior.
3. **Entre tiers (`Light → Medium → Heavy → Colossal`):**
   - *Mechanical Shutter / Tier Stamp* (`~0.40s`–`0.45s`): faixa diagonal ou placa metálica com a cor do novo tier e o nome do tier, marcando a escalada de porte, volume e alcance.
4. **Showcase de Horns → Grid `2×2` de Troca de Tons:**
   - *Mechanical Unfold / Split* em 4 quadrantes (remetendo ao encaixe de uma Wrench girando e abrindo os 4 painéis simultaneamente).
5. **Grid `2×2` → Cena de Range:**
   - *Soundwave Radar Sweep*: pulso circular que parte do centro e expande até abrir a cena externa de distância (`5m → 75m`).
6. **Cena de Range → Outro:**
   - *Clean Curtain / Fade* suave para o card final do mod.

---

## 3. Mapa de Tempo (Timeline — `~58.0s`)

| Ato | Seção | Faixa de Tempo | Duração | Objetivo |
| :--- | :--- | :--- | :--- | :--- |
| **Ato 0** | **Intro + Queda da Cargo Ship Foghorn** | `00:00.0 – 00:03.5` | `3.5s` | Hook imediato + impacto + screen shake + transição para Tier 1 |
| **Ato 1** | **Showcase Individual (12 Horns)** | `00:03.5 – 00:30.0` | `26.5s` | Apresentar todas as 12 horns em ordem crescente de porte (Tiers 1–4) |
| **Ato 2** | **Troca de Tons (Grid 2×2)** | `00:30.0 – 00:39.5` | `9.5s` | Mostrar 4 horns juntas, tocando 2 alterações de tom em cada uma |
| **Ato 3** | **Comparativo de Alcance** | `00:39.5 – 00:55.7` | `16.2s` | Rodar o clipe `range_comparison` (`16.15s`) completo até o final |
| **Ato 4** | **Outro / Fechamento** | `00:55.7 – 00:58.0` | `2.3s` | Logo, versão/loader e CTA limpo para encerrar o Short |

---

## 4. Roteiro Detalhado Cena a Cena

### Ato 0 — Intro & Queda da Cargo Ship Foghorn (`00:00.0 – 00:03.5`, `3.5s`)

- **`00:00.0 – 00:01.4` (`1.4s`) — Abertura / Hook:**
  - Fundo `#161412` com vinheta sutil e texto central direto: **"Create: Horns & Whistles"** + subtítulo **"12 Mechanical Horns"**.
- **`00:01.4 – 00:01.85` (`0.45s`) — Queda e Impacto:**
  - A **Cargo Ship Foghorn** (`ship_foghorn.png`) despenca do topo sobre o card, acerta o "chão" com *squash-and-stretch* e impacto seco.
- **`00:01.85 – 00:03.5` (`1.65s`) — Loop + Screen Shake + Transição:**
  - Disparo imediato de `ship_foghorn/start.ogg` → `loop.ogg`.
  - A tela inteira vibra com *screen shake* progressivo, enquanto anéis concêntricos na cor Colossal (`#86BCE2`) e `#F4ECD0` expandem a partir da horn e abrem a cena para a primeira horn do Tier 1.

---

### Ato 1 — Todas as 12 Horns (Clipes Individuais) (`00:03.5 – 00:30.0`, `26.5s`)

Cada horn recebe seu clipe individual recortado do bruto, acompanhado de um HUD limpo na área segura com: **selo do Tier**, **nome da horn**, **alcance em blocos** (conforme `README.md`) e **miniatura 3D** do `media-kit`.

| # | Tier | Horn | Clip ID (`timestamps.txt`) | Bruto | Recorte no Short | Foco Visual & Sonoro | Alcance (HUD) |
| :-: | :--- | :--- | :--- | :---: | :---: | :--- | :---: |
| 1 | **Light** | Bike Bell | `t1_bike_bell` | `6.30s` | `~1.8s` | 2 toques rápidos e cristalinos (*one-shot*) | `24 blocks` |
| 2 | **Light** | Bulb Horn | `t1_bulb_horn` | `5.15s` | `~1.8s` | 2 apertos cômicos da pera de borracha | `28 blocks` |
| 3 | **Light** | Scooter Horn | `t1_scooter_beep` | `6.45s` | `~1.9s` | Ataque curto + sustain agudo | `32 blocks` |
| — | *Transição* | *Tier Stamp → Medium* | — | — | `~0.4s` | *Placa/shutter `#EFAA7C` ("Medium Tier")* | — |
| 4 | **Medium** | Classic Klaxon | `t2_klaxon_horn` | `7.84s` | `~2.0s` | Rotor girando na gaiola aberta + som "awooga" | `64 blocks` |
| 5 | **Medium** | Dual Snail Horn | `t2_car_dual_horn` | `7.55s` | `~2.0s` | Harmonia dupla dos dois caracóis | `72 blocks` |
| 6 | **Medium** | Coiled Brass Bugle | `t2_brass_bugle` | `7.90s` | `~2.0s` | Válvula rotativa + timbre de fanfarra | `80 blocks` |
| — | *Transição* | *Tier Stamp → Heavy* | — | — | `~0.4s` | *Placa/shutter `#A99DE3` ("Heavy Tier · Train Whistles")* | — |
| 7 | **Heavy** | Dual Truck Air Horn | `t3_truck_airhorn` | `8.20s` | `~2.1s` | Tampas metálicas abrindo com o sopro | `160 blocks` |
| 8 | **Heavy** | 5-Chime Train Horn | `t3_diesel_train_horn` | `8.80s` | `~2.2s` | Acorde encorpado de 5 cornetas | `200 blocks` |
| 9 | **Heavy** | Multi-Tone Steam Whistle | `t3_steam_chime_whistle` | `9.60s` | `~2.2s` | Braço mecânico + vapor nas 3 câmaras | `192 blocks` |
| — | *Transição* | *Tier Stamp → Colossal* | — | — | `~0.4s` | *Placa/shutter `#86BCE2` ("Colossal Tier")* | — |
| 10 | **Colossal** | Cargo Ship Foghorn | `t4_ship_foghorn` | `9.40s` | `~2.4s` | Bloco duplo monumental + grave profundo | `384 blocks` |
| 11 | **Colossal** | Airship Tyfon | `t4_airship_tyfon` | `10.10s` | `~2.4s` | Sopro grave para dirigíveis (*Create Aeronautics*) | `448 blocks` |
| 12 | **Colossal** | Submarine Klaxon | `t4_submarine_klaxon` | `8.50s` | `~2.5s` | Alarme de imersão (*waterlogged* / submerso) | `320 blocks` |

*(Os ~`0.5s` restantes da janela de `26.5s` absorvem as micro-transições de `~8–10` frames entre horns do mesmo tier.)*

---

### Ato 2 — Troca de Tons com Wrench em Grid `2×2` (`00:30.0 – 00:39.5`, `9.5s`)

- **Conceito:** Os **4 clipes de Wrench** ficam visíveis **ao mesmo tempo em um grid `2×2`** na tela (`wrench_t1`, `wrench_t2`, `wrench_t3`, `wrench_t4`), com título superior **"Tune Any Horn with a Wrench"**.
- **Layout do Grid `2×2`:**
  - **Superior Esquerdo (`Light` `#86C9A8`):** `wrench_t1` — Bulb Horn
  - **Superior Direito (`Medium` `#EFAA7C`):** `wrench_t2` — Coiled Brass Bugle
  - **Inferior Esquerdo (`Heavy` `#A99DE3`):** `wrench_t3` — 5-Chime Train Horn
  - **Inferior Direito (`Colossal` `#86BCE2`):** `wrench_t4` — Cargo Ship Foghorn
- **Coreografia (~`2.2s`–`2.4s` por quadrante, áudio exclusivo do quadrante ativo):**
  1. **Q1 (`wrench_t1`):** borda acende na cor `#86C9A8`; mostra **2 alterações de tom** consecutivas (`Pitch 1 → Pitch 2 → Pitch 3`).
  2. **Q2 (`wrench_t2`):** foco desliza para o quadrante `#EFAA7C`; toca **2 alterações de tom**.
  3. **Q3 (`wrench_t3`):** foco desliza para o quadrante `#A99DE3`; toca **2 alterações de tom**.
  4. **Q4 (`wrench_t4`):** foco desliza para o quadrante `#86BCE2`; toca **2 alterações de tom**.
- **Nota de edição:** os clipes brutos de Wrench têm entre `5.35s` e `18.81s`; na etapa de decupagem, vamos pinçar os sub-timestamps exatos onde ocorrem as **2 trocas de tom mais limpas** de cada clipe.

---

### Ato 3 — Comparativo de Alcance (`00:39.5 – 00:55.7`, `16.2s`)

- **Clipe:** `range_comparison` (`02:44.948 -> 03:01.102`, **`16.15s`**) — **exibido integralmente até o final**, sem cortes de conteúdo.
- **Overlays durante a cena:**
  - Cabeçalho discreto no topo seguro: **"Realistic Long-Range Audio"**.
  - Rótulo comparativo limpo: **Tier 2** vs **Tier 4**.
  - Indicador progressivo de distância (`5m → 75m`) sincronizado com o afastamento na gravação.

---

### Ato 4 — Outro / Fechamento (`00:55.7 – 00:58.0`, `2.3s`)

- **Visual:** Card final no estilo do Media Kit (`#161412` + `#F4ECD0`) com miniatura das horns em destaque.
- **Texto:**
  - **Create: Horns & Whistles**
  - *12 Mechanical Horns · Create 6 · NeoForge 1.21.1*
  - Chamada curta (ex.: *Download on Modrinth & CurseForge*).

---

## 5. Pontos para Exercitarmos Ponto a Ponto

1. **Duração total e ritmo do Ato 1:** confirmar se o teto de **`~58s`** (abaixo de `60s` para Shorts) está ideal e se alguma horn específica precisa de mais ou menos tempo de tela.
2. **Coreografia da Intro (Cargo Ship Foghorn):** definir se a queda usa apenas o render 3D `ship_foghorn.png` com animações Remotion + `.ogg` nativo, ou se também combina com o clipe `logo_ship_foghorn` (`182.105 -> 187.505`).
3. **Enquadramento `9:16` dos clipes `16:9`:** escolher entre **zoom vertical full-bleed** (preenchendo toda a altura) ou **janela central estilizada** com fundo temático da cor do tier + HUD acima/abaixo.
4. **Transições entre horns e entre tiers:** refinar o estilo exato do *whip-slide* / *brass pulse* e do *Tier Stamp* para equilibrar elegância e diversão.
5. **Comportamento dos quadrantes inativos no Grid `2×2`:** decidir se os 3 quadrantes sem foco ficam em vídeo pausado/escurecido, câmera lenta muda ou em loop visual sutil enquanto o quadrante ativo toca as 2 trocas de tom.
6. **Overlays do Range e Outro:** ajustar exatamente quais rótulos aparecem no `range_comparison` (`5m → 75m`) e o texto final do CTA.

---
name: create-horn-sfx
description: >-
  Fluxo completo para gerar, validar por forma de onda/espectrograma, masterizar,
  recortar e integrar no jogo o SFX de uma buzina do mod Create: Horns & Whistles
  usando o MCP ElevenLabs, o pipeline tools/audio/build_sounds.py e o ajuste de
  timings em HornDefinitions.java. Use sempre que o usuário pedir para criar,
  gerar, substituir ou refinar o áudio/SFX de uma buzina do mod.
---

# Create Horn SFX

Fluxo ponta a ponta para produzir e integrar o SFX de qualquer `<horn_id>` do catálogo de **Create: Horns & Whistles** (`PRD.md` §3).

> **O mod não toca mais as gravações.** Este fluxo produz a gravação de referência em `audio-src/`. O som do jogo é sintetizado a partir dela, um conjunto de clipes por nota: depois da Etapa 5, siga [tools/audio/synth/README.md](../../../tools/audio/synth/README.md) para analisar, sintetizar e gerar os clipes. Um blip entre `start` e `loop` no jogo se investiga nos clipes sintetizados e em `HornVoice`.

> **Vapor, ar comprimido e apitos soam encorpados de ar.** Toda buzina dessa família segue o padrão da `steam_chime_whistle` atual: ruído de ar entre os tons (cerca de 11 dB abaixo deles), harmônicos agitados pelo fluxo e ar que abre e fecha junto com o tom, em todas as notas. Receita em [Full of air](../../../tools/audio/synth/README.md#full-of-air). Antes de entregar, `node tools/audio/synth/air.mjs <horn_id>` tem de dar `ok`, e a aprovação de ouvido é do usuário.

## Pré-requisitos do projeto

- **Pipeline de áudio:** [build_sounds.py](../../../tools/audio/build_sounds.py) e guia [audio-src/README.md](../../../audio-src/README.md) (Python 3.10+ e `ffmpeg`/`ffprobe` no PATH).
- **Definições e timings:** [HornDefinitions.java](../../../shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java).
- **Reprodução e crossfade:** [HornVoice.java](../../../shared/src/main/java/com/radaeli/create_horns/client/HornVoice.java) (`CROSSFADE_TICKS = 3`, handoff em `startTicks - CROSSFADE_TICKS`) e [HornSoundInstance.java](../../../shared/src/main/java/com/radaeli/create_horns/client/sound/HornSoundInstance.java) (crossfade equal-power).
- **Script de análise da skill:** [analyze_takes.py](./scripts/analyze_takes.py).

> **Nota Windows/Sandbox:** se `python` apontar para o alias da Microsoft Store (`WindowsApps\python.exe`), o sandbox pode falhar ao executá-lo; execute comandos `python` com bypass de sandbox quando necessário.

---

## Etapa 1 — Levantamento da buzina

Antes de gerar qualquer áudio, leia:
1. `PRD.md` (§3 Catálogo) — confirme `mode` (`oneshot` ou `three_part`), tier e identidade sonora.
2. `docs/models/<horn_id>.md` — confira o mecanismo físico (diafragma, vapor, bulbo, sino etc.) e intenções de animação.
3. `audio-src/<horn_id>/meta.json` — verifique `mode`, `muffled_variant` e `quality`.
4. `HornDefinitions.java` — anote `.timing(startTicks, minSustainTicks, endTicks)` (ou `.oneshotTicks(...)`) e `.tuned(hz)`.

---

## Etapa 2 — Geração no MCP ElevenLabs (`eleven_text_to_sound_v3`)

1. Use o fluxo de nós para poder configurar parâmetros do modelo:
   - `creative_add_flow_node` com:
     - `node_type`: `"sfx"`
     - `model_id`: `"eleven_text_to_sound_v3"`
     - `label`: `"<Nome da Buzina> SFX"`
     - `model_parameters`:
       - `three_part`: `duration_seconds` entre `5.5` e `7.0`, `prompt_influence: 0.5`, `loop: false` (queremos ataque + sustain contínuo + release natural em um único master).
       - `oneshot`: `duration_seconds` entre `1.5` e `3.0`, `prompt_influence: 0.5`, `loop: false`.
   - **Regras de prompt (ElevenLabs SFX v3):**
     - Curto, concreto e sem termos visuais/cinemáticos; descreva um único som isolado (`isolated close-mic recording, no background noise`).
     - Para `three_part`: peça explicitamente **um único toque sustentado** com tom constante (`single sustained ... blast, steady constant pitch, crisp onset and clean natural decay`).
     - Vapor, ar comprimido e apitos: peça o ar dentro do som (`breathy, full-bodied, strong rushing air flow through the whistle`). Isso não é ruído de fundo.
   - Evite ruído de ambiente (mar, vento, motor, tráfego): o mod faz atenuação no mundo.
2. Dispare com `creative_run_flow_nodes` deixando `generations_count` no padrão (4 takes). **Nunca repita a chamada para tentar de novo** (gera cobrança duplicada).
3. Aguarde com `schedule` (`DurationSeconds: 12`) em vez de polling em loop.
4. Quando o timer disparar:
   - Chame `creative_get_generations` (sem custo) para obter os `full_res_url` dos 4 takes.
   - Chame `creative_show_flow_results` com `flow_id` e `session_ids` para exibir o player diretamente ao usuário.

---

## Etapa 3 — Análise da onda/espectrograma e confirmação do take

1. Baixe os 4 `.mp3` para `<artifactDir>/scratch/<horn_id>/`.
2. Rode o script de análise:
   ```powershell
   python .agents/skills/create-horn-sfx/scripts/analyze_takes.py "<artifactDir>\scratch\<horn_id>"
   ```
3. **Inspecione visualmente** as imagens `*_wave.png` e `*_spec.png` com `read_file` (não confie apenas nas métricas). Avalie:
   - Clipping (`clipped_samples == 0`), pico e DC offset.
   - Silêncio limpo antes do ataque e após a cauda (sem ruído de fundo).
   - Para `three_part`: região de sustain longa e plana (baixo `steady_rms_std_db`, sem quedas de banda no espectrograma), pitch estável (`f0_std_hz` baixo) e rampa de release natural.
   - Para `oneshot`: transiente de ataque nítido e cauda limpa sem corte abrupto.
4. Para `three_part`, valide o corte de loop nos 1–2 melhores takes usando `build_sounds.py` (zero-crossing + crossfade de 40 ms) em memória/scratch antes de alterar arquivos do projeto.
5. **PARE e peça confirmação ao usuário**, entregando:
   - Tabela comparativa dos 4 takes (pico, sustain, $f_0$, release, veredito).
   - Links clicáveis para os `.wav`, `*_wave.png`, `*_spec.png` e o link do Flow no ElevenLabs.
   - Pergunta explícita: **qual take seguir** e se deseja **ajuste de timbre** (mais grave/agudo, mais corpo/sub-grave, mais brilho ou menos agudo).

---

## Etapa 4 — Trimming, ajuste de timbre/EQ e confirmação de timbre

Com o take escolhido e as orientações de timbre do usuário:

1. Monte o processamento via `ffmpeg` gerando `PCM 24-bit WAV mono 44.1 kHz`:
   - **Trimming:** corte logo antes do ataque (ex.: 20–30 ms antes do onset) e após a cauda cair abaixo de `-55 dB`.
   - **Mudança de tom (se pedida):** prefira resample de alta precisão (`asetrate=44100*ratio,aresample=44100:resampler=soxr:precision=28`, onde `ratio = 2^(semitones/12)`) em vez de pitch-shifters FFT, preservando 100% da coerência de fase dos harmônicos.
   - **EQ de timbre (se pedido):** ex. `highpass` (limpar sub-sônico), `lowshelf` / `equalizer` (corpo/grave), `highshelf` (domar agudos estridentes).
   - **Headroom:** aplique ganho conservador (ex.: pico em `-4` a `-6 dBFS`) e **não** comprima/limite — o `build_sounds.py` normaliza o master inteiro com ganho linear único (`-14 LUFS`, `TP <= -1.0 dBTP`).
2. Renderize `master_wave.png`, `master_spec.png` e imprima o envelope RMS de 100 em 100 ms para conferir onde o ataque estabiliza e exatamente onde a cauda de release começa.
3. **Confirmação de timbre:** se houve alteração relevante de pitch/EQ que o usuário ainda não ouviu, apresente o master processado (`.wav` + onda + espectrograma) e confirme o timbre antes ou logo após o build; se o usuário já aprovou seguir direto para o jogo, avance para a Etapa 5 e entregue o `master.wav` junto com o resultado do `--check`.

---

## Etapa 5 — Recorte (`meta.json`) e build no pipeline

1. Salve o master final em `audio-src/<horn_id>/master.wav`.
2. Atualize `audio-src/<horn_id>/meta.json`:
   - Remova `"placeholder": true`.
   - Para `three_part`, escolha os pontos olhando o envelope RMS real do master:
     - `attack_end_ms`: fim do ataque audível (`<= loop_start_ms`).
     - `loop_start_ms`: após o ataque estabilizar (normalmente `300–900 ms`).
     - `loop_end_ms`: **~100–150 ms antes do início da queda de release**. Isso garante que `end.ogg` comece com ~2–3 ticks de sustain pleno durante o crossfade `loop -> end` antes de decair naturalmente.
   - Preencha `credits` conforme a validação de `build_sounds.py`:
     ```json
     "credits": {
       "title": "<Descrição curta do som>",
       "author": "Create: Horns & Whistles (generated via ElevenLabs Sound Effects v3)",
       "source_url": "<URL do Flow no ElevenLabs>",
       "license": "CC0-1.0",
       "modifications": "<resumo do trimming, pitch, EQ, mono 44.1 kHz, normalized>"
     }
     ```
3. Execute o pipeline e a checagem:
   ```powershell
   python tools/audio/build_sounds.py --only <horn_id>
   python tools/audio/build_sounds.py --only <horn_id> --check
   ```
4. Valide na saída do `--check`:
   - `CHECK PASSED`
   - Todos os `.ogg` do `<horn_id>` com status `ok` (`TP <= -1.0 dBTP`, mono `44100 Hz`)
   - Para `three_part`: `seam loop end->start ... PASS` (e `seam loop_muffled` se `muffled_variant: true`).

---

## Etapa 6 — Implementação no jogo e ajuste de timings

1. Converta as durações reais exibidas pelo `--check` em ticks do Minecraft (`20 ticks = 1.0 s`, `round(dur_s * 20)`):
   - **`three_part`:** atualize `.timing(startTicks, minSustainTicks, endTicks)` em [HornDefinitions.java](../../../shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java):
     - `startTicks = round(start_dur_s * 20)` — **obrigatório bater com `start.ogg`**, pois `HornVoice` faz o handoff em `startTicks - CROSSFADE_TICKS`. Se `startTicks` ficar maior que o clipe real, surge um buraco/blip entre `start` e `loop`.
     - `endTicks = round(end_dur_s * 20)` — alinha o encerramento do servidor e o envelope de animação com a cauda real de `end.ogg`.
   - **`oneshot`:** atualize `.oneshotTicks(round(oneshot_dur_s * 20))`.
2. Se o usuário pediu ajuste nas notas/afinações da Wrench, a afinação é livre no jogo; a nota do meio vem de `.tuned(hz)` em `HornDefinitions.java`.
3. Compile e valide a suíte de regressão (catálogo, `sounds.json`, OGGs e ciclos por nota):
   ```powershell
   $env:GRADLE_USER_HOME = "$PWD\.gradle-create_horns"
   .\gradlew check-neoforge-1.21.1
   ```
   Confirme `BUILD SUCCESSFUL` com 0 falhas e 0 testes ignorados.

---

## Etapa 7 — Entrega e verificação in-game

Apresente ao usuário um resumo objetivo com:
- Parâmetros aplicados no master (pitch, EQ, `loop_start_ms`, `loop_end_ms`, `attack_end_ms`).
- Tabela do `--check` (`start`/`loop`/`end` ou `oneshot`, durações, True Peak, LUFS, resultado da emenda).
- Timings atualizados em `HornDefinitions.java` e confirmação do build Gradle.
- Links clicáveis para `master.wav`, `meta.json` e os gráficos de onda/espectrograma.

Se o usuário enviar uma gravação in-game relatando blip/glitch em transições, verifique sempre nesta ordem:
1. `startTicks` / `endTicks` em `HornDefinitions.java` vs duração real de `start.ogg` / `end.ogg`.
2. Margem de sustain no início de `end.ogg` (~100–150 ms antes da queda).
3. Crossfade equal-power (`CROSSFADE_TICKS`) em `HornVoice.java` e `HornSoundInstance.java`.
4. Em som quase puro, o buraco vem da fase entre os dois canais. Se o som inteiro se repete numa taxa única, declare `.pulse(...)` em `HornDefinitions.java` (ver `PulseLock.java`), com tom parado nos cruzamentos e `start_overlap_ms` de um número inteiro de pulsos.

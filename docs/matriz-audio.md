# Matriz de Áudio — Substituição de Placeholders

Acompanhamento da troca dos sons provisórios (`placeholder: true`) pelos SFX definitivos de cada buzina do catálogo (`PRD.md` §3), seguindo o fluxo da skill `create-horn-sfx`.

**Progresso geral:** `12 / 12` concluídos (`100%`) 🎉

- **Tier 1 (Leve):** `3 / 3` ✅
- **Tier 2 (Médio):** `3 / 3` ✅
- **Tier 3 (Pesado):** `3 / 3` ✅
- **Tier 4 (Colossal):** `3 / 3` ✅

---

## Matriz das 12 buzinas

| Tier | ID | Nome (pt-BR) | Modo | Status | Timings (`HornDefinitions.java`) | Origem / Flow | QA in-game | Notas |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :---: | :--- |
| 1 Leve | `bike_bell` | Campainha de Bicicleta | `oneshot` | ✅ Gerado | `oneshot: 19` (`repeat: 9`) | [ElevenLabs Flow](https://elevenlabs.io/app/flows/97u6jevLUmoAX82f56Rz) (R2 Take 2) | [ ] | Piloto T1 · ida+volta · `q4` · `0,95 s` · `CHECK PASSED` |
| 1 Leve | `bulb_horn` | Buzina de Bulbo | `oneshot` | ✅ Gerado | `oneshot: 10` (`repeat: 10`) | [ElevenLabs Flow](https://elevenlabs.io/app/flows/rmCQctEX1fDauUy2MziK) (Take 1) | [ ] | Item de mão · `q4` · `0,51 s` · `CHECK PASSED` |
| 1 Leve | `scooter_beep` | Buzina de Scooter | `three_part` | ✅ Gerado | `6 / 6 / 8` | [ElevenLabs Flow](https://elevenlabs.io/app/flows/G030VwmlNbG5cn9eK85a) (Take 1) | [ ] | `q4` · `300–4980 ms` · `CHECK PASSED` |
| 2 Médio | `klaxon_horn` | Klaxon Clássico | `three_part` | ✅ Gerado | `7 / 8 / 14` | [ElevenLabs Flow](https://elevenlabs.io/app/flows/RDt2Ga2bIDDqomYAAIa1) (Take 3, +2 st) | [ ] | Piloto T2 · ~171 Hz · `350–3950 ms` · `CHECK PASSED` |
| 2 Médio | `car_dual_horn` | Buzina Caracol Dupla | `three_part` | ✅ Gerado | `5 / 8 / 8` | [ElevenLabs Flow](https://elevenlabs.io/app/flows/VPWvmDoXyDsXOWX7Z4Q1) (Take 2) | [ ] | 404/501 Hz · `250–5060 ms` · `CHECK PASSED` |
| 2 Médio | `brass_bugle` | Corneta Espiral de Latão | `three_part` | ✅ Gerado | `10 / 8 / 15` | [ElevenLabs Flow](https://elevenlabs.io/app/flows/lo0BiMxFOQ5xNSGPr3zk) (Take 1) | [ ] | ~459 Hz (Bb4) · `500–4500 ms` · `CHECK PASSED` |
| 3 Pesado | `truck_airhorn` | Corneta Pneumática Dupla | `three_part` | ✅ Gerado | `8 / 10 / 19` | [ElevenLabs Flow](https://elevenlabs.io/app/flows/jh9Kdur3lMUuvbJfzdI0) (Take 3) | [ ] | Piloto T3 · G#3+B3 · `400–4520 ms` · `CHECK PASSED` |
| 3 Pesado | `diesel_train_horn` | Buzina Ferroviária 5-Chimes | `three_part` | ✅ Gerado | `9 / 12 / 31` | [ElevenLabs Flow](https://elevenlabs.io/app/flows/DrHtAXWcIQqtd6Ltamdw) (Take 1, -2 st) | [ ] | 5-chimes · ~240/285 Hz · `450–4880 ms` · `CHECK PASSED` |
| 3 Pesado | `steam_chime_whistle` | Apito Multi-Tom a Vapor | `three_part` | ✅ Gerado | `10 / 12 / 39` | [ElevenLabs Flow](https://elevenlabs.io/app/flows/jyVaSHTpTxqqybtyZS8l) (Take 3) | [ ] | 3-chime · `500–3120 ms` · `CHECK PASSED` |
| 4 Colossal | `ship_foghorn` | Foghorn de Cargueiro | `three_part` | ✅ Gerado | `16 / 24 / 40` | [ElevenLabs Flow](https://elevenlabs.io/app/flows/Ln93KXz7vZWZlXwoRuKB) (Take 3) | [ ] | Piloto T4 · `-5 st` (~85 Hz) · `800–4850 ms` · `CHECK PASSED` |
| 4 Colossal | `airship_tyfon` | Tyfon de Dirigível | `three_part` | ✅ Gerado | `9 / 24 / 53` | [ElevenLabs Flow](https://elevenlabs.io/app/flows/zbyxcJgfUFv8rriohPEx) (Take 4) | [ ] | Multibloco 2×1 · ~130 Hz · `450–2150 ms` (`xf 60 ms`) · `CHECK PASSED` |
| 4 Colossal | `submarine_klaxon` | Klaxon de Submarino | `three_part` | ✅ Gerado | `10 / 16 / 25` | [ElevenLabs Flow](https://elevenlabs.io/app/flows/PXchud7vxMC7N4CAwxUW) (Take 2, -4 st) | [ ] | `muffled_variant` · ~230 Hz · `500–5500 ms` (`xf 60 ms`) · `CHECK PASSED` |

## Horns novas

Sintetizadas em `tools/audio/synth/drafts.mjs`, sem ElevenLabs. Medidas e escolhas em [sintese-novas-horns.md](sintese-novas-horns.md).

| Tier | ID | Nome (pt-BR) | Modo | Status | Timings | QA in-game | Notas |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: | :--- |
| 4 Colossal | `jericho_siren` | Sirene Jericho | `three_part` | ✅ Gerado | `40 / 10 / 55` | [ ] | 410 Hz sobre eixo de 82 Hz · `2000–6000 ms` · `CHECK PASSED` |
| 3 Pesado | `british_whistle` | Apito Britânico Duplo | `three_part` | ✅ Gerado | `16 / 12 / 13` | [ ] | 758/910 Hz · `800–3800 ms` · `CHECK PASSED` |
| 3 Pesado | `ocean_liner_whistle` | Apito de Transatlântico | `three_part` | ✅ Gerado | `22 / 20 / 29` | [ ] | 132/160/189 Hz · `1100–4600 ms` · `CHECK PASSED` |

---

## Legenda de status

- ⏳ **Placeholder** — som sintetizado provisório (`"placeholder": true` em `audio-src/<id>/meta.json`).
- 🔄 **Em produção** — takes gerados/em análise ou aguardando ajuste de timbre.
- ✅ **Gerado** — `master.wav` definitivo em `audio-src/<id>/`, `build_sounds.py --check` (`CHECK PASSED`), `HornDefinitions.java` sincronizado e build Gradle OK.
- 🎮 **Validado** — testado em jogo (ataque, loop sem clique, soltura, notas da Wrench e animação sincronizada).

## Como atualizar após cada buzina

1. Trocar o status na tabela de `⏳ Placeholder` para `✅ Gerado`, preenchendo os timings finais e o link do Flow.
2. Atualizar o contador no topo (`X / 12` e por Tier).
3. Marcar `[x]` em **QA in-game** depois de testar no cliente (e mudar o status para `🎮 Validado` quando aprovado).

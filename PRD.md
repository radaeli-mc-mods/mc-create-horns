# PRD — Create: Horns & Whistles

- **Status:** Draft v1.0 (escopo de produto fechado; implementação da base iniciada)
- **Mod ID:** `create_horns` · **Pacote base:** `com.radaeli.create_horns` · **Diretório:** `create-horns/`
- **Stack:** Minecraft `1.21.1` · NeoForge `21.1.x` · Java `21` · Create `6.0.10+` (obrigatório) · Flywheel `1.0` (via Create) · Sable `2.0.5+` e Create Aeronautics `1.3+` (opcionais)
- **Origem:** documento base `base_desenvolvimento.md` (ideia inicial), refinado com as respostas de 2026-12-10.

---

## 1. Visão do Produto

**Create: Horns & Whistles** adiciona buzinas veiculares físicas, da campainha de bicicleta ao foghorn de navio. Cada buzina é uma peça mecânica com modelo, animação e som próprios, e não um bloco genérico de som.

### Pilares
1. **Identidade física única.** Modelo 3D próprio, hitbox fiel e material coerente com o porte.
2. **Animação "juicy" sincronizada ao som.** Ataque, sustentação e soltura do áudio dirigem a animação (compressão, vibração, recuo, escape de ar/vapor).
3. **Escala acústica realista.** Buzinas grandes ecoam a centenas de blocos, sob controle do servidor.
4. **Mobilidade nativa.** Funciona em blocos fixos, **Trens do Create** e **Sublevels** (veículos do Sable/Aeronautics).

### Não-objetivos (v1.0)
- Sons gerados por síntese procedural (os sons são gravações editadas).
- Buzinas customizáveis peça a peça pelo jogador.
- Publicação nesta etapa (Modrinth/CurseForge fica para depois).

---

## 2. Decisões de Produto (2026-12-10)

| # | Tema | Decisão |
| :-- | :-- | :-- |
| 1 | Nome | **Create: Horns & Whistles**. Pasta `create-horns` e id `create_horns` ficam como estão. |
| 2 | Origem dos sons | Bibliotecas **CC0/CC-BY** (Freesound etc.), editadas no pipeline. Créditos CC-BY em `CREDITS.md`; a licença dos assets de áudio é declarada à parte da licença do código. |
| 3 | Modelos | Modelados no Blockbench no estilo visual do Create e validados por *frame sheet* offline. |
| 4 | Item de mão | Bloco para todas. **Item de mão** também para `bike_bell` e `bulb_horn`. |
| 5 | Acionamento em veículos | Redstone/Redstone Link **e** tecla própria (padrão `H`) para quem está sentado no veículo (toca todas as buzinas dele) **e** clique no bloco. |
| 6 | Trens com agenda | Mesmo esquema do Steam Whistle do Create: o maquinista toca manualmente e os trens automáticos tocam nos mesmos eventos em que o apito do Create toca. |
| 7 | Afinação | Painéis da **Wrench**: 25 notas, 4 acordes e estilo de toque (Curto, Normal, Expressivo). |
| 8 | Efeito no mundo | Assusta animais e acorda quem dorme, **progressivo por tier** (tabela na §4.6). Tudo configurável. |
| 9 | Antispam | Defaults **liberais** (§4.7); o servidor pode apertar. |
| 10 | Tremor de câmera | Tier 4: ligado por padrão, suave, desligável no config do cliente. |
| 11 | Submarino | Som abafado **só para quem está fora da água** quando a buzina está submersa. |
| 12 | Lançamento | Só com as **12 buzinas prontas**. |
| 13 | Idiomas | `en_us` e `pt_br`. |

---

## 3. Catálogo (12 buzinas, 4 tiers)

| Tier | ID | Nome (pt_br) | Alcance padrão | Áudio | Item de mão | Apito de trem | Estação de craft | Piloto |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| 1 Leve | `bike_bell` | Campainha de Bicicleta | 24 | one-shot | Sim | Não | Crafting Table | **Sim** |
| 1 Leve | `bulb_horn` | Buzina de Bulbo | 28 | one-shot | Sim | Não | Crafting Table | |
| 1 Leve | `scooter_beep` | Buzina de Scooter | 32 | 3 partes | Não | Não | Crafting Table | |
| 2 Médio | `klaxon_horn` | Klaxon Clássico | 64 | 3 partes | Não | Não | Crafting Table | **Sim** |
| 2 Médio | `car_dual_horn` | Buzina Caracol Dupla | 72 | 3 partes | Não | Não | Crafting Table | |
| 2 Médio | `brass_bugle` | Corneta Espiral de Latão | 80 | 3 partes | Não | Não | Crafting Table | |
| 3 Pesado | `truck_airhorn` | Corneta Pneumática Dupla | 160 | 3 partes | Não | Sim | Sequenced Assembly | **Sim** |
| 3 Pesado | `diesel_train_horn` | Buzina Ferroviária 5-Chimes | 200 | 3 partes | Não | Sim | Mechanical Crafter | |
| 3 Pesado | `steam_chime_whistle` | Apito Multi-Tom a Vapor | 192 | 3 partes | Não | Sim | Mechanical Crafter | |
| 4 Colossal | `ship_foghorn` | Foghorn de Cargueiro | 384 | 3 partes | Não | Não | Mechanical Crafter | **Sim** |
| 4 Colossal | `airship_tyfon` | Tyfon de Dirigível | 448 | 3 partes | Não | Não | Mechanical Crafter | |
| 4 Colossal | `submarine_klaxon` | Klaxon de Submarino | 320 | 3 partes | Não | Não | Sequenced Assembly | |

Modelos, receitas e animações de cada buzina seguem o documento base (§4 dele). As **4 pilotos** (uma por tier) fecham a base ponta a ponta antes das outras 8.

### Montagem e forma
- Tiers 1–3: 1 bloco, propriedade `facing` (6 direções; a buzina aponta para fora da face em que foi colocada), `waterlogged`.
- Tier 4 `ship_foghorn` e `airship_tyfon`: **2 blocos** em linha com a direção horizontal da buzina (`horizontal_facing` + `part=back|front`). A parte de trás é a câmara/diafragma e a da frente é a boca. Quebrar qualquer uma das duas quebra o conjunto.
- `submarine_klaxon`: 1 bloco, `waterlogged`.

---

## 4. Requisitos Funcionais

### 4.1. Acionamento
- **Clique direito no bloco (mão vazia ou qualquer item que não seja a Wrench):** toque curto. `oneshot` nas buzinas one-shot; `start → end` (com um mínimo de sustentação) nas de 3 partes.
- **Clique direito com a Wrench:** toca a buzina; segurando, abre os painéis de afinação (§4.5). Shift + Wrench mantém o comportamento padrão do Create (desmontar).
- **Redstone, pulso curto** (borda de subida `0 → >0`): se o sinal cai antes de **5 ticks**, o ciclo curto toca até o fim natural, sem corte.
- **Redstone, sinal contínuo:** entra em `loop` até o sinal voltar a `0`; então faz crossfade de 2–3 ticks para `end`.
- **Item de mão** (`bike_bell`, `bulb_horn`): clique direito no ar toca o one-shot na posição do jogador e acompanha o jogador. A animação aparece no item em primeira e terceira pessoa.
- **Tecla de veículo** (padrão `H`, rebindável): para quem está sentado num assento de Sublevel do Aeronautics ou nos controles de um trem do Create. Segurar = loop; soltar = `end`. Toca **todas** as buzinas daquele veículo.
- **Apito de trem (Create):** buzinas com `supportsTrainWhistle` respondem ao comando de apito nativo do maquinista e aos eventos automáticos de agenda, exatamente como o Steam Whistle do Create.

### 4.2. Máquina de estados do som
`IDLE → ATTACK (start) → SUSTAIN (loop) → RELEASE (end) → IDLE`. One-shots: `IDLE → ONESHOT → IDLE`.
- A transição `start → loop` ocorre no fim de `start`, sem clique audível (loop cortado em zero-crossing pelo pipeline).
- A fase atual e o progresso do envelope (`0..1`) ficam disponíveis no cliente para a animação.

### 4.3. Longo alcance e atenuação
- O servidor mantém um **registro de buzinas ativas** (posição resolvida, horn id, fase, início).
- `HornStart`, `HornStop` e as mudanças de fase vão por pacote para todos os jogadores **na mesma dimensão** dentro de `maxDistance + 16`, independente do *chunk tracking*.
- Quem entra no raio durante um loop ativo recebe sincronização direto na fase `loop`.
- O cliente ignora a atenuação vanilla e calcula o ganho por tick com uma curva suave (logarítmica) da distância até a câmera, de 1 a `maxDistance`.
- **Hard cap local** de ganho para quem está muito perto, e limite de instâncias simultâneas no cliente (padrão 24; as mais distantes são cortadas primeiro).

### 4.4. Mobilidade
- **Posição resolvida por tick** via `PositionResolver`: vanilla = centro do bloco. Sublevel (Sable) = conversão local → mundo. Contraption/Trem = posição do ator na `CarriageContraptionEntity`. O som, as partículas e o cálculo de distância do servidor usam sempre essa posição.
- **Trens do Create:** `MovementBehaviour` mantém o som, a animação e as partículas acompanhando o vagão, e lê a redstone interna da contraption.

### 4.5. Afinação (Wrench)
- Cada buzina tem **25 notas** (duas oitavas), sozinhas ou em acorde, com um conjunto de clipes sintetizados por nota. Buzinas de addons podem manter poucas notas, aplicadas como `pitch` sobre o mesmo áudio.
- A afinação fica salva no bloco e acompanha contraptions e Sublevels. O painel toca uma prévia de cada escolha, só para quem ajusta.

### 4.6. Efeitos no mundo (progressivos por tier)

Raios padrão em blocos. Todos configuráveis por tier e por id; `0` desliga.

| Tier | Animais olham | Animais fogem (~2 s) | Acorda aldeões | Acorda jogadores |
| :-- | :-- | :-- | :-- | :-- |
| 1 Leve | 6 | — | — | — |
| 2 Médio | 12 | 8 | 6 | — |
| 3 Pesado | 24 | 16 | 16 | 12 |
| 4 Colossal | 48 | 32 | 32 | 24 |

- "Animais" = criaturas passivas (`Animal`), sem mobs hostis nem pets sentados.
- Acordar jogadores tem um toggle global no servidor (padrão: ligado).
- O efeito dispara no início do toque e, em loop, no máximo a cada 3 s.

### 4.7. Antispam (defaults liberais)
- Cooldown de clique manual: **4 ticks** por bloco ou item.
- Tier 4: no máximo **8 tocando ao mesmo tempo** num raio de 128 blocos.
- O servidor pode desligar tiers ou ids específicos.

### 4.8. Câmera e acessibilidade
- Tremor de câmera no Tier 4 para jogadores a ≤ 10 blocos: intensidade baixa, decai com a distância. Config do cliente: `cameraShake` (padrão ligado) e `cameraShakeIntensity`.
- Todas as buzinas têm legenda (subtitle).

### 4.9. Submarino
- Buzina submersa (`waterlogged`) e ouvinte fora da água: variante abafada (filtro passa-baixa + ganho menor). Ouvinte também debaixo d'água: som normal.

---

## 5. Configuração

- **Servidor** (`serverconfig/create_horns-server.toml`): multiplicadores globais de alcance e volume; `volume` e `maxDistance` por tier; mapa de override por `horn_id`; raios dos efeitos no mundo (§4.6); antispam (§4.7); tiers/ids desabilitados.
- **Cliente** (`config/create_horns-client.toml`): volume mestre do mod, hard cap de ganho, máximo de instâncias simultâneas, tremor de câmera, densidade de partículas.

---

## 6. Arquitetura Técnica (decisões registradas)

| Tema | Decisão | Motivo / alternativa |
| :-- | :-- | :-- |
| Loader | Só NeoForge 1.21.1 | Sable e Aeronautics só existem em 1.21.1. |
| Dependências | Create obrigatório; Sable e Aeronautics opcionais, isolados em `compat/sable` e carregados só se `ModList.isLoaded` | Receitas e trens dependem do Create; veículos físicos são um bônus. |
| Renderização animada | **Flywheel 1.0 Visuals** (o mesmo sistema que o Create 6 usa), com `BlockEntityRenderer` de fallback quando o Flywheel está desligado | Funciona instanciado e dentro de contraptions. Sem GeckoLib. |
| Modelo estático vs. partes | O modelo de bloco contém só as partes fixas (baked). As partes móveis são *partial models* desenhados pelo Visual. O modelo de item é o conjunto completo. | Padrão das peças animadas do Create. |
| Animação | `HornAnimator` em Java puro com primitivas `SpringDamper`, `HarmonicJitter` e `EnvelopeProgress`, interpoladas por `partialTick` | Como transições CSS com `cubic-bezier`/spring, mas calculadas por frame. |
| Estado de animação | Fica no `HornBlockEntity` do cliente (`HornClientState`): fase + início + envelope. Contraptions e Sublevels atualizam o BE que é renderizado lá. | Uma única fonte de verdade para som e animação. |
| Som | `HornSoundInstance extends AbstractTickableSoundInstance`, `Attenuation.NONE`, ganho e posição recalculados por tick; clipes `stream: false` | Ver §2 do documento base (limite de vozes de streaming do OpenAL). |
| Rede | Payloads próprios (`CustomPacketPayload`) para start/stop/fase/sync | Passa do *chunk tracking*. |
| Áudio | `tools/audio/build_sounds.py` (Python + FFmpeg): master `.wav` + `meta.json` → `.ogg` mono 44.1 kHz q5 com loop cortado em zero-crossing + `sounds.json`. Tem modo `--placeholder` que sintetiza tons provisórios. | Os sons reais chegam depois; os provisórios deixam testar a base. |
| Dados | `HornDefinition` registrada em código (id, tier, maxDistance, volume, audioMode, supportsTrainWhistle, handheld, notes, multiblock, factory do animator) | Adicionar uma buzina = 1 definição + assets. |

### 6.1. Contratos entre módulos (convenções fixas)
- **Sons:** `create_horns:horn.<id>.oneshot` ou `.start` / `.loop` / `.end`. Arquivos em `assets/create_horns/sounds/horns/<id>/<parte>.ogg`. Variante abafada do submarino: `horn.submarine_klaxon.<parte>_muffled`. Legenda: `subtitles.create_horns.horn.<id>`.
- **Modelos:**
  - `assets/create_horns/models/block/<id>/block.json`: partes fixas (Tier 4: `block_back.json` e `block_front.json`).
  - `.../block/<id>/<parte>.json`: cada parte móvel (partial).
  - `.../block/<id>/item.json`: conjunto completo.
  - `models/item/<id>.json` aponta para `item.json`.
  - Texturas em `textures/block/<id>/`.
- **Rig:** cada buzina tem `docs/models/<id>.md` com a tabela de partes (nome, arquivo, pivô em pixels no espaço do bloco, eixo principal de movimento) e os `emitter_points` (bocas para partículas), sempre no modelo orientado para **norte** (`facing=north`).
- **Fontes Blockbench:** `blockbench/<id>.bbmodel` (fora do jar).

---

## 7. Roadmap

| Fase | Escopo | Critério de pronto |
| :-- | :-- | :-- |
| **1 — Base ponta a ponta** | Registro data-driven; 4 pilotos (`bike_bell`, `klaxon_horn`, `truck_airhorn`, `ship_foghorn`) com bloco, item, modelo e receita; máquina de estados; redstone pulso/contínuo; clique; item de mão; Wrench/notas; pacotes de longo alcance; atenuação própria; config; efeitos no mundo; antispam; pipeline de áudio com placeholders. | Cada piloto toca, anima e é ouvido a distância em multiplayer; `start → loop → end` sem clique; pulso curto toca até o fim. |
| **2 — Áudio real** | Sons CC0/CC-BY das 4 pilotos pelo pipeline; ajuste fino da animação sobre o som real. | Mixagem nivelada (~-14 LUFS); animação casada com o som. |
| **3 — Veículos** | `PositionResolver` do Sable; tecla de veículo; `MovementBehaviour` e apito de trem do Create (manual + agenda). | Som e partículas acompanham trens e Sublevels em movimento. |
| **4 — Expansão** | As outras 8 buzinas; Ponder; JEI via receitas do Create; submarino abafado; tremor de câmera. | As 12 completas e balanceadas. |
| **5 — Lançamento** | README, mod-docs, créditos, publicação. | Pronto para release. |

### Estado (2026-12-11)
- Fase 1 implementada (build ok, servidor e cliente sobem sem erros); falta o teste em jogo, que será feito junto com o áudio real.
- Fase 3 implementada em código (trens: apito manual pela tecla de sprint + toque automático no anúncio de chegada, ver `docs/integracao-trens.md`; Sublevels; tecla H); não testada em jogo.
- Decisões de implementação: receitas usam `create:railway_casing` no lugar de "Train Casing" (não existe no Create); `volume`/`maxDistance` por tier no config são **multiplicadores** sobre o valor base de cada buzina.

> A Fase 3 começa já na implementação da base: o núcleo nasce com o `PositionResolver` e o estado de animação no BE, para que trens e Sublevels se encaixem sem refatoração.

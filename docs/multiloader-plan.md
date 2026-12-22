# Plano de Migração Multiloader — Create: Horns n' Whistles (Forge 1.20.1 + NeoForge 1.21.1)

## 1. Resumo Executivo e Escopo

Este documento define o plano técnico de migração do **Create: Horns n' Whistles** (`create_horns`, pacote base `com.radaeli.create_horns`) de um projeto único **NeoForge 1.21.1** para uma arquitetura **multiloader** com suporte a **Forge 1.20.1** e **NeoForge 1.21.1**, replicando a estratégia adotada no projeto irmão **Sophisticated Backpacks - Digital Storages Expansion** (`sophisticated-backpack-is-addon`).

### Targets e Ferramentas

| Módulo / Target | Minecraft | Loader | Plugin Gradle | Java | Gradle | Dependências Principais |
| --- | --- | --- | --- | --- | --- | --- |
| `common` | — (sem MC) | — | `java-library` | 17 | `8.11.1` | Apenas `org.joml:joml:1.10.5` (`compileOnly` / `testImplementation`) e JUnit 5 |
| `targets/1.21.1/neoforge` | `1.21.1` | NeoForge `21.1.236` | `net.neoforged.moddev` `2.0.144` | 21 | `8.11.1` | Create `6.0.10` (obrigatório); Sable / Create Aeronautics `1.3.2` e Loconautics `0.1.4BETA` (opcionais) |
| `targets/1.20.1/forge` | `1.20.1` | Forge `47.4.10` | `net.neoforged.moddev.legacyforge` `2.0.144` | 17 | `8.11.1` | Create `6.0.8` (obrigatório — última versão 6.0.x para 1.20.1; `6.0.9`/`6.0.10` não existem para 1.20.1). **Sem** Aeronautics, Sable ou Loconautics |

> [!IMPORTANT]
> **Coordenação com trabalho ativo na worktree:** Atualmente há trabalho de polimento visual em andamento na worktree (`new_bike_bell`, `new_bulb_horn`, `new_ship_foghorn`, `blockbench/tools/*`, `docs/polimento/*`). A execução desta migração só deve iniciar após a estabilização/merge desse trabalho (ou em branch/worktree isolada), definindo previamente se os blocos preview `new_*` serão promovidos ou removidos antes do porte para Forge 1.20.1.

---

## 2. Estratégia Multiloader Adotada (Referência: Sophisticated Backpacks Digital Storages Expansion)

A arquitetura segue o mesmo modelo de `sophisticated-backpack-is-addon`, evitando subprojetos acoplados por Jar-in-Jar interno e mantendo builds isolados por versão de Minecraft coordenados pela raiz:

1. **Raiz orquestradora (`settings.gradle` + `build.gradle` + `gradle.properties`)**
   - `settings.gradle` na raiz inclui apenas `:common`.
   - `build.gradle` na raiz aplica `java-base` e registra tasks `Exec` (`check-forge-1.20.1`, `build-forge-1.20.1`, `verify-forge-1.20.1`, `check-neoforge-1.21.1`, `build-neoforge-1.21.1`, `verify-neoforge-1.21.1`, além de `checkAll` e `buildAll`).
   - Cada task `Exec` executa o Gradle Wrapper (`gradlew.bat` no Windows, `./gradlew` em Unix) dentro de `targets/<minecraft>/`, injetando `JAVA_HOME` resolvido via `javaToolchains.launcherFor` (JDK 17 para `1.20.1`, JDK 21 para `1.21.1`) e propagando `-Pmod_version=${mod_version}`.
   - A identidade canônica (`mod_id`, `mod_name`, `mod_version`, `mod_group_id`, `mod_license`, `mod_authors`, `mod_description`, `java_version_common=17`) fica centralizada em `gradle.properties` da raiz e é carregada pelos `targets/<mc>/build.gradle`.

2. **Módulo `common` em Java 17 sem Minecraft**
   - Compilado e testado de forma independente via `:common:check` (JUnit 5), sem qualquer dependência de classes do Minecraft, NeoForge, Forge ou Create.
   - Os arquivos-fonte de `common/src/main/java` são incorporados diretamente ao `sourceSets.main.java` de cada target (`sourceSets.main.java.srcDir('../../../common/src/main/java')`), eliminando complexidade de Jar-in-Jar e garantindo compatibilidade binária Java 17 em ambos os loaders.

3. **Assets compartilhados em `shared/src/main/resources`**
   - Fonte única de verdade para `assets/create_horns/`: `blockstates/`, `models/`, `textures/`, `sounds/horns/**/*.ogg`, `sounds.json`, `lang/en_us.json` e `lang/pt_br.json`.
   - No `targets/1.21.1/neoforge`, `shared/src/main/resources` é adicionado diretamente via `sourceSets.main.resources.srcDir('../../../shared/src/main/resources')`.
   - No `targets/1.20.1/forge`, a task `prepareSharedForgeResources` (`Sync`) copia os assets de `shared/src/main/resources` para um diretório gerado em `build/generated/sharedResources`.

4. **Data canônica em 1.21.1 + transformação automatizada para 1.20.1**
   - `data/` (receitas, loot tables, block tags) permanece canônica em `targets/1.21.1/neoforge/src/main/resources/data`.
   - Não há duplicação manual de JSONs de dados: no target Forge `1.20.1`, `prepareSharedForgeResources` copia `data/` de `../../1.21.1/neoforge/src/main/resources`, renomeia os diretórios plurais e converte os schemas JSON em tempo de build.

5. **Verificação em camadas**
   - **Recursos 1.20.1 (`verifyForgeResources`)**: garante estrutura plural (`recipes/`, `loot_tables/`, `tags/blocks/`), ausência de resquícios 1.21 (`recipe/`, `c:*`, `result.id`), `pack_format == 15` e presença de `create_horns.client.mixins.json`.
   - **JAR reobfuscado Forge (`gradle/verify-forge-production-jar.gradle`)**: inspeciona o output de `reobfJar` (nunca `devlibs`), validando `MixinConfigs` no `MANIFEST.MF`, `refmap` no JSON de Mixin, mapeamento SRG do `BikeBellHandLayerMixin` e ausência de classes/configs de `loconautics`/`sable`, incluindo testes negativos com fixtures corrompidas (`testForgeProductionJarVerification`).
   - **Verificador cross-target (`tools/verify-jar.mjs`)**: valida ambos os JARs finais (bytecode target `<= 61` para Java 17 / `<= 65` para Java 21, metadados sem `${...}`, assets de todas as 12 buzinas, exclusão de testes/showcase/dependências e ausência de integrações de 1.21.1 no artefato 1.20.1).

---

## 3. Estrutura de Diretórios Alvo e Impacto em Ferramentas

### Árvore Proposta

```text
create-horns/
├── build.gradle                              # Orquestrador raiz (checkAll, buildAll, verify-*)
├── settings.gradle                           # include 'common'
├── gradle.properties                         # Identidade canônica do mod + java_version_common=17
├── gradlew / gradlew.bat
├── gradle/
│   ├── wrapper/gradle-wrapper.properties     # Gradle 8.11.1
│   └── verify-forge-production-jar.gradle    # Verificador de reobfJar + testes negativos
├── common/
│   ├── build.gradle                          # java-library (Java 17, JOML compileOnly, JUnit 5)
│   └── src/
│       ├── main/java/com/radaeli/create_horns/...
│       └── test/java/com/radaeli/create_horns/...
├── shared/
│   └── src/main/resources/
│       └── assets/create_horns/              # Blockstates, models, textures, sounds, lang
├── targets/
│   ├── 1.21.1/
│   │   ├── build.gradle
│   │   ├── settings.gradle                   # include 'neoforge'
│   │   ├── gradle.properties                 # minecraft_version=1.21.1, neoforge_version=21.1.236, create...
│   │   └── neoforge/
│   │       ├── build.gradle                  # net.neoforged.moddev 2.0.144
│   │       └── src/
│   │           ├── main/java/                # Código NeoForge + Create + Sable + Loconautics
│   │           ├── main/resources/           # META-INF/neoforge.mods.toml, enumextensions.json, mixins, pack.mcmeta, data/
│   │           ├── showcase/                 # Harness dev-only de gravação (fora do JAR e fora do 1.20.1)
│   │           └── test/java/                # Testes JUnit NeoForge (incl. LoconauticsCompatTest)
│   └── 1.20.1/
│       ├── build.gradle
│       ├── settings.gradle                   # include 'forge'
│       ├── gradle.properties                 # minecraft_version=1.20.1, forge_version=47.4.10, create_maven_version=...
│       └── forge/
│           ├── build.gradle                  # net.neoforged.moddev.legacyforge 2.0.144 + prepareSharedForgeResources
│           └── src/
│               ├── main/java/                # Código Forge 1.20.1 + Create 6.0.8 (sem Sable/Aeronautics/Loconautics)
│               ├── main/resources/           # META-INF/mods.toml, create_horns.client.mixins.json, pack.mcmeta (format 15)
│               └── test/java/                # Testes JUnit Forge
├── runs/
│   ├── 1.21.1/{client,server}
│   └── 1.20.1/{forge-client,forge-server}
└── tools/
    ├── verify-jar.mjs                        # Verificação final dos JARs de 1.20.1 e 1.21.1
    ├── audio/build_sounds.py
    └── media-kit/manifests/media-kit.json
```

### Impacto em Ferramentas e Scripts do Repositório

Os scripts de build de áudio, modelos e media-kit atualmente apontam para `src/main/resources` na raiz. Ao mover os assets para `shared/src/main/resources`, atualizar:

1. `tools/audio/build_sounds.py` (linha 110):
   - De `ASSETS = ROOT / "src" / "main" / "resources" / "assets" / MOD_ID`
   - Para `ASSETS = ROOT / "shared" / "src" / "main" / "resources" / "assets" / MOD_ID`
2. `blockbench/tools/horn_kit.py` (linha 27):
   - De `ASSETS = PROJECT / 'src/main/resources/assets/create_horns'`
   - Para `ASSETS = PROJECT / 'shared/src/main/resources/assets/create_horns'`
3. `tools/media-kit/manifests/media-kit.json` (linha 6):
   - De `"dir": "../../../src/main/resources"`
   - Para `"dir": "../../../shared/src/main/resources"`

### Destino de `src/showcase/`

O source set `showcase` (`CreateHornsShowcaseMod` e classes de direção/cenas de vídeo) é um harness exclusivo de desenvolvimento. Ele deve ser movido para `targets/1.21.1/neoforge/src/showcase`, permanecendo fora de `common/`, fora de `targets/1.20.1/forge/` e fora de qualquer JAR publicado.

---

## 4. Separação de Código: `common/` vs `targets/`

Com base na auditoria dos arquivos em `src/main/java/com/radaeli/create_horns/`:

### A. Vai para `common/src/main/java` (Java 17 puro, sem Minecraft, apenas JOML)

| Pacote / Classe | Adaptação Necessária |
| --- | --- |
| `api/AudioMode.java`, `HornMultiblock.java`, `HornNote.java`, `HornPhase.java`, `HornTier.java`, `HornTrigger.java`, `HornStateHolder.java` | Já são Java puro; mover sem alterações funcionais. |
| `api/HornClientState.java` | Substituir `net.minecraft.util.Mth.lerp` e `Mth.clamp` por helpers matemáticos locais. |
| `client/anim/HornAnimator.java`, `SpringDamper.java`, `HarmonicJitter.java`, `HornAnimationCache.java` (se desacoplado) e os **12 animadores** (`AirshipTyfonAnimator`, `BikeBellAnimator`, `BrassBugleAnimator`, `BulbHornAnimator`, `CarDualHornAnimator`, `DieselTrainHornAnimator`, `KlaxonAnimator`, `ScooterBeepAnimator`, `ShipFoghornAnimator`, `SteamChimeWhistleAnimator`, `SubmarineKlaxonAnimator`, `TruckAirhornAnimator`) | Já são Java puro (usam apenas JOML `Matrix4f` e `HornPhase`). `HornAnimationCache` depende de `HornClientState`, `HornDefinition` e `HornAnimators`; caso `HornDefinition` fique no target, extrair uma interface mínima `HornTimingSpec` (ou manter `HornAnimationCache` nos targets). |
| `client/anim/EnvelopeProgress.java` | Desacoplar de `net.minecraft.util.Mth.clamp` e `HornDefinition`, recebendo `clipTicks` via interface leve ou parâmetro `int` (ex.: `HornClipDurations`). |
| `client/sound/HornRolloff.java` | Substituir `Mth.clamp` por `Math.max(0f, Math.min(1f, ...))`. |
| Lógica pura extraída de `HornVoice`/`ActiveHorn` (`HornEnvelopeMath`) e de `HornsServerConfig` (`HornOverrideParser`) | Extrair cálculos de envelope, escala de ticks por pitch, tabela de raios padrão (`DEFAULT_EFFECTS`) e parsing de overrides string (`<id> key=value,...`) para classes puras testáveis em `common`. |
| `common/src/test/java` | Testes unitários rápidos (sem Minecraft) cobrindo `HornRolloff`, `HornEnvelopeMath`, `SpringDamper`, os 12 `HornAnimator`s e `HornOverrideParser`. |

### B. Permanece em cada Target (`targets/1.21.1/neoforge` e `targets/1.20.1/forge`)

- **Shared-by-API (duplicado/adaptado por loader)**:
  - `CreateHorns` (`ResourceLocation` factory difere entre 1.20.1 e 1.21.1)
  - Entrypoints e event handlers: `CreateHornsMod`, `CreateHornsClient`, `HornRenderSetup`
  - `api/` dependente de MC: `HornDefinition`, `HornRegistry`, `HornsApi`, `HornSource`, `PositionResolver`, `PositionResolvers`
  - `registry/*`: `HornDefinitions`, `ModBlocks`, `ModItems`, `ModBlockEntities`, `ModSounds`, `ModCreativeTabs`
  - `content/*` e `content/contraption/*`: `HornBlock`, `LargeHornBlock`, `HornBlockEntity`, `HandheldHornItem`, `HornShapes`, `HornPart`, `HornDefinitionHolder`, `HornMovementBehaviour`, `HornMovingInteraction`, `ContraptionRedstone` (e eventuais preview blocks/items se mantidos)
  - `server/*`: `HornService`, `ActiveHorn`, `BikeBellCycle`, `BulbHornCycle`, `HornWorldEffects`
  - `client/*` (exceto `anim/*` puros e `HornRolloff`): `ClientHornManager`, `HornVoice`, `HornSoundInstance`, `VehicleHornKeys`, `CameraShake`, `client/render/*`, `client/mixin/BikeBellHandLayerMixin`
  - `network/*`: todos os payloads (`HornStartPayload`, `HornPhasePayload`, `HornStopPayload`, `HornPositionsPayload`, `BikeBellGesturePayload`, `BulbHonkPayload`, `BulbReleasePayload`, `VehicleHornPayload`, `TrainWhistlePayload`) e `HornNetwork`
  - `config/*`: `HornsClientConfig`, `HornsServerConfig`
  - `compat/`: `CompatSetup`, `VehicleHornHolds`, `VehicleHornSessions`, `VehicleHornKeyHandler`, e `compat/create/*` (`CreateCompat`, `ContraptionHorns`, `ContraptionHornResolver`, `TrainHornEvents`)

### C. Exclusivo de `targets/1.21.1/neoforge`

- `compat/sable/*` (`SableCompat`, `SableHornResolver`)
- `compat/loconautics/*` (`LoconauticsCompat` e os mixins `TrainHornMixin`, `ArrivalChimeMixin`, `BoilerWhistlesMixin`)
- `src/main/resources/create_horns.loconautics.mixins.json`
- `src/main/resources/META-INF/enumextensions.json`
- `src/showcase/`
- `src/test/java/com/radaeli/create_horns/LoconauticsCompatTest.java`

---

## 5. Escopo de Integrações por Target

| Integração / Recurso | NeoForge 1.21.1 | Forge 1.20.1 | Observações |
| --- | --- | --- | --- |
| **Create** | Obrigatório (`6.0.10`) | Obrigatório (`6.0.8`) | Paridade completa: 12 buzinas, multibloco 2 blocos, redstone (pulso/hold), wrench (ciclar notas/desmontar), goggles (`IHaveGoggleInformation` / `IProxyHoveringInformation`), contraptions, redstone em contraption, trens (sprint-whistle + arrival automático + tecla `H`), Flywheel 1.0 + fallback BER, partículas Create, mechanical crafting e sequenced assembly. |
| **Create Aeronautics / Sable** | Opcional (`sable`, `aeronautics_bundled`) | **Não disponível** | Não há release de Create Aeronautics / Sable para Forge 1.20.1. Omitido completamente do código, `build.gradle`, `mods.toml` e verificadores do target 1.20.1. |
| **Loconautics** | Opcional (`loconautics`) | **Não disponível** | Depende de Sable / 1.21.1. Omitido completamente do código, mixins (`create_horns.loconautics.mixins.json`), `build.gradle` e `mods.toml` do target 1.20.1. |

> [!NOTE]
> Na documentação para jogadores (`README.md`, CurseForge/Modrinth e `mod-docs`), explicitar que o suporte a **Create Aeronautics / Sable** e **Loconautics** é exclusivo de **1.21.1+**, enquanto todas as funcionalidades core e de **trens/contraptions do Create** têm paridade na **1.20.1**.

---

## 6. Mapa Detalhado de Adaptações Técnicas (NeoForge 1.21.1 → Forge 1.20.1)

| Área | NeoForge 1.21.1 (Atual) | Forge 1.20.1 (Target) |
| --- | --- | --- |
| **Entrypoint & Event Bus** | `@Mod(MOD_ID)` recebe `(IEventBus modBus, ModContainer container)`; `@Mod(value = MOD_ID, dist = Dist.CLIENT)` em `HornRenderSetup`; `@EventBusSubscriber` com `NeoForge.EVENT_BUS`. | `@Mod(MOD_ID)` sem parâmetros; `FMLJavaModLoadingContext.get().getModEventBus()`; `DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ...)` para registro client; `MinecraftForge.EVENT_BUS`; `ModList` de `net.minecraftforge.fml.ModList`. |
| **Tick Events** | `ClientTickEvent.Post`, `ServerTickEvent.Post`, `LevelTickEvent.Post` | `TickEvent.ClientTickEvent`, `TickEvent.ServerTickEvent`, `TickEvent.LevelTickEvent` filtrando `event.phase == TickEvent.Phase.END`. |
| **Registries** | `DeferredRegister.Blocks`, `DeferredRegister.Items`, `DeferredBlock`, `DeferredItem`, `DeferredHolder`. | `DeferredRegister.create(ForgeRegistries.BLOCKS / ITEMS / SOUND_EVENTS / BLOCK_ENTITY_TYPES, MOD_ID)` e `Registries.CREATIVE_MODE_TAB`, com `RegistryObject<T>`. |
| **ResourceLocation** | `ResourceLocation.fromNamespaceAndPath(MOD_ID, path)` | `new ResourceLocation(MOD_ID, path)` (em `CreateHorns.id(path)`, `HornDefinition#soundId` e `HornBlock.WRENCHES`). |
| **Blocos (`HornBlock`, `LargeHornBlock`)** | `useItemOn(...)` + `useWithoutItem(...)`; `stack.is(c:tools/wrench)`; `isPathfindable(state, type)`; `playerWillDestroy` retorna `BlockState`. | `Block#use(state, level, pos, player, hand, hit)` retornando `InteractionResult.PASS` quando `stack.is(WRENCHES)` para deixar `IWrenchable#onWrenched` atuar; tag `forge:tools/wrench` (validar compatibilidade com `AllTags.AllItemTags.WRENCH` no Create 6.0.8); `isPathfindable(state, level, pos, type)`; `playerWillDestroy` retorna `void`. |
| **BlockEntity (`HornBlockEntity`)** | `saveAdditional(tag, registries)`, `loadAdditional(tag, registries)`, `getUpdateTag(registries)`; `getRenderBoundingBox` em `HornBlockEntityRenderer`. | `saveAdditional(tag)`, `load(tag)`, `getUpdateTag()` (sem `HolderLookup.Provider`). **Mover `getRenderBoundingBox()` para `HornBlockEntity` (`IForgeBlockEntity`)** — essencial para buzinas de 2 blocos no fallback BER em 1.20.1. |
| **Itens Handheld** | `getUseDuration(stack, entity)` (2 args); `RegisterClientExtensionsEvent` em `HornRenderSetup`. | `getUseDuration(stack)` (1 arg); `Item#initializeClient(Consumer<IClientItemExtensions>)` nos itens handheld (isolando o retorno client para evitar classloading em servidor dedicado). |
| **Preview Blocks** *(se mantidos)* | `getCloneItemStack(state, target, LevelReader, pos, player)` | `getCloneItemStack(state, target, BlockGetter, pos, player)` |
| **Networking** | `CustomPacketPayload` + `StreamCodec` + `RegisterPayloadHandlersEvent` + `PacketDistributor.sendToPlayer` / `sendToPlayersTrackingEntityAndSelf`. | `SimpleChannel` (`NetworkRegistry.newSimpleChannel`, protocolo `"1"`) registrando os 9 pacotes com `encode`/`decode`/`handle` (`ctx.enqueueWork(...)`, `ctx.setPacketHandled(true)`, checagem `ctx.getSender() != null` em C2S). Envios via `PacketDistributor.PLAYER.with(...)`, `PacketDistributor.TRACKING_ENTITY_AND_SELF.with(...)` e `CHANNEL.sendToServer(...)`. `HornSource` ganha `write(FriendlyByteBuf)` / `read(FriendlyByteBuf)`. |
| **Configuração** | `net.neoforged.neoforge.common.ModConfigSpec`; `container.registerConfig(...)`. | `net.minecraftforge.common.ForgeConfigSpec`; `ModLoadingContext.get().registerConfig(...)`; `defineListAllowEmpty(List.of(name), () -> List.of(), validator)` (3 argumentos). |
| **Client Rendering & `ArmPose`** | `META-INF/enumextensions.json` + `EnumProxy<HumanoidModel.ArmPose>`; `ModelResourceLocation.inventory(id)`. | `HumanoidModel.ArmPose.create("CREATE_HORNS_...", twoHanded, (IArmPoseTransformer) ...)` usando `net.minecraftforge.client.IArmPoseTransformer` (sem `enumextensions.json`). `new ModelResourceLocation(id, "inventory")`. |
| **Mixin (`BikeBellHandLayerMixin`)** | `create_horns.client.mixins.json` com `JAVA_21`, sem refmap explícito. | `create_horns.client.mixins.json` com `"compatibilityLevel": "JAVA_17"` e `"refmap": "create_horns.refmap.json"`; `annotationProcessor 'org.spongepowered:mixin:0.8.5:processor'`; `MixinConfigs` no `MANIFEST.MF`. (Não requer MixinExtras no `jarJar` enquanto usar apenas `@Inject` padrão.) |
| **Create 6.0.8 + Flywheel 1.0 + Catnip** | `net.neoforged.moddev` com Create `6.0.10`. | `net.neoforged.moddev.legacyforge` (`2.0.144`) com `modImplementation "com.simibubi.create:create-1.20.1:6.0.8-..."` (repos `maven.createmod.net`, `maven.ithundxr.dev`, `maven.tterrag.com`). Flywheel 1.0 e Catnip já vêm embutidos no Create 6.0.8 (extrair `META-INF/jarjar/*.jar` se necessário para `compileOnly`, igual ao `build.gradle` atual). |

> [!WARNING]
> **Gate pré-codificação (Create 6.0.8):** Antes de portar o código compat/render, inspecionar o JAR resolvido do Create `6.0.8` via `jar tf` e `javap` para confirmar assinaturas exatas de `MovementBehaviour.REGISTRY`, `MovingInteractionBehaviour.REGISTRY`, `BlockMovementChecks`, `IHaveGoggleInformation`, `IProxyHoveringInformation`, `CreateLang`, `CustomRenderedItemModelRenderer`, `PartialItemModelRenderer`, `SimpleBlockEntityVisualizer`, `PartialModel`, `AnimationTickHolder`, `SteamJetParticleData`, `AirParticleData` e `Contraption#getBlockEntityClientSide`.

---

## 7. Pipeline de Recursos (`shared/` + `prepareSharedForgeResources`)

### Classificação dos Recursos

- **Compartilhados em `shared/src/main/resources/`**:
  - `assets/create_horns/blockstates/*.json`
  - `assets/create_horns/models/**`
  - `assets/create_horns/textures/**`
  - `assets/create_horns/sounds/**` e `assets/create_horns/sounds.json`
  - `assets/create_horns/lang/{en_us,pt_br}.json`
- **Canônicos em `targets/1.21.1/neoforge/src/main/resources/`**:
  - `META-INF/neoforge.mods.toml`, `META-INF/enumextensions.json`, `pack.mcmeta` (`pack_format: 34`)
  - `create_horns.client.mixins.json`, `create_horns.loconautics.mixins.json`
  - `data/create_horns/recipe/**`, `data/create_horns/loot_table/**`, `data/minecraft/tags/block/mineable/pickaxe.json`
- **Exclusivos de `targets/1.20.1/forge/src/main/resources/`**:
  - `META-INF/mods.toml` (Create `>=6.0.8` obrigatório; **sem** `sable`, `aeronautics_bundled` ou `loconautics`)
  - `pack.mcmeta` (`pack_format: 15`)
  - `create_horns.client.mixins.json` (`JAVA_17` + `"refmap": "create_horns.refmap.json"`)

### Regras da Task `prepareSharedForgeResources` (Forge 1.20.1)

Seguindo exatamente o padrão de `targets/1.20.1/forge/build.gradle` do Sophisticated:

1. Copiar `../../../shared/src/main/resources` e `../../1.21.1/neoforge/src/main/resources` (excluindo `META-INF/neoforge.mods.toml`, `META-INF/enumextensions.json`, `pack.mcmeta`, `create_horns.client.mixins.json` e `create_horns.loconautics.mixins.json`).
2. **Renomear caminhos**:
   - `/recipe/` → `/recipes/`
   - `/loot_table/` → `/loot_tables/`
   - `/tags/block/` → `/tags/blocks/`
   - `/tags/item/` → `/tags/items/`
3. **Transformar receitas em `data/**/recipes/**/*.json` no `doLast`**:
   - `result.id` → `result.item` (receitas vanilla e `create:mechanical_crafting`).
   - `accept_mirrored` → `acceptMirrored` em `create:mechanical_crafting` (confirmar nome do campo no serializer do Create 6.0.8).
   - `transitional_item` → `transitionalItem` (trocando `id` por `item`) e `results[].id` / `sequence[].results[].id` → `item` em `create:sequenced_assembly`.
   - Tags comuns `c:*` → `forge:*` (`c:plates/iron`, `c:plates/brass`, `c:plates/copper`, `c:nuggets/iron`, `c:nuggets/copper`, `c:ingots/zinc`, `c:storage_blocks/brass`, `c:storage_blocks/iron`) — validar no JAR do Create 6.0.8 quais tags `forge:*` são padrão na 1.20.1.

---

## 8. Build, Verificação de Artefatos e CI/Release

### Tasks na Raiz

- `./gradlew.bat :common:check` — compila `common` em Java 17 e roda testes JUnit puros.
- `./gradlew.bat check-neoforge-1.21.1` / `check-forge-1.20.1` / `checkAll`
- `./gradlew.bat build-neoforge-1.21.1` / `build-forge-1.20.1` / `buildAll`
- `./gradlew.bat verify-neoforge-1.21.1` / `verify-forge-1.20.1`

### Gates de Empacotamento

1. **`verifyForgeResources`** (em `targets/1.20.1/forge/build.gradle`):
   - Garante presença de todas as 12 receitas em `data/create_horns/recipes/`, loot tables em `loot_tables/`, tag `mineable/pickaxe.json` em `tags/blocks/`, `pack_format == 15`, `create_horns.client.mixins.json`, e falha se existir qualquer pasta `recipe/`, `loot_table/`, tag `c:*` ou campo `result.id`.
2. **`gradle/verify-forge-production-jar.gradle`**:
   - Inspeciona exclusivamente `tasks.named('reobfJar')`.
   - Valida `MixinConfigs: create_horns.client.mixins.json` no `MANIFEST.MF`, presença de `create_horns.refmap.json`, entrada SRG de `BikeBellHandLayerMixin` (`renderArmWithItem`) no refmap e ausência de `loconautics`/`sable`.
   - Executa `testForgeProductionJarVerification` com fixtures negativas (sem manifest, sem refmap, SRG errado) para provar que o verificador rejeita artefatos quebrados.
3. **`tools/verify-jar.mjs`**:
   - Executado via `verify-forge-1.20.1` e `verify-neoforge-1.21.1`.
   - Verifica bytecode (`<= 61` para Java 17; `<= 65` para Java 21), ausência de `${...}` em `mods.toml`/`neoforge.mods.toml`, ausência de classes de teste/showcase/dependências (`com/simibubi/`, `dev/engine_room/`, `dev/ryanhcode/`, `com/lycoris/`), presença de assets/sons/lang das 12 buzinas e ausência de `sable`/`loconautics` no artefato Forge 1.20.1.

### CI e Pipeline (`.github/mod-pipeline.json` e `.github/workflows/ci.yml`)

- Atualizar `.github/mod-pipeline.json` para declarar `"java": [17, 21]`, `"checks": [":common:check", ":check-forge-1.20.1", ":check-neoforge-1.21.1"]` e os dois targets (`forge-1.20.1` com dependência `create(required)` e `neoforge-1.21.1` com `create(required)`).
- Manter `.github/workflows/ci.yml` integrado ao workflow compartilhado `radaeli-mc-mods/mc-ci/.github/workflows/mod-ci.yml@main` (garantindo que os logs e relatórios de ambos os targets sejam publicados).

---

## 9. Plano Faseado de Execução e Critérios de Aceite

### Fase 0 — Sincronização e Auditoria Inicial
- Concluir/integrar o trabalho visual atual na worktree e decidir o destino dos blocos preview `new_*`.
- Confirmar JDK 17 e JDK 21 instalados localmente e resolver o JAR do Create `6.0.8` para 1.20.1 via `jar tf` / `javap`.
- **Aceite:** Worktree limpa; assinaturas de Create `6.0.8` validadas.

### Fase 1 — Extração de `common/`, `shared/` e Reorganização de `targets/1.21.1/neoforge/`
- Criar `common/` (Java 17) e mover enums/contratos puros, animadores e matemática pura extraída, com testes JUnit em `common/src/test/java`.
- Mover assets para `shared/src/main/resources/` e atualizar `build_sounds.py`, `horn_kit.py` e `media-kit.json`.
- Mover o código NeoForge 1.21.1 (incluindo `sable`, `loconautics`, `showcase` e `data/`) para `targets/1.21.1/neoforge/`.
- **Aceite:** `:common:check` e `:check-neoforge-1.21.1` passam sem regressões; scripts de áudio/media-kit apontam para `shared/`.

### Fase 2 — Scaffold de `targets/1.20.1/forge/` e Pipeline de Recursos
- Criar `targets/1.20.1/{build.gradle,settings.gradle,gradle.properties}` e `targets/1.20.1/forge/build.gradle` com `net.neoforged.moddev.legacyforge` `2.0.144` e Create `6.0.8`.
- Criar `META-INF/mods.toml`, `pack.mcmeta` (`15`), `create_horns.client.mixins.json` (`JAVA_17` + refmap) e implementar `prepareSharedForgeResources` + `verifyForgeResources`.
- **Aceite:** `processResources` e `verifyForgeResources` passam no target `1.20.1`.

### Fase 3 — Porte Java para Forge 1.20.1
- Portar entrypoints, registries, blocos/BE/itens, `SimpleChannel`, configs, `ArmPose.create(...)`, `initializeClient(...)`, `BikeBellHandLayerMixin` e `compat/create/*` (sem `sable` e sem `loconautics`).
- Portar/adicionar testes JUnit equivalentes (ex.: `BikeBellCycleTest`) em `targets/1.20.1/forge/src/test/java`.
- **Aceite:** `:forge:check` e `:forge:reobfJar` compilam e passam sem erros.

### Fase 4 — Gates de Empacotamento, Orquestração na Raiz e CI
- Configurar `build.gradle` e `settings.gradle` da raiz (`checkAll`, `buildAll`, `verify-*`).
- Adicionar `gradle/verify-forge-production-jar.gradle` e `tools/verify-jar.mjs`.
- Atualizar `.github/mod-pipeline.json` e validar o CI.
- **Aceite:** `.\gradlew.bat buildAll` passa de ponta a ponta validando `common`, `forge-1.20.1` e `neoforge-1.21.1`.

### Fase 5 — Validação In-Game e Sincronização de Documentação
- Executar validação manual no cliente e servidor dedicado Forge `1.20.1` usando o roteiro de `docs/matriz-regressao.md`:
  - Todas as 12 buzinas (sons `oneshot` e `start/loop/end`, partículas Create/vanilla, animações Flywheel e fallback sem Flywheel).
  - Multibloco 2 blocos (`ship_foghorn`, `airship_tyfon`: colocação, quebra em survival/creative, sneak-wrench, bounding box / frustum culling).
  - Handheld (`bike_bell`, `bulb_horn` em 1ª e 3ª pessoa com `ArmPose` e `BikeBellHandLayerMixin`).
  - Redstone (pulso `< 5 ticks` vs hold contínuo, persistência ao recarregar chunk).
  - Wrench (ciclar notas + Goggles `IHaveGoggleInformation` / `IProxyHoveringInformation`).
  - Contraptions e Trens Create (redstone em contraption, clique, sprint-whistle, arrival automático e tecla `H`).
  - Receitas (crafting, mechanical crafting e sequenced assembly no JEI/Crafter/Deployer).
  - Efeitos de mundo (animais, villagers, jogadores, camera shake, waterlogged).
- Atualizar `README.md`, `CHANGELOG.md`, `docs/` e sincronizar com `mod-docs`.
- **Aceite:** Checklist manual aprovado em cliente e servidor dedicado Forge 1.20.1.

---

## 10. Riscos, Armadilhas e Decisões em Aberto

### Principais Riscos e Armadilhas Técnicas

1. **Create `6.0.8` vs `6.0.10`**: `6.0.9`/`6.0.10` não existem para `1.20.1`; diferenças pontuais de assinatura entre Create `6.0.8` e `6.0.10` precisam ser auditadas via `javap` antes da Fase 3.
2. **Tags `c:*` vs `forge:*` nas receitas 1.20.1**: receitas 1.21.1 usam `c:plates/*`, `c:nuggets/*`, `c:ingots/zinc`, `c:storage_blocks/*`; qualquer tag `c:*` não convertida quebra receitas no Forge 1.20.1.
3. **`getRenderBoundingBox` no Forge 1.20.1**: em `1.21.1` fica em `HornBlockEntityRenderer`, mas em `1.20.1` pertence a `IForgeBlockEntity` (`HornBlockEntity`); esquecer isso causa corte visual nas buzinas de 2 blocos no fallback sem Flywheel.
4. **Refmap do Mixin no `reobfJar`**: sem `"refmap": "create_horns.refmap.json"` e `annotationProcessor 'org.spongepowered:mixin:0.8.5:processor'`, `BikeBellHandLayerMixin` funciona em dev e quebra em produção SRG.
5. **Classloading client em servidor dedicado**: `Item#initializeClient` e `DistExecutor` devem isolar qualquer referência a `Minecraft`, `HumanoidModel`, `PoseStack` ou `IClientItemExtensions`.
6. **Bloqueio de `ResourceLocation.fromNamespaceAndPath` e `HolderLookup.Provider`**: APIs exclusivas de `1.21+` que causam erro imediato de compilação em `1.20.1`.
7. **Campos de receitas Create (`acceptMirrored`, `transitionalItem`)**: validar exatamente a grafia esperada pelo Create `6.0.8` em `1.20.1` durante a Fase 0.
8. **Scripts Python/Node de assets**: `build_sounds.py`, `horn_kit.py` e `media-kit.json` falharão silenciosamente ou escreverão no caminho antigo se não forem atualizados junto com a criação de `shared/`.

### Decisões em Aberto para Confirmar Antes da Fase 1

1. **Blocos preview `new_*` (`new_bike_bell`, `new_bulb_horn`, `new_ship_foghorn`)**: serão promovidos para os blocos definitivos (ou removidos) antes do início da migração, ou devem ser ignorados/mantidos apenas no target `1.21.1`?
2. **`archivesName` dos artefatos finais**: manter `horns-and-whistles-<versao>+<mc>-<loader>.jar` (seguindo `build.gradle` atual `horns-and-whistles-neoforge`) ou padronizar como `create_horns-<versao>+<mc>-<loader>.jar` (igual ao `sophisticated-backpack-is-addon`)?
3. **Escopo de testes automatizados no Forge 1.20.1**: adotar apenas JUnit + `verifyForgeProductionJar` + `verify-jar.mjs`, ou incluir também `gameTestServer` no Forge 1.20.1 como no `sophisticated-backpack-is-addon`?

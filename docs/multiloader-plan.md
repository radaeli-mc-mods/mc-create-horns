# Plano multiloader: Create: Horns n' Whistles

Revisado em 2026-12-25 contra o commit `a8b61b1`. A execução segue a [seção 10](#10-fases-e-tarefas), na ordem. As seções anteriores são a referência de cada tarefa.

## 1. Escopo

Um repositório, uma versão do mod e três JARs. Todos têm as mesmas buzinas, mecânicas, sons e animações.

| Target | Loader | Java | Create | Integrações opcionais |
| --- | --- | ---: | --- | --- |
| `neoforge-1.21.1` | NeoForge 21.1.236 | 21 | 6.0.10 | Sable, Aeronautics, Loconautics |
| `forge-1.20.1` | Forge 47.4.10 | 17 | 6.0.8 | nenhuma existe para esta versão |
| `fabric-1.20.1` | Fabric Loader 0.17.2, Fabric API 0.92.6 | 17 | Create Fabric 6.0.8.1 (build 1744) | nenhuma existe para esta versão |

**Fabric 1.21.1 fica fora.** O Create Fabric não tem versão para 1.21.1, e o Create Fly não publica para 1.20.1 nem 1.21.1. A estrutura aceita `targets/1.21.1/fabric` se isso mudar.

Versões consultadas no Modrinth em 2026-12-25. As fixadas para a 1.20.1 ainda são as últimas do Create.

| Mod | 1.20.1 Forge | 1.20.1 Fabric | 1.21.1 NeoForge |
| --- | --- | --- | --- |
| Create | 6.0.8 (`8amzvn9x`) | 6.0.8.1 (`HAqwA6X1`) | 6.0.10 |
| Sable | não | não | 2.0.7 |
| Create Aeronautics | não | não | 1.3.3 |
| Loconautics | não | não | 0.1.5BETA |

A migração mantém Sable 2.0.5, Aeronautics 1.3.2 e Loconautics 0.1.4BETA, as versões fixadas hoje. Atualizar dependências é outra mudança.

### O que é paridade

Entram nos três targets:

- as 15 buzinas do catálogo, com blocos de uma e duas partes;
- afinação em tela única (nota, acorde e estilo), dica ao mirar com a Wrench e óculos;
- redstone, contraptions, trens do Create, apito de condução, chegada automática e tecla H;
- Bike Bell e Bulb Horn na mão, em primeira e terceira pessoa;
- animações com Flywheel e sem ele, partículas e tremor de câmera;
- Doppler, crossfade, `PulseLock`, `ClipPreload`, limite de vozes e rolloff;
- efeitos em entidades, configurações, receitas, loot e traduções.

Só o NeoForge 1.21.1 tem veículos do Sable/Aeronautics e trens do Loconautics. O harness `showcase` também fica só nele, porque é ferramenta de gravação e não vai no JAR.

Duas diferenças vêm da plataforma:

- A 1.20.1 não tem `/tick rate`. A parte de `DOP-09` que varia a taxa de ticks não se aplica, e o Doppler usa 20 ticks por segundo.
- No Fabric 1.20.1, o Forge Config API Port guarda a configuração de servidor em `config/`, e não na pasta do mundo.

## 2. Padrões reaproveitados do workspace

| Padrão | Origem |
| --- | --- |
| `common` + `shared` + `targets/<mc>/<loader>`, um wrapper por versão, tasks `check-*`, `build-*`, `verify-*` | `sophisticated-backpack-is-addon` |
| Dados canônicos na 1.21.1, convertidos no build da 1.20.1 | `sophisticated-backpack-is-addon` |
| `tools/verify-jar.mjs` | `sophisticated-backpack-is-addon` |
| `gradle/target-conventions.gradle` e dois loaders na mesma versão, com `targets/1.20.1/src` comum | `amor-advanced-stands-shift-swap` |
| Interface de plataforma pequena, implementada por loader | `amor-advanced-stands-shift-swap` |
| Cenários de GameTest escritos uma vez para Forge e Fabric | `amor-advanced-stands-shift-swap`, `copycat-replace` |
| Create Fabric com Loom, `NestedFabricMods` e SHA-256 | `copycat-replace/fabric1201/build.gradle` |
| Matriz em `.github/mod-pipeline.json` e workflows do `mc-ci` | todos |

O Sophisticated Digital é a base. Ele tem um loader por versão, então a camada comum a Forge e Fabric vem dos outros dois.

## 3. Estrutura

```text
create-horns/
├── build.gradle                     orquestrador: check-*, build-*, verify-*, checkAll, buildAll
├── settings.gradle                  include 'common'
├── gradle.properties                identidade e mod_version únicas
├── gradle/target-conventions.gradle regras comuns a todos os targets
├── common/                          Java 17 + JOML, sem Minecraft, com JUnit
├── shared/src/main/
│   ├── java/                        Minecraft + Create, igual nas duas versões
│   └── resources/assets/            modelos, texturas, sons, traduções
├── targets/
│   ├── 1.21.1/
│   │   ├── gradlew, settings.gradle, gradle.properties
│   │   └── neoforge/
│   │       ├── src/main/java/       NeoForge, Sable, Loconautics e classes da versão 1.21.1
│   │       ├── src/main/resources/  metadados e data/ canônico
│   │       ├── src/showcase/
│   │       └── src/test/            suíte JUnit atual
│   └── 1.20.1/
│       ├── gradlew, settings.gradle, gradle.properties
│       ├── src/main/java/           classes da versão 1.20.1, comuns a Forge e Fabric
│       ├── src/gameTest/            cenários comuns a Forge e Fabric
│       ├── forge/
│       └── fabric/
├── libs/                            JARs locais, como hoje
├── runs/                            client e server da 1.21.1 ficam onde estão; 1.20.1/<loader>-* são novas
└── tools/verify-jar.mjs
```

`common` é um módulo compilado e testado sozinho. Nos targets, `common` e `shared` entram como pasta de fontes, então as classes vão direto para o JAR, sem JAR aninhado.

### Regra para escolher a pasta

1. Não importa Minecraft: `common`.
2. Compila igual em 1.20.1 e 1.21.1: `shared`.
3. Muda com a versão do Minecraft: `targets/1.20.1/src` ou `targets/1.21.1/neoforge/src`, com o mesmo nome de classe e as mesmas assinaturas.
4. Usa API do loader: `targets/<mc>/<loader>`.

`shared` e `common` usam só recursos do Java 17. O target 1.21.1 compila `shared` com Java 21 e não acusa o erro, então quem garante isso é a compilação da 1.20.1.

## 4. O que foi medido

Compilações de teste feitas em cópias descartáveis em 2026-12-25. Elas provam que compila. Comportamento só se confirma com teste.

**1. Código de hoje contra Minecraft 1.20.1 e Create Fabric 6.0.8.1**, com `--release 17`:

| Grupo | Arquivos | Linhas |
| --- | ---: | ---: |
| Sem Minecraft e sem erro | 27 | 1.933 |
| Com Minecraft/Create e sem erro | 31 | 3.656 |
| Com algum erro | 51 | 5.060 |
| Sable e Loconautics, só no NeoForge | 6 | fora da medição |

**2. O mesmo código com as trocas mecânicas da seção 6** e os tipos do NeoForge no classpath, para expor o que eles escondiam. As diferenças de versão que sobraram estão todas nas seções 5 a 7. A mesma cópia compilou na 1.21.1, fora os cinco membros que o access transformer já abre.

**3. Módulo `common`:** os 30 arquivos da tabela abaixo, 2.232 linhas, compilaram só com JOML e JetBrains Annotations. Foram precisas duas classes novas: `ClipTimings` e `HornMath`.

### Destino de cada classe

Os 115 arquivos de `src/main/java/com/radaeli/create_horns` ficam no mesmo pacote. Só a pasta de origem muda.

| Destino | Classes |
| --- | --- |
| `common` (30) | `api`: `AudioMode`, `HornClientState`, `HornMultiblock`, `HornNote`, `HornPhase`, `HornStateHolder`, `HornTier`, `HornTrigger`<br>`client/anim`: `HornAnimator`, os 14 animadores (`AirshipTyfonAnimator`, `BikeBellAnimator`, `BrassBugleAnimator`, `BulbHornAnimator`, `CarDualHornAnimator`, `DieselTrainHornAnimator`, `JerichoSirenAnimator`, `KlaxonAnimator`, `ScooterBeepAnimator`, `ShipFoghornAnimator`, `SteamChimeWhistleAnimator`, `SubmarineKlaxonAnimator`, `TruckAirhornAnimator`, `UprightWhistleAnimator`), `EnvelopeProgress`, `HarmonicJitter`, `SpringDamper`<br>`client/sound`: `HornRolloff`, `doppler/DopplerModel`, `doppler/DopplerTracker`, `doppler/MotionSampler` |
| `shared` (74) | `CreateHorns`<br>`api`: `HornDefinition`, `HornRegistry`, `HornSource`, `HornsApi`, `PositionResolver`, `PositionResolvers`<br>`client`: `CameraShake`, `ClientHornManager`, `HornVoice`, `VehicleHornKeys`<br>`client/anim`: `HornAnimationCache`, `HornAnimators`<br>`client/mixin`: `BikeBellHandLayerMixin`<br>`client/render`: `BikeBellPose`, `BulbHornPose`, `HandheldHornItemRenderer`, `HornBlockEntityRenderer`, `HornPartials`, `HornParticles`, `HornVisual`<br>`client/sound`: `ClipPreload`, `HornSoundInstance`, `PulseLock`, `doppler/ListenerMotion`<br>`client/tuning`, `compat/create`, `compat/network`, `config`, `content`, `content/contraption`, `server` e `tuning`: tudo<br>`compat`: `VehicleHornHolds`, `VehicleHornKeyHandler`, `VehicleHornSessions`<br>`network`: os sete payloads<br>`registry`: tudo |
| `targets/1.21.1/neoforge` (11) | `client/CreateHornsClient`, `client/render/HornRenderSetup`, `compat/CompatSetup`, `compat/loconautics` (4), `compat/sable` (2), `neoforge/CreateHornsMod`, `network/HornNetwork` |

As classes de `shared` que hoje importam NeoForge mudam de pasta na fase 1 e perdem esses imports na fase 2. Até lá só o target 1.21.1 compila `shared`, então a mudança de pasta não quebra nada.

## 5. Contratos

### Plataforma

O construtor do mod instala a implementação antes de qualquer registro. Nos testes, o harness instala a dele.

```java
// shared: com.radaeli.create_horns.platform
public interface HornPlatform {
    boolean isModLoaded(String modId);
    void sendToPlayer(ServerPlayer player, HornPacket packet);
    void sendToTrackingAndSelf(Entity entity, HornPacket packet);
    CreativeModeTab.Builder creativeTab();
}

// shared: com.radaeli.create_horns.client.platform. O servidor dedicado nunca a carrega.
public interface HornClientPlatform {
    void sendToServer(HornPacket packet);
    void sendValueSettings(ValueSettingsPacket packet);
}
```

`sendValueSettings` existe por causa da tela de afinação, que envia o pacote do próprio Create. O construtor de `ValueSettingsPacket` é igual nas duas versões, mas o envio não:

| Target | Envio |
| --- | --- |
| NeoForge 1.21.1 | `PacketDistributor.sendToServer`, como hoje. `CatnipServices.NETWORK` é só de cliente e quebra os testes unitários. |
| Forge e Fabric 1.20.1 | `AllPackets.getChannel().sendToServer`. O tipo do canal muda entre os dois, então cada loader tem a sua chamada. |

### Registro

`ModSounds`, `ModBlocks`, `ModItems`, `ModBlockEntities` e `ModCreativeTabs` ficam em `shared` e recebem um `HornRegistrar`:

```java
public interface HornRegistrar {
    <R, T extends R> Supplier<T> register(ResourceKey<Registry<R>> registry, String name, Supplier<T> factory);
}
```

NeoForge e Forge usam `DeferredRegister`. O Fabric chama `Registry.register` na hora, então a ordem fixa é sons, blocos, itens, entidade de bloco e aba. `DeferredBlock`, `DeferredItem` e `DeferredHolder` viram `Supplier`. Os dois itens `INCOMPLETE_*` passam de campo estático para dentro de `register`.

### Pacotes

Os nove payloads (sete em `network`, dois em `compat/network`) viram records que implementam `HornPacket`:

```java
public interface HornPacket {
    ResourceLocation id();
    void write(FriendlyByteBuf buf);
}
```

- Cada record ganha um construtor ou método `read(FriendlyByteBuf)`. `HornSource` também.
- `HornPackets`, em `shared`, lista id, classe e leitor de cada pacote, com a versão de protocolo `"3"`. Para os que vão ao servidor, guarda também o tratamento.
- `HornClientPackets`, em `shared/client`, trata os que chegam ao cliente. Fica separado para o servidor dedicado não ligar classes de cliente.
- **Os bytes não mudam.** `writeVec3` e `readVec3` não existem na 1.20.1 e viram três `double`, que é o mesmo formato.

| Loader | Transporte |
| --- | --- |
| NeoForge | um envelope genérico `CustomPacketPayload` por id |
| Forge | `SimpleChannel` com a mesma versão, tratamento dentro de `enqueueWork` |
| Fabric | `ServerPlayNetworking` e `ClientPlayNetworking`; lê na thread de rede e trata na principal |

### Eventos

As classes de `shared` perdem `@SubscribeEvent` e `@EventBusSubscriber` e expõem métodos sem tipo do loader. Uma classe de eventos por loader chama todos:

| Hoje | Método em `shared` |
| --- | --- |
| `HornService.onLevelTick`, `TrainHornEvents.onLevelTick` | `tick(ServerLevel)` |
| `VehicleHornSessions.onServerTick` | `tick(MinecraftServer)` |
| `onServerStopped` nas três | `clear()` |
| `CreateHornsClient`, `HornRenderSetup`, `TuningHint`, `VehicleHornKeys.Ticker` | `HornClientHooks.tick()`, `disconnect()` e `levelUnloaded()`, que chamam os demais na ordem atual |
| `CameraShake.apply(event)` | devolve os três ângulos a somar |
| `PulseLock.onPlay(event)` | `onPlay(SoundInstance, Channel)` |
| `BikeBellPose.onHand(event)` | `hidesHand(InteractionHand)` |
| `BulbHornPose.onUse(event)` | `onUse(Player, InteractionHand)` |

### Veículos

`VehicleHornKeyHandler` chama `SableCompat` diretamente. Ele passa a consultar uma lista de `VehicleProvider`. O Create sempre se registra. O Sable se registra só no target NeoForge e com o mod instalado. O Loconautics continua com eventos e mixins próprios.

### Poses

`HornArmPoses`, em `shared`, decide a pose de cada braço (`BELL_HOLD`, `BELL_PULL`, `BULB` ou nenhuma) e a aplica em um `HumanoidModel`. Os `EnumProxy` de `BikeBellPose` e `BulbHornPose` saem para uma classe do NeoForge, e o `enumextensions.json` aponta para ela.

### Configuração

`HornsServerConfig` e `HornsClientConfig` continuam em `shared`, com chaves, comentários, limites e padrões escritos uma vez. Os campos viram `Supplier`, e a construção passa por um `HornConfigBuilder` com um adaptador por versão: `ModConfigSpec` na 1.21.1 e `ForgeConfigSpec` na 1.20.1, comum a Forge e Fabric. As duas especificações já implementam `Supplier` nos valores e têm `isLoaded()`.

## 6. Diferenças entre 1.20.1 e 1.21.1

### Trocas que servem às duas versões

Ficam em `shared`, sem classe por versão. Todas compilaram nas duas versões, menos a da tag, que não foi testada.

| Hoje | Troca |
| --- | --- |
| `ResourceLocation.fromNamespaceAndPath` (8 usos) | `CreateHorns.id(namespace, path)`, sobre `ResourceLocation.tryBuild`, que existe nas duas |
| `Math.clamp` em `DopplerModel` e `JerichoSirenAnimator` (4 usos, Java 21) | `HornMath.clamp` |
| Métodos de bloco `protected` | `public`, que compila nas duas |
| `TuningScreen.renderBackground` | `renderWindowBackground`, com a mesma assinatura nas duas |
| `renderModel` com `ModelData` e `RenderType` | versão de nove argumentos, que existe nos três JARs |
| `getRenderBoundingBox` no renderer | cálculo em `HornBlockEntity.createRenderBoundingBox()`, que o Create tem nas duas; o renderer só devolve `be.getRenderBoundingBox()` |
| `HornBlock.WRENCHES` aponta para `c:tools/wrench` | tag própria `create_horns:wrenches`, com o conteúdo convertido por loader |

O Create guarda a caixa de renderização em cache. `HornBlockEntity` precisa chamar `invalidateRenderBoundingBox()` quando o estado do bloco muda.

### Classes com o mesmo nome em cada versão

| Classe | 1.21.1 | 1.20.1 |
| --- | --- | --- |
| `HornBlockBase` (de `HornBlock` e `LargeHornBlock`) | `useItemOn` e `useWithoutItem`; `playerWillDestroy` devolve `BlockState`; `isPathfindable` com dois argumentos | `use`, que devolve `PASS` com a Wrench na mão; `playerWillDestroy` é `void`; `isPathfindable` com quatro |
| `HornBlockEntityBase` | `read` e `write` com `HolderLookup.Provider` | sem o parâmetro |
| `HornItemBase` (de `HandheldHornItem`) | `getUseDuration(stack, entity)` | `getUseDuration(stack)` |
| `HornScreenBase` (de `TuningScreen`) | `mouseScrolled` com dois eixos | um eixo |
| `HornConfigSpec` | `ModConfigSpec` | `ForgeConfigSpec` |
| `McVersion.tickRate(level)` (de `ListenerMotion`) | `tickRateManager().tickrate()` | 20 |
| `McVersion.mulPose(ms, matrix)` | `PoseStack.mulPose(Matrix4f)` | ver abaixo |

**Normais das peças animadas.** Na 1.20.1, `mulPoseMatrix` muda a posição e não as normais, o que foi confirmado no bytecode. Trocar uma chamada pela outra compila, mas ilumina errado as peças que giram. O método da 1.20.1 multiplica também a matriz de normais por `m.normal()`. Os animadores usam escala, então ele precisa manter o comprimento das normais, como faz `PoseStack.scale`.

**Anotações.** `HornVisual` usa `Consumer<@Nullable Instance>`, que falha com versões antigas do JetBrains Annotations. Os targets 1.20.1 e o `common` fixam `org.jetbrains:annotations:24.1.0`, a versão usada na compilação de teste do `common`.

### Acesso a membros fechados

| Membro | Usado por | 1.21.1 | 1.20.1 |
| --- | --- | --- | --- |
| `Channel.source` | `PulseLock` | já aberto | abrir |
| `SoundManager.soundEngine` | `ClipPreload` | já aberto | abrir |
| `SoundEngine.soundBuffers`, `SoundEngine.loaded` | `ClipPreload` | já abertos | abrir |
| `VoxelShape.shape` | `DrawnShape` | já aberto | abrir |
| Construtor `VoxelShape(DiscreteVoxelShape)` | `DrawnShape` | já acessível | abrir |
| `VoxelShape.getCoords(Direction.Axis)` | `DrawnShape` | já acessível | abrir |

No Forge é um access transformer com nomes SRG. No Fabric é um access widener.

### API do Create

As classes do Create e do Flywheel que o mod importa existem no 6.0.8 Forge e no 6.0.8.1 Fabric. Além de `read/write`:

- `CustomRenderedItemModelRenderer`, no Fabric, implementa `DynamicItemRenderer`, da Fabric API;
- `CustomRenderedItemModel`, no Fabric, estende `ForwardingBakedModel`.

## 7. Hooks por loader

| Função | NeoForge 1.21.1 | Forge 1.20.1 | Fabric 1.20.1 |
| --- | --- | --- | --- |
| Entrada | `@Mod` | `@Mod`, com cliente isolado | `ModInitializer` e `ClientModInitializer` |
| Tick de mundo | `LevelTickEvent.Post` | `TickEvent.LevelTickEvent`, `Phase.END` | `ServerTickEvents.END_WORLD_TICK` |
| Tick e fim do servidor | `ServerTickEvent.Post`, `ServerStoppedEvent` | `TickEvent.ServerTickEvent`, `ServerStoppedEvent` | `END_SERVER_TICK`, `ServerLifecycleEvents.SERVER_STOPPED` |
| Tick do cliente | `ClientTickEvent.Post` | `TickEvent.ClientTickEvent`, `Phase.END` | `ClientTickEvents.END_CLIENT_TICK` |
| Saída do servidor | `LoggingOut` | igual | `ClientPlayConnectionEvents.DISCONNECT` |
| Mundo descarregado no cliente | `LevelEvent.Unload` | igual | `ClientWorldEvents.UNLOAD` (Porting Lib) |
| Tecla H | `RegisterKeyMappingsEvent` | igual | `KeyBindingHelper`, sem contexto de conflito |
| Uso do item no ar | `RightClickItem` | igual | `UseItemCallback` |
| Tremor de câmera | `ComputeCameraAngles` | igual | `CameraSetupCallback` (Porting Lib) |
| Esconder a mão livre | `RenderHandEvent` | igual | `RenderHandCallback` (Porting Lib) |
| Quem segura o item em terceira pessoa | `RenderLivingEvent` | igual | `LivingEntityRenderEvents` (Porting Lib) |
| Transformação em primeira pessoa | `IClientItemExtensions` | igual, via `initializeClient` | mixin em `ItemInHandRenderer` |
| Pose dos braços | extensão de enum | `ArmPose.create` | mixin em `HumanoidModel` |
| Modelo do item na mão | `ModifyBakingResult` | igual | `ModelLoadingPlugin` e `BuiltinItemRendererRegistry` |
| Aba criativa | `CreativeModeTab.builder()` | igual | `FabricItemGroup.builder()` |
| `PulseLock` | `PlaySoundSourceEvent` | igual | mixin em `SoundEngine` |

A Porting Lib e o Forge Config API Port já vêm dentro do Create Fabric. Não viram dependência nova para o jogador.

### Os três pontos de risco no Fabric

Nenhum tem evento equivalente. Cada um tem um desenho conferido no bytecode, mas nenhum rodou no jogo. A tarefa 3.5 os prova antes do porte.

**`PulseLock`.** Precisa rodar na thread de som, logo depois que o clipe começou. `SoundEngine.play` guarda o canal em `instanceToChannel` e só depois passa o buffer a um consumidor, que enfileira o início do clipe com `ChannelHandle.execute`. O mixin envolve o primeiro `thenAccept` de `play` (`@WrapOperation`, do MixinExtras que vem no Fabric Loader). Depois do consumidor original, ele enfileira `PulseLock.onPlay` no mesmo canal. Como a fila é a mesma, a chamada roda logo após o clipe começar, sem depender do nome sintético da lambda.

**Pose dos braços.** `HumanoidModel.poseRightArm` e `poseLeftArm` são o ponto onde os outros loaders aplicam a pose. O mixin injeta no início dos dois, aplica `HornArmPoses` e cancela a pose original. A Bike Bell move os dois braços, então a ordem dos métodos precisa ser conferida com a sineta em cada mão.

**Primeira pessoa.** Em `ItemInHandRenderer.renderArmWithItem`:

- Bulb Horn: `@ModifyVariable` zera o progresso de equipar quando `suppressEquip` vale. O efeito é o mesmo de hoje, que soma `0.6 × equip` para anular a descida.
- Bike Bell: injeção no início, que chama `BikeBellPose.placeHand` e `renderItem` e cancela o resto.

## 8. Recursos e dados

`assets/` é único. São 29 MB, quase tudo dos 1100 OGG versionados em `sounds/horns`, e cada JAR fica com cerca de 25 MB. Os modelos não usam campos de loader e servem às duas versões.

`data/` continua canônico em `targets/1.21.1/neoforge/src/main/resources`: 15 receitas, 15 loot tables e a tag `mineable/pickaxe`, mais a nova `create_horns:wrenches`. A task `prepareSharedResources`, em `targets/1.20.1`, gera uma cópia por loader:

| Regra | Forge 1.20.1 | Fabric 1.20.1 |
| --- | --- | --- |
| Pastas | `recipes`, `loot_tables`, `tags/blocks`, `tags/items` | igual |
| Resultado de receita | `id` vira `item` | igual |
| Montagem mecânica (7) | `accept_mirrored` vira `acceptMirrored` | igual |
| Montagem sequencial (2) | `transitional_item` vira `transitionalItem`, e `id` vira `item` em `results`, inclusive dentro de `sequence` | igual |
| `c:plates/{iron,brass,copper}` | `forge:plates/*` | `c:{iron,brass,copper}_plates` |
| `c:nuggets/{iron,copper}` | `forge:nuggets/*` | `c:{iron,copper}_nuggets` |
| `c:ingots/zinc` | `forge:ingots/zinc` | `c:zinc_ingots` |
| `c:storage_blocks/{iron,brass}` | `forge:storage_blocks/*` | `c:{iron,brass}_blocks` |
| `c:tools/wrench` | `forge:tools/wrench` | `c:wrenches` |

Nomes e campos conferidos nos JARs do Create e da Porting Lib. As tags `forge:nuggets/iron` e `forge:storage_blocks/iron` são do próprio Forge. O build falha se sobrar uma tag `c:` sem regra.

Metadados por target:

| Arquivo | 1.21.1 | 1.20.1 |
| --- | --- | --- |
| `pack.mcmeta` | formato 34 | formato 15 |
| Mixins de cliente | `JAVA_21` | `JAVA_17`; no Forge com refmap e `MixinConfigs` no manifesto |
| `create_horns.loconautics.mixins.json` | só aqui | não vai |

### Arquivos com caminho fixo

| Uso | Arquivos |
| --- | --- |
| Áudio | `tools/audio/synth/{press,horn-clips,blind-test}.mjs`, `tools/audio/synth/horn_clips.py`, `tools/audio/synth/README.md`, `audio-src/README.md` |
| Modelos e imagens | `blockbench/tools/horn_kit.py`, `blockbench/tools/render_anim.py`, `tools/media-kit/manifests/media-kit.json` (o `provenance.json` é regenerado) |
| Regras e skills | `AGENTS.md`, `.agents/rules/testing-and-regression.md`, `.agents/skills/create-horn-sfx/SKILL.md`, `.agents/skills/create-horn-visuals/references/captura.md` e `assets/review.gradle` |
| Comandos | `.vscode/tasks.json`, `.github/workflows/ci.yml`, `.github/mod-pipeline.json` |
| Links em documentos | `docs/matriz-regressao.md`, `docs/MEDIA_KIT.md`, `docs/concepts/refinamento.md`, 11 fichas em `docs/polimento`, `videos/ROTEIRO.md` |

`press.mjs` e `horn-clips.mjs` leem `HornDefinitions.java`. Se o caminho deles não mudar junto, a geração de som quebra. `tools/audio/build_sounds.py` também monta caminhos e precisa ser conferido.

## 9. Build

### Orquestrador

O `build.gradle` da raiz chama o wrapper de cada versão com o JDK do target e repassa `mod_version`. Tasks:

| Task | O que faz |
| --- | --- |
| `:common:check` | JUnit de `common` em Java 17 |
| `check-neoforge-1.21.1` | suíte no perfil Ferrovia, com todos os mods |
| `check-neoforge-1.21.1-flight` | `-PnoLoconautics` |
| `check-neoforge-1.21.1-base` | `-PnoSable` |
| `check-forge-1.20.1`, `check-fabric-1.20.1` | compila e roda os GameTests |
| `build-<target>` | JAR de produção |
| `verify-<target>` | depende de `check` e `build` do target e roda `tools/verify-jar.mjs` |
| `checkAll`, `buildAll` | tudo |

Os comandos partem da raiz, com o mesmo cache de hoje:

```powershell
$env:GRADLE_USER_HOME = "$PWD\.gradle-create_horns"
```

```powershell
.\gradlew check-neoforge-1.21.1
```

Para uma classe de teste ou o cliente, o wrapper da versão recebe a pasta:

```powershell
.\targets\1.21.1\gradlew.bat -p targets\1.21.1 :neoforge:test --tests "*TuningScreenTest"
```

### Ferramentas

Gradle 8.11.1 em todos, JDK 17 para 1.20.1 e JDK 21 para 1.21.1. Há versões mais novas do `legacyforge` e do Loom. O plano fixa as que já compilaram juntas.

**1.21.1:** ModDevGradle 2.0.144, com o `build.gradle` atual. Os caminhos de `libs/`, `runs/` e `docs/concepts` passam a sair da raiz do repositório. `runs/client` e `runs/server` não mudam, para manter mundos e capturas.

**Forge 1.20.1:** `net.neoforged.moddev.legacyforge` 2.0.144. O Create publica um artefato de desenvolvimento sem bibliotecas aninhadas, que permite remapear cada uma:

```groovy
modImplementation('com.simibubi.create:create-1.20.1:6.0.8-291:slim') { transitive = false }
modImplementation 'net.createmod.ponder:Ponder-Forge-1.20.1:1.0.91'
modCompileOnly   'dev.engine-room.flywheel:flywheel-forge-api-1.20.1:1.0.5'
modRuntimeOnly   'dev.engine-room.flywheel:flywheel-forge-1.20.1:1.0.5'
modImplementation 'com.tterrag.registrate:Registrate:MC1.20-1.3.3'
modRuntimeOnly   'io.github.llamalad7:mixinextras-forge:0.4.1'
annotationProcessor 'org.spongepowered:mixin:0.8.5:processor'
```

Create, Ponder e Flywheel vêm de `maven.createmod.net`, e o Registrate de `maven.ithundxr.dev/mirror`. As versões são as que o JAR publicado do Create 6.0.8 leva dentro. O artefato existe no Maven, mas esta combinação ainda não foi compilada. A que já compilou usa `maven.modrinth:LNytGWDc:8amzvn9x`, com Ponder, Flywheel e Registrate em `modCompileOnly`. Ela fica como alternativa.

**Fabric 1.20.1:** Loom 1.9.2, com o transformador `NestedFabricMods` e a conferência de SHA-256 copiados do `copycat-replace`, e Create `maven.modrinth:Xbc0uyRg:HAqwA6X1`. Sem o transformador a compilação falha, porque o Loom descarta as bibliotecas aninhadas. **Não usar `splitEnvironmentSourceSets()`**, porque `shared` tem classes de cliente e de servidor na mesma pasta.

### Artefatos

- Nome: `horns-and-whistles-<versão>+<mc>-<loader>.jar`.
- Dependências obrigatórias: `create` no NeoForge e no Forge; `create`, `fabric-api` e `forgeconfigapiport` no `fabric.mod.json`. No CurseForge, o Fabric declara `create-fabric` e `fabric-api`.
- Os JARs 1.20.1 não citam Sable, Aeronautics nem Loconautics, nem como opcionais.
- O JAR de fontes exclui os OGG. Ele não é publicado e hoje repete os 24 MB de som.

`tools/verify-jar.mjs` confere nos três:

- versão, dependências e metadados expandidos;
- bytecode até Java 17 ou Java 21;
- as 15 buzinas, com sons, modelos, texturas, traduções, loot e as 15 receitas no formato da versão;
- mixins com refmap, access transformer ou access widener;
- ausência de testes, showcase, classes de outros mods e, na 1.20.1, das integrações da 1.21.1.

`tools/verify-jar.test.mjs` estraga cópias de um JAR válido (sem refmap, com tag `c:` errada, com classe Java 21, com classe do showcase) e exige que cada uma seja recusada.

### CI

`mod-pipeline.json` final:

| Campo | Valor |
| --- | --- |
| `java` | `[17, 21]`, com 21 por último, porque o último vira o Java do Gradle |
| `checks` | `[":common:check"]` |
| Task de cada target | `verify-<target>` |
| Arquivos | `targets/<mc>/<loader>/build/libs/horns-and-whistles-*+<mc>-<loader>.jar` |
| Dependências | `create(required)` no NeoForge e no Forge; `create-fabric(required)` e `fabric-api(required)` no Fabric |

O job `regression` do `ci.yml` roda `check-neoforge-1.21.1-base` e `check-neoforge-1.21.1-flight`. O perfil Ferrovia já roda em `verify-neoforge-1.21.1`. Um target só entra no arquivo quando pode ser publicado, porque o `mc-ci` publica todos os que estão na lista.

## 10. Fases e tarefas

Tudo na branch `feat/multiloader`, que parte de `feat/new-horn-models`, com um commit por fase. Cada commit compila e passa nos testes dos targets existentes. As fases 1 e 2 não mudam nada para o jogador e não entram no changelog.

### Fase 0: ponto de partida

- [ ] **0.1** Enviar `feat/new-horn-models` (dois commits locais) e integrar em `main`. A fase 1 move quase todos os arquivos.
- [x] **0.2** Decidir o que ainda serve nas branches locais fora desta linha, no worktree `claude/intelligent-meitner-c07e3c` e no `stash@{0}` ("tunning"). Depois da fase 1, trazer algo delas exige refazer à mão. Não apagar nada sem conferir. **Resultado:** nada a trazer. Só `fix/missing-loconautics-support` tem commits fora desta linha, e a correção do primeiro clique e os testes dela já foram refeitos aqui. O stash é o começo do `TuningBell`, que também já está aqui.
- [x] **0.3** Rodar os três perfis e o `build`. Guardar em `runs/multiloader-baseline/` o JAR e a contagem de testes. Referência esperada: 363 testes, 0 ignorados no Ferrovia, 7 no Voo e 9 no Base. **Resultado:** igual à referência.

**Aceite:** `main` com todo o trabalho, árvore limpa e referência guardada.

### Fase 1: nova estrutura, só 1.21.1

- [x] **1.1** Ainda na estrutura atual, criar `api/ClipTimings` (`oneshotTicks`, `startTicks`, `endTicks`) e `api/HornMath` (`clamp` e `lerp`, os dois únicos métodos de `Mth` usados ali). `HornDefinition` implementa `ClipTimings`, e `EnvelopeProgress` passa a recebê-lo. Trocar `Mth` e `Math.clamp` nos 30 arquivos de `common`.
- [x] **1.2** Mover tudo com `git mv`, em um commit sem edição de conteúdo Java, conforme a tabela da seção 4. `DopplerCoreTest` e `DopplerBenchmark` vão para `common/src/test`. O resto de `src/test` e `src/showcase` vai para `targets/1.21.1/neoforge`. No mesmo commit entram os arquivos de build: `common/build.gradle`, `gradle/target-conventions.gradle`, `targets/1.21.1/*` e o orquestrador.
- [x] **1.3** Atualizar os caminhos fixos da seção 8. Conferir com `git grep -nE "src/(main|test|showcase)"` fora de `common`, `shared` e `targets`: só podem sobrar caminhos novos.
- [x] **1.4** Ajustar `mod-pipeline.json` (só `neoforge-1.21.1`), `ci.yml`, `.vscode/tasks.json`, `AGENTS.md` e as regras de teste para os comandos da seção 9.
- [x] **1.5** Criar `tools/verify-jar.mjs` e seu teste.

**Aceite:**

- a soma dos testes de `common` e dos três perfis é igual à da fase 0;
- o JAR tem as mesmas entradas e o mesmo CRC do JAR de referência, exceto o que a tarefa 1.1 mudou;
- `/showcase` abre no cliente, `press.mjs` acha as 15 buzinas e a CI passa no PR.

**Resultado:** 3 testes em `common` e 360 em cada perfil, com 0, 7 e 9 ignorados: a mesma soma da fase 0. No JAR mudaram só as classes da tarefa 1.1. Falta abrir `/showcase` no cliente e ver a CI no PR.

### Fase 2: separar o loader da lógica, só 1.21.1

Contratos na seção 5, trocas na seção 6.

- [x] **2.1** **Antes de mexer nos pacotes**, criar `PacketFormatTest`: codifica os nove com valores fixos e compara com bytes gravados no teste.
- [x] **2.2** `HornPacket`, `HornPackets`, `HornClientPackets`, `HornPlatform` e `HornClientPlatform`. Trocar os 12 usos de `PacketDistributor` em `HornService`, `BikeBellCycle`, `BulbHornCycle`, `BulbHornPose`, `TuningScreen` e `VehicleHornKeys`. `PacketCapture` passa a ser uma implementação da plataforma, sem mock estático.
- [x] **2.3** `HornRegistrar` nos cinco registros.
- [x] **2.4** Eventos: métodos neutros em `shared` e classes de eventos no NeoForge. `CompatSetup`, `HornNetwork`, `CreateHornsClient` e `HornRenderSetup` ficam só com a ligação.
- [x] **2.5** `HornConfigBuilder` e `HornConfigSpec`. `ConfigTestSupport` acompanha. O TOML gerado precisa sair igual ao atual.
- [x] **2.6** `HornBlockBase`, `HornBlockEntityBase`, `HornItemBase`, `HornScreenBase`, `McVersion` e as trocas comuns às duas versões, inclusive a tag `create_horns:wrenches`.
- [x] **2.7** `VehicleProvider` no lugar da chamada direta ao Sable.
- [x] **2.8** `HornArmPoses`, com `EnumProxy` só no NeoForge.
- [x] **2.9** Criar `SharedPurityTest`: `shared` e `common` não importam `net.neoforged`, `net.minecraftforge`, `net.fabricmc`, Sable nem Loconautics, e `common` não importa Minecraft.

**Aceite:**

- os três perfis passam sem perder teste, e `PacketFormatTest` passa sem mudar os bytes gravados;
- `verify-neoforge-1.21.1` passa;
- no cliente, com `/showcase compare`: as 15 buzinas com e sem Flywheel, a tela de afinação, a dica da Wrench, a Bike Bell e a Bulb Horn nas duas mãos.

**Resultado:** 364 testes em cada perfil, com 0, 7 e 9 ignorados, e nenhum teste perdido. Os bytes dos pacotes e os dois arquivos TOML são iguais aos gravados antes da mudança. Servidor dedicado e cliente iniciam em um mundo novo, e as capturas mostram blocos, itens nas duas mãos e jogador em terceira pessoa. Falta a revisão com `/showcase compare`: comparação sem Flywheel, tela de afinação e dica da Wrench.

### Fase 3: base da 1.20.1

- [x] **3.1** Builds de Forge e Fabric com um mod vazio. Os dois precisam **iniciar com o Create** em `runGameTestServer` e `runClient`, já que até hoje a combinação só foi compilada. No Forge, tentar primeiro o artefato `slim`. O Create registra os próprios GameTests, então rodar só os nossos: `forge.enabledGameTestNamespaces` no Forge e o `GameTestRegistryMixin` do `copycat-replace` no Fabric.
- [x] **3.2** As classes da coluna 1.20.1 da seção 6, o access transformer e o access widener. Depois disso, `common` e `shared` compilam nos dois loaders.
- [x] **3.3** `prepareSharedResources`, com um teste que converte as 15 receitas e compara campos e tags por loader.
- [x] **3.4** Entrada, `HornPlatform` e `HornRegistrar` dos dois loaders.
- [x] **3.5** Protótipos dos três pontos de risco do Fabric (seção 7):
  - `PulseLock`: registrar no log o deslocamento do novo canal ao soltar uma buzina com `pulse` e ouvir o cruzamento;
  - braços: Bike Bell e Bulb Horn em cada mão, em terceira pessoa e vistas por outro jogador;
  - primeira pessoa: erguer a sineta e apertar a Bulb sem a descida da mão.

**Aceite:** cliente e servidor dedicado iniciam nos dois loaders com as 15 buzinas registradas e as receitas carregadas sem erro no log. Os três protótipos funcionam. **Se um deles falhar, a fase para aqui**, e o Forge segue sozinho enquanto se busca outra saída.

**Resultado:** cliente e servidor dedicado iniciam com o Create nos dois loaders, com as 15 buzinas e as receitas sem erro no log. Cinco GameTests por loader cobrem registro, receitas, loot, tags e pacotes. Os três protótipos funcionam no Fabric: o canal novo do `PulseLock` já toca quando é alinhado e fica na posição pedida, nos dois sentidos da troca; as poses aparecem em cada mão; a mão não desce ao apertar a Bulb. Falta ouvir o cruzamento e ver as poses em outro jogador, na revisão da Fase 5.

O transform de artefato do `copycat-replace` foi trocado por uma extração em `.gradle/create-nested`: no Windows, o Gradle renomeava a pasta enquanto o antivírus lia os arquivos novos, e o build falhava quase sempre.

### Fase 4: Forge 1.20.1

- [x] **4.1** Rede, serviço, blocos, redstone, NBT e efeitos, com os GameTests `BL`, `SOM`, `CFG`, `FX`, `AFI-01`, `NET-01` e `NET-02`. Incluir a buzina energizada que recarrega (`BL-09`).
- [x] **4.2** Contraptions, trens, apito e tecla H, com `VEI-03` a `VEI-05`, `TRE-01` e `TRE-02`.
- [x] **4.3** Cliente: Flywheel, renderer alternativo, itens na mão, partículas, tremor, som, Doppler, tela e dica.
- [ ] **4.4** Revisão manual do target (seção 11) com o JAR final em uma instância limpa.
- [x] **4.5** Incluir `forge-1.20.1` no `mod-pipeline.json`, com changelog, README e página.

**Aceite:** `verify-forge-1.20.1` passa, a matriz P0 está fechada e o JAR roda fora do ambiente de desenvolvimento. Pode ser lançado.

**Resultado:** 36 GameTests, em um mundo real, com jogadores que entram por uma conexão em memória e recebem os bytes do loader. Há uma contraption em um rolamento e um trem montado em uma estação. O JAR final rodou fora do ambiente de desenvolvimento, com o Forge 47.4.26 e o Create 6.0.8 publicado. As capturas mostram as buzinas paradas e tocando, partículas, contraption, dica da Wrench e tela de afinação iguais às da 1.21.1, e uma nota escolhida na tela fica gravada. Com dois clientes em um servidor dedicado, a Bike Bell e a Bulb Horn aparecem em primeira pessoa e no outro jogador.

A tarefa 4.4 fica aberta pelo que depende de ouvido ou de mão: som nas notas extremas, crossfade, Doppler e abafado do Submarine; arrastar, rolar, chips e copiar na tela; e um trem com vários vagões.

No `runClient` do Forge com Flywheel ligado, nenhuma contraption aparece, nem as que não têm buzina. Com os JARs publicados elas aparecem, então isso é do ambiente de desenvolvimento. Para ver contraptions nele, usar `/flywheel backend flywheel:off`.

### Fase 5: Fabric 1.20.1

- [x] **5.1** Rede e servidor, com os mesmos GameTests do Forge. `BL-09` é o teste mais importante aqui: `HornBlockEntity.onLoad` depende de um gancho da Porting Lib.
- [x] **5.2** Contraptions, trens, apito e tecla H.
- [x] **5.3** Cliente, a partir dos protótipos da 3.5.
- [ ] **5.4** Revisão manual do target com o JAR final em uma instância limpa.
- [x] **5.5** Incluir `fabric-1.20.1` no `mod-pipeline.json`, com changelog, README e página.

**Aceite:** os mesmos cenários de GameTest do Forge e `verify-fabric-1.20.1` passam. A matriz P0 está fechada.

**Resultado:** os mesmos 36 GameTests do Forge passam, inclusive a buzina energizada que recarrega com o seu chunk. O JAR final rodou com o Fabric Loader 0.17.2 e os JARs publicados do Create e da Fabric API, em um mundo e com dois clientes em um servidor dedicado, com o mesmo resultado do Forge. Com e sem Flywheel, as capturas são iguais às da 1.21.1. A tarefa 5.4 fica aberta pelos mesmos itens da 4.4.

### Fase 6: fechamento

- [ ] **6.1** Matriz de regressão com uma coluna por target e nenhuma linha P0 em aberto.
- [ ] **6.2** Tabela de compatibilidade no README e na página do projeto. O mod não tem página em `mod-docs`; criá-la é uma decisão à parte.
- [ ] **6.3** Reduzir este arquivo às seções 3, 5, 6 e 7, como referência da estrutura.

## 11. Testes

| Camada | Onde roda | Cobre |
| --- | --- | --- |
| JUnit em `common` | uma vez, Java 17 | Doppler e o que ganhar teste sem Minecraft |
| JUnit da 1.21.1 | NeoForge, três perfis | a suíte atual, sem perder nenhum teste |
| GameTest em `targets/1.20.1/src/gameTest` | Forge e Fabric | blocos, redstone, NBT, pacotes, contraptions, trens, receitas |
| `verify-jar` | três artefatos | empacotamento |
| Revisão manual | três clientes e um servidor dedicado por target | som, imagem, poses e multiplayer |

O harness JUnit atual depende do `unitTest` do NeoForge. Por isso a 1.20.1 usa GameTest, como os outros projetos.

A [matriz de regressão](matriz-regressao.md) ganha uma coluna por target. Cada linha P0 precisa de teste automático ou de revisão manual registrada. `SAB-*` e `LOC-*` ficam como "não se aplica" na 1.20.1. Na primeira edição da matriz, corrigir `NET-01`, que cita 8 pacotes e são 9.

**Revisão manual de cada target 1.20.1:**

1. As 15 buzinas com e sem Flywheel, lado a lado com a 1.21.1: animação e iluminação das peças.
2. Bike Bell e Bulb Horn em cada mão, em primeira e terceira pessoa.
3. Ataque, loop e cauda nas notas extremas, com crossfade, Doppler e abafado do Submarine.
4. Tela de afinação: arrastar, rolar, Shift, chips, copiar e colar.
5. Trem com vários vagões: H, apito e chegada.
6. Dois clientes em servidor dedicado: `MAO-04`, `MAO-06`, `NET-03`, `NET-04` e `NET-06`.

## 12. Riscos

| Risco | Como tratar |
| --- | --- |
| Create para Forge 1.20.1 não inicia no ambiente do `legacyforge` | primeira tarefa da fase 3; se o `slim` falhar, usar o artefato do Modrinth |
| Hooks sem evento no Fabric | protótipos na 3.5, antes do porte |
| `onLoad` não rodar no Fabric e a buzina energizada não voltar a tocar | GameTest de recarga na 5.1 |
| Iluminação errada nas peças animadas da 1.20.1 | `McVersion.mulPose` com normais e comparação lado a lado |
| Mixin que funciona em desenvolvimento e falha no JAR final | `verify-jar` com JARs estragados e teste em instância limpa |
| Classe de cliente carregada no servidor dedicado | manter o teste ASM `DIST-02` e iniciar servidor em cada target |
| Formato de pacote alterado sem querer | `PacketFormatTest`, criado antes da mudança |
| O Fabric não compara a versão do protocolo ao conectar | checar `canSend` antes de enviar ao servidor e subir a versão do mod quando o protocolo mudar |
| Create Fabric parado na build 1744 | fixar a versão exata e o SHA-256 |
| Mundo levado da 1.20.1 para a 1.21.1 | manter IDs, propriedades de bloco e chaves NBT iguais; a migração em si não é garantida |

## 13. Decisões

1. Fabric só na 1.20.1.
2. GameTest na 1.20.1, em vez de refazer o harness JUnit.
3. Nome `horns-and-whistles-<versão>+<mc>-<loader>.jar`.
4. Forge antes do Fabric. É a versão mais pedida nos comentários e cria a base 1.20.1 que o Fabric reaproveita.
5. Chaves de configuração escritas uma vez em `shared`, com adaptador por versão.

**A confirmar antes da tarefa 4.5:** lançar o Forge 1.20.1 assim que ficar pronto ou esperar o Fabric. A recomendação é lançar logo. O Fabric concentra os três pontos de risco e não deve segurar quem joga no Forge.

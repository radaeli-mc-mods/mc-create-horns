# Estrutura multiloader: Create: Horns n' Whistles

O mod sai em três JARs do mesmo repositório: NeoForge 1.21.1, Forge 1.20.1 e Fabric 1.20.1. Este arquivo explica onde cada coisa fica e por quê. Os comandos estão no [AGENTS.md](../AGENTS.md), e o que foi testado em cada target, na [matriz de regressão](matriz-regressao.md).

A 1.20.1 não tem Sable, Create Aeronautics nem Loconautics. O resto é igual nos três.

## 1. Estrutura

```text
create-horns/
├── build.gradle                     orquestrador: check-*, client-*, build-*, verify-*, checkAll, buildAll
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
│   │       └── src/test/            suíte JUnit
│   └── 1.20.1/
│       ├── gradlew, settings.gradle, gradle.properties
│       ├── src/main/java/           classes da versão 1.20.1, comuns a Forge e Fabric
│       ├── src/gameTest/            GameTests e cenários de cliente comuns a Forge e Fabric
│       ├── src/test/                conversão das receitas, loot tables e tags
│       ├── forge/
│       └── fabric/
├── libs/                            JARs locais
├── runs/                            client e server da 1.21.1; 1.20.1/<loader>-* da 1.20.1
└── tools/verify-jar.mjs
```

`common` é um módulo compilado e testado sozinho. Nos targets, `common` e `shared` entram como pasta de fontes, então as classes vão direto para o JAR, sem JAR aninhado.

### Regra para escolher a pasta

1. Não importa Minecraft: `common`.
2. Compila igual em 1.20.1 e 1.21.1: `shared`.
3. Muda com a versão do Minecraft: `targets/1.20.1/src` ou `targets/1.21.1/neoforge/src`, com o mesmo nome de classe e as mesmas assinaturas.
4. Usa API do loader: `targets/<mc>/<loader>`.

`shared` e `common` usam só recursos do Java 17. O target 1.21.1 compila `shared` com Java 21 e não acusa o erro, então quem garante isso é a compilação da 1.20.1.

## 2. Contratos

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
| NeoForge 1.21.1 | `PacketDistributor.sendToServer`, direto. `CatnipServices.NETWORK` é só de cliente e quebra os testes unitários. |
| Forge e Fabric 1.20.1 | `AllPackets.getChannel().sendToServer`. O tipo do canal muda entre os dois, então cada loader tem a sua chamada. |

### Registro

`ModSounds`, `ModBlocks`, `ModItems`, `ModBlockEntities` e `ModCreativeTabs` ficam em `shared` e recebem um `HornRegistrar`:

```java
public interface HornRegistrar {
    <R, T extends R> Supplier<T> register(ResourceKey<Registry<R>> registry, String name, Supplier<T> factory);
}
```

NeoForge e Forge usam `DeferredRegister`. O Fabric chama `Registry.register` na hora, então a ordem fixa é sons, blocos, itens, entidade de bloco e aba. O resultado é sempre um `Supplier`, que só vale depois do registro.

### Pacotes

Os nove payloads (sete em `network`, dois em `compat/network`) são records que implementam `HornPacket`:

```java
public interface HornPacket {
    ResourceLocation id();
    void write(FriendlyByteBuf buf);
}
```

- Cada record tem um método `read(FriendlyByteBuf)`. `HornSource` também.
- `HornPackets`, em `shared`, lista id, classe e leitor de cada pacote, com a versão de protocolo `"3"`. Para os que vão ao servidor, guarda também o tratamento.
- `HornClientPackets`, em `shared/client`, trata os que chegam ao cliente. Fica separado para o servidor dedicado não ligar classes de cliente.
- **Os bytes são os mesmos em todos os targets.** `PacketFormatTest` e um GameTest comparam com os gravados em `PacketSamples`. `writeVec3` não existe na 1.20.1, então as posições são três `double`, que é o mesmo formato.

| Loader | Transporte |
| --- | --- |
| NeoForge | um envelope genérico `CustomPacketPayload` por id |
| Forge | `SimpleChannel` com a mesma versão de protocolo, tratamento dentro de `enqueueWork` |
| Fabric | `ServerPlayNetworking` e `ClientPlayNetworking`; lê na thread de rede e trata na principal |

### Eventos

As classes de `shared` não conhecem eventos. Cada loader liga os seus a estes métodos:

| Quando | Método em `shared` |
| --- | --- |
| Fim do tick de um mundo ou do servidor | `HornServerHooks.tick(ServerLevel)` e `tick(MinecraftServer)` |
| Servidor parou | `HornServerHooks.stopped()` |
| Tick do cliente, saída do servidor, mundo descarregado | `HornClientHooks` |
| Ângulos da câmera | `CameraShake.apply`, que devolve o que somar |
| Um clipe começou | `PulseLock.onPlay(SoundInstance, Channel)`, na thread de som |
| Mão livre em primeira pessoa | `BikeBellPose.hidesHand(InteractionHand)` |
| Uso do item no ar | `BulbHornPose.onUse(Player, InteractionHand)` |

### Veículos

`VehicleHornKeyHandler` consulta uma lista de `VehicleProvider`. O Create sempre se registra. O Sable se registra só no NeoForge e com o mod instalado. O Loconautics tem eventos e mixins próprios.

### Poses

`HornArmPoses`, em `shared`, decide a pose de cada braço (`BELL_HOLD`, `BELL_PULL`, `BULB` ou nenhuma) e a aplica em um `HumanoidModel`. Os `EnumProxy` ficam em `HornArmPoseParams`, no NeoForge, e o `enumextensions.json` aponta para ela.

### Configuração

`HornsServerConfig` e `HornsClientConfig` ficam em `shared`, com chaves, comentários, limites e padrões escritos uma vez. Os campos são `Supplier`, e a construção passa por um `HornConfigBuilder` com um adaptador por versão: `ModConfigSpec` na 1.21.1 e `ForgeConfigSpec` na 1.20.1, comum a Forge e Fabric.

## 3. Diferenças entre 1.20.1 e 1.21.1

### Trocas que servem às duas versões

Ficam em `shared`, sem classe por versão.

| Em vez de | Usar |
| --- | --- |
| `ResourceLocation.fromNamespaceAndPath` | `CreateHorns.id(namespace, path)`, sobre `ResourceLocation.tryBuild`, que existe nas duas |
| `Math.clamp` (Java 21) | `HornMath.clamp` |
| Métodos de bloco `protected` | `public`, que compila nas duas |
| `TuningScreen.renderBackground` | `renderWindowBackground`, com a mesma assinatura nas duas |
| `renderModel` com `ModelData` e `RenderType` | versão de nove argumentos, que existe nos três JARs |
| `getRenderBoundingBox` no renderer | cálculo em `HornBlockEntity.createRenderBoundingBox()`, que o Create tem nas duas; o renderer só devolve `be.getRenderBoundingBox()` |
| A tag `c:tools/wrench` | tag própria `create_horns:wrenches`, com o conteúdo convertido por loader |

O Create guarda a caixa de renderização em cache, então `HornBlockEntity` chama `invalidateRenderBoundingBox()` quando o estado do bloco muda.

### Classes com o mesmo nome em cada versão

| Classe | 1.21.1 | 1.20.1 |
| --- | --- | --- |
| `HornBlockBase` (de `HornBlock` e `LargeHornBlock`) | `useItemOn` e `useWithoutItem`; `playerWillDestroy` devolve `BlockState`; `isPathfindable` com dois argumentos | `use`, que devolve `PASS` com a Wrench na mão; `playerWillDestroy` é `void`; `isPathfindable` com quatro |
| `HornBlockEntityBase` | `read` e `write` com `HolderLookup.Provider` | sem o parâmetro |
| `HornItemBase` (de `HandheldHornItem`) | `getUseDuration(stack, entity)` | `getUseDuration(stack)`; uma classe por loader, porque o Forge liga o renderer pelo item |
| `HornScreenBase` (de `TuningScreen`) | `mouseScrolled` com dois eixos | um eixo |
| `HornConfigSpec` | `ModConfigSpec` | `ForgeConfigSpec` |
| `McVersion.tickRate(level)` (de `ListenerMotion`) | `tickRateManager().tickrate()` | 20 |
| `McVersion.mulPose(ms, matrix)` | `PoseStack.mulPose(Matrix4f)` | ver abaixo |

**Normais das peças animadas.** Na 1.20.1, `mulPoseMatrix` muda a posição e não as normais. Trocar uma chamada pela outra compila, mas ilumina errado as peças que giram. O método da 1.20.1 multiplica também a matriz de normais por `m.normal()`. Os animadores usam escala, então ele mantém o comprimento das normais, como faz `PoseStack.scale`.

**Anotações.** `HornVisual` usa `Consumer<@Nullable Instance>`, que falha com versões antigas do JetBrains Annotations. Os targets 1.20.1 e o `common` fixam `org.jetbrains:annotations:24.1.0`.

### Acesso a membros fechados

| Membro | Usado por | 1.21.1 | 1.20.1 |
| --- | --- | --- | --- |
| `Channel.source` | `PulseLock` | access transformer | access transformer ou widener |
| `SoundManager.soundEngine` | `ClipPreload` | access transformer | access transformer ou widener |
| `SoundEngine.soundBuffers`, `SoundEngine.loaded` | `ClipPreload` | access transformer | access transformer ou widener |
| `VoxelShape.shape` | `DrawnShape` | access transformer | access transformer ou widener |
| Construtor `VoxelShape(DiscreteVoxelShape)` | `DrawnShape` | acessível | access transformer ou widener |
| `VoxelShape.getCoords(Direction.Axis)` | `DrawnShape` | acessível | access transformer ou widener |

No Forge o access transformer usa nomes SRG e repete `getCoords` nas subclasses que o sobrescrevem.

### API do Create

As classes do Create e do Flywheel que o mod importa existem no 6.0.8 Forge e no 6.0.8.1 Fabric. Além de `read/write`:

- `CustomRenderedItemModelRenderer`, no Fabric, implementa `DynamicItemRenderer`, da Fabric API;
- `CustomRenderedItemModel`, no Fabric, estende `ForwardingBakedModel`.

## 4. Hooks por loader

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

A Porting Lib e o Forge Config API Port já vêm dentro do Create Fabric. O jogador não instala nada além do Create Fabric e da Fabric API.

### Os três mixins do Fabric

Não há evento equivalente para estes. Um mixin que não encontra o alvo impede o jogo de abrir (`defaultRequire: 1`).

**`PulseLockMixin`.** Precisa rodar na thread de som, logo depois que o clipe começou. `SoundEngine.play` guarda o canal em `instanceToChannel` e só depois passa o buffer a um consumidor, que enfileira o início do clipe com `ChannelHandle.execute`. O mixin envolve o primeiro `thenAccept` de `play` (`@WrapOperation`, do MixinExtras que vem no Fabric Loader). Depois do consumidor original, ele enfileira `PulseLock.onPlay` no mesmo canal. Como a fila é a mesma, a chamada roda logo após o clipe começar, sem depender do nome sintético da lambda.

**`ArmPoseMixin`.** `HumanoidModel.poseRightArm` e `poseLeftArm` são o ponto onde os outros loaders aplicam a pose. O mixin injeta no início dos dois, aplica `HornArmPoses` e cancela a pose original. A Bike Bell move os dois braços.

**`FirstPersonHandMixin`.** Em `ItemInHandRenderer.renderArmWithItem`:

- Bulb Horn: `@ModifyVariable` zera o progresso de equipar quando `suppressEquip` vale. O efeito é o mesmo de hoje, que soma `0.6 × equip` para anular a descida.
- Bike Bell: injeção no início, que chama `BikeBellPose.placeHand` e `renderItem` e cancela o resto.

### Contraptions no `runClient` do Forge

Com o Flywheel ligado, nenhuma contraption aparece no `runClient` do Forge 1.20.1, nem as que não têm buzina. Com os JARs publicados elas aparecem. Para ver contraptions no ambiente de desenvolvimento, usar `/flywheel backend flywheel:off`.

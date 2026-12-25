# Plano multiloader: Create: Horns n' Whistles

Revisado em 2026-12-23. Substitui a versão que cobria só Forge 1.20.1.

## 1. Escopo

Um repositório, uma versão do mod e três JARs. Todos têm as mesmas buzinas, mecânicas, sons e animações.

| Target | Loader | Java | Create | Integrações opcionais |
| --- | --- | ---: | --- | --- |
| `neoforge-1.21.1` | NeoForge 21.1.236 | 21 | 6.0.10 | Sable, Aeronautics, Loconautics |
| `forge-1.20.1` | Forge 47.4.10 | 17 | 6.0.8 | nenhuma existe para esta versão |
| `fabric-1.20.1` | Fabric Loader 0.17.2, Fabric API 0.92.6 | 17 | Create Fabric 6.0.8.1 (build 1744) | nenhuma existe para esta versão |

**Fabric 1.21.1 fica fora.** O Create Fabric não tem versão para 1.21.1, e o Create Fly começa na 1.21.8. A estrutura aceita `targets/1.21.1/fabric` se isso mudar. O Sable já publica para Fabric 1.21.1, mas sem o Create ele não serve ao mod.

Disponibilidade consultada na API do Modrinth em 2026-12-23:

| Mod | 1.20.1 Forge | 1.20.1 Fabric | 1.21.1 NeoForge | 1.21.1 Fabric |
| --- | --- | --- | --- | --- |
| Create | 6.0.8 | 6.0.8.1 | 6.0.10 | não |
| Sable | não | não | 2.0.7 | 2.0.7 |
| Create Aeronautics | não | não | 1.3.3 | não |
| Loconautics | não | não | 0.1.4BETA | não |

A migração mantém as versões fixadas hoje (Sable 2.0.5, Aeronautics 1.3.2). Atualizar dependências é outra mudança.

### O que é paridade

Entram nos três targets:

- as 15 buzinas do catálogo e as cópias `new_` de comando;
- blocos de uma e duas partes, notas, Wrench, óculos e painel de afinação;
- redstone, contraptions, trens do Create, apito de condução, chegada automática e tecla H;
- Bike Bell e Bulb Horn na mão, em primeira e terceira pessoa;
- animações com Flywheel e sem ele, partículas e tremor de câmera;
- Doppler, crossfade, `PulseLock`, limite de vozes e rolloff;
- efeitos em entidades, configurações, receitas, loot e traduções.

Só o NeoForge 1.21.1 tem veículos do Sable/Aeronautics e trens do Loconautics. O harness `showcase` também fica só nele, porque é ferramenta de gravação e não vai no JAR.

Uma diferença vem do próprio jogo: a 1.20.1 não tem `/tick rate`. Nela, a parte de `DOP-09` que varia a taxa de ticks não se aplica, e o Doppler usa 20 ticks por segundo.

## 2. Padrões reaproveitados do workspace

| Padrão | Origem |
| --- | --- |
| `common` + `shared` + `targets/<mc>/<loader>`, um wrapper por versão, tasks `check-*`, `build-*`, `verify-*`, `checkAll`, `buildAll` | `sophisticated-backpack-is-addon` |
| Dados canônicos na 1.21.1, convertidos no build da 1.20.1 | `sophisticated-backpack-is-addon` |
| Verificação do JAR reobfuscado, com fixtures quebradas de propósito | `sophisticated-backpack-is-addon` |
| Dois loaders na mesma versão, com `targets/1.20.1/src` comum aos dois | `amor-advanced-stands-shift-swap`, `vertical-trapdoors`, `hotbar-locker` |
| Fontes com Minecraft em `shared/src/main/java`, recompiladas em cada target | `amor-advanced-stands-shift-swap` |
| Interface de plataforma pequena, implementada por loader (`StandPlatform`) | `amor-advanced-stands-shift-swap` |
| Cenários de GameTest escritos uma vez para Forge e Fabric | `amor-advanced-stands-shift-swap`, `copycat-replace` |
| Create Fabric 6.0.8.1 com Loom, bibliotecas aninhadas e SHA-256 | `copycat-replace/fabric1201` |
| Config única para Forge e Fabric via Forge Config API Port | `copycat-replace/shared1201` |
| Matriz em `.github/mod-pipeline.json` e workflows do `mc-ci` | todos |

O Sophisticated Digital é a base. Ele tem um loader por versão, então a camada `targets/1.20.1/src` vem dos outros três projetos.

## 3. Estrutura

```text
create-horns/
├── build.gradle                    orquestrador: checkAll, buildAll, verify-*
├── settings.gradle                 include 'common'
├── gradle.properties               identidade e mod_version únicas
├── common/                         Java 17 + JOML, sem Minecraft, com JUnit
├── shared/
│   ├── src/main/java/              Minecraft + Create, igual nas duas versões
│   ├── src/main/resources/assets/  modelos, texturas, sons, traduções
│   └── src/test/                   utilitários e cenários reaproveitáveis
├── targets/
│   ├── 1.21.1/
│   │   ├── gradlew, settings.gradle, gradle.properties
│   │   └── neoforge/
│   │       ├── src/main/java/      NeoForge, Sable, Loconautics
│   │       ├── src/main/resources/ metadados e data/ canônico
│   │       ├── src/showcase/
│   │       └── src/test/           suíte JUnit atual
│   └── 1.20.1/
│       ├── gradlew, settings.gradle, gradle.properties
│       ├── src/main/java/          código 1.20.1 comum a Forge e Fabric
│       ├── src/gameTest/           cenários comuns a Forge e Fabric
│       ├── forge/
│       └── fabric/
├── generated/synth-horns/          continua fora do Git
├── runs/<mc>/<loader>-<perfil>/
└── tools/verify-jar.mjs
```

Cada classe tem uma só origem por target. `shared` não é um módulo compilado: cada target inclui a pasta como fonte.

### Regra para escolher a pasta

1. Não importa Minecraft: `common`.
2. Compila igual em 1.20.1 e 1.21.1: `shared`.
3. Muda com a versão do Minecraft: `targets/<mc>/src` na 1.20.1, ou `neoforge/src` na 1.21.1.
4. Usa API do loader: `targets/<mc>/<loader>`.

## 4. O que quebra na 1.20.1

Medição de 2026-12-23. O código atual foi compilado com `--release 17` contra Minecraft 1.20.1 (mapeamento Mojang) e Create Fabric 6.0.8.1, sem Sable e Loconautics.

| Grupo | Arquivos | Linhas | Destino |
| --- | ---: | ---: | --- |
| Sem Minecraft | 29 | 2.061 | `common` |
| Com Minecraft/Create, sem erro | 29 | 3.473 | `shared` |
| Com algum erro | 48 | 4.717 | separar API de lógica |

Mais da metade do código não precisa de cópia por versão. O plano anterior duplicava quase tudo que importava Minecraft. A medição só prova que compila: um tipo ausente pode esconder outros erros no mesmo arquivo, e comportamento se confirma com teste.

Dos arquivos sem Minecraft, só `DopplerModel` precisa mudar, porque `Math.clamp` é do Java 21. `HornClientState`, `EnvelopeProgress`, `HornRolloff` e `HornAnimators` passam para `common` se trocarem `Mth` por funções próprias.

### Ajustes que deixam a lógica em `shared`

| Área | 1.21.1 | 1.20.1 | Solução |
| --- | --- | --- | --- |
| `ResourceLocation` | `fromNamespaceAndPath` | construtor | um único ponto por versão |
| `HornBlock`, `LargeHornBlock` | `useItemOn` e `useWithoutItem` | `use` | classe base por versão chama a mesma lógica |
| Métodos de bloco | `protected` | `public` | declarar `public`, que compila nas duas |
| `playerWillDestroy` | devolve `BlockState` | `void` | classe base por versão |
| `SmartBlockEntity` e painéis | `read/write` com `HolderLookup.Provider` | sem o parâmetro | classe base por versão |
| Rede | `CustomPacketPayload` e `StreamCodec` | `FriendlyByteBuf` | ver seção 5 |
| `writeVec3` e `readVec3` | existem | não existem | gravar três `double` |
| `PoseStack.mulPose(Matrix4f)` | atualiza posição e normais | `mulPoseMatrix` só muda a posição | helper `HornMatrices.mul`, ver abaixo |
| Limite de renderização | no renderer | no block entity | `createRenderBoundingBox()` do Create, que existe nos três JARs |
| `tickRateManager` | existe | não existe | 20 na 1.20.1 |
| Aba criativa | `builder()` | muda por loader | registro por loader |
| Duração de uso do item | dois argumentos | um | classe base por versão |

**Normais das peças animadas.** Na 1.20.1, `mulPoseMatrix` não atualiza as normais, o que foi confirmado no bytecode. Trocar uma chamada pela outra compila, mas ilumina errado as peças que giram na mão e no renderer sem Flywheel. O helper multiplica também a matriz de normais.

### API do Create

As classes do Create e do Flywheel que o mod importa existem no 6.0.8 Forge e no 6.0.8.1 Fabric. As diferenças que afetam o código:

- `read/write` sem `HolderLookup.Provider`;
- `CustomRenderedItemModelRenderer`: no Fabric implementa `DynamicItemRenderer`, da Fabric API;
- `CustomRenderedItemModel`: no Fabric estende `ForwardingBakedModel`;
- `ControlsUtil.getControls()` devolve `Vector` em vez de `List`.

## 5. Contratos entre `shared` e os loaders

**`HornPlatform`** cobre o que o servidor precisa: mod carregado, envio a um jogador e envio a quem rastreia uma entidade. O envio ao servidor fica numa interface de cliente separada, para o servidor dedicado nunca carregar classes de cliente.

**Pacotes.** Os nove viram records neutros com `write(FriendlyByteBuf)` e `read(FriendlyByteBuf)`. A lógica de recebimento é a mesma. Só o transporte muda:

- NeoForge: envelope `CustomPacketPayload`;
- Forge: `SimpleChannel`;
- Fabric: `ServerPlayNetworking` e `ClientPlayNetworking`.

**Veículos opcionais.** `VehicleHornKeyHandler` chama `SableCompat` diretamente. Ele passa a consultar uma lista de `VehicleProvider`: Create sempre se registra, e o Sable só no target NeoForge e com o mod instalado. O Loconautics já se conecta por eventos e mixins próprios.

**Poses.** `BikeBellPose` e `BulbHornPose` misturam a pose com `EnumProxy`, `RenderHandEvent` e `PlayerInteractEvent`. A pose e o estado ficam em `shared`, e cada loader só chama os métodos.

**Configuração.** A tabela de raios e o leitor de overrides vão para `common`. A especificação tem duas versões: `ModConfigSpec` na 1.21.1 e `ForgeConfigSpec` na 1.20.1, comum a Forge e Fabric. Chaves e valores padrão não mudam.

## 6. Hooks por loader

| Função | NeoForge 1.21.1 | Forge 1.20.1 | Fabric 1.20.1 |
| --- | --- | --- | --- |
| Entrada | `@Mod` | `@Mod`, com cliente isolado | `ModInitializer` e `ClientModInitializer` |
| Registro | `DeferredRegister` | `DeferredRegister` | `Registry.register`, na mesma ordem |
| Ticks e fim do servidor | eventos `Post` | `TickEvent` com `Phase.END` | eventos de ciclo de vida da Fabric API |
| Tecla H | `RegisterKeyMappingsEvent` | igual | `KeyBindingHelper`, sem contexto de conflito |
| Tremor de câmera | `ComputeCameraAngles` | igual | `CameraSetupCallback` (Porting Lib) |
| Esconder a mão livre | `RenderHandEvent` | igual | `RenderHandCallback` (Porting Lib) |
| Quem segura o item em terceira pessoa | `RenderLivingEvent` | igual | `LivingEntityRenderEvents` (Porting Lib) |
| Transformação em primeira pessoa | `IClientItemExtensions` | igual, via `initializeClient` | mixin em `ItemInHandRenderer` |
| Pose dos braços | extensão de enum | `ArmPose.create` | mixin em `HumanoidModel` |
| Modelo do item na mão | `ModifyBakingResult` | igual | `ModelLoadingPlugin` e `BuiltinItemRendererRegistry` |
| Rolagem no painel de afinação | `MouseScrolled.Pre` | igual | `ScreenMouseEvents.allowMouseScroll` |
| Silenciar o clique do Create no painel | `PlaySoundEvent` | igual | `PlaySoundCallback` (Porting Lib) |
| `PulseLock` | `PlaySoundSourceEvent` | igual | mixin em `SoundEngine`, logo após o canal tocar |
| Campo `Channel.source` | access transformer | access transformer com nome SRG | access widener |

A Porting Lib já vem dentro do Create Fabric. Não vira dependência nova para o jogador.

**Pontos de maior risco no Fabric:** `PulseLock`, pose dos braços e transformação em primeira pessoa. Nenhum tem evento equivalente. O `PulseLock` precisa rodar na thread de som, depois que o clipe começou, então um gancho no fim de `SoundEngine.play` pode chegar cedo demais.

## 7. Recursos e dados

`assets/` é único. `data/` continua canônico em `targets/1.21.1/neoforge/src/main/resources`. A task `prepareSharedResources` da 1.20.1 gera uma cópia por loader:

| Regra | Forge 1.20.1 | Fabric 1.20.1 |
| --- | --- | --- |
| Pastas | `recipes`, `loot_tables`, `tags/blocks` | igual |
| Resultado de receita | `id` vira `item` | igual |
| Montagem mecânica | `accept_mirrored` vira `acceptMirrored` | igual |
| Montagem sequencial | `transitional_item` vira `transitionalItem`, e `id` vira `item` | igual |
| `c:plates/{iron,brass,copper}` | `forge:plates/*` | `c:{iron,brass,copper}_plates` |
| `c:nuggets/{iron,copper}` | `forge:nuggets/*` | `c:{iron,copper}_nuggets` |
| `c:ingots/zinc` | `forge:ingots/zinc` | `c:zinc_ingots` |
| `c:storage_blocks/{iron,brass}` | `forge:storage_blocks/*` | `c:{iron,brass}_blocks` |
| Wrench no código (`c:tools/wrench`) | `forge:tools/wrench` | `c:wrenches` |

Nomes e campos conferidos nos JARs do Create e da Porting Lib. As tags `forge:nuggets/iron` e `forge:storage_blocks/iron` são do próprio Forge. O build falha se sobrar uma tag sem regra.

Os sons sintetizados continuam gerados em `generated/synth-horns`. Todos os targets incluem a pasta quando ela existe.

### Arquivos com caminho fixo para atualizar

- `tools/audio/build_sounds.py`
- `tools/audio/synth/{press,blind-test,horn-clips}.mjs`
- `tools/media-kit/manifests/media-kit.json` (o `provenance.json` é regenerado)
- `blockbench/tools/horn_kit.py`
- `.agents/skills/create-horn-sfx`, `.agents/skills/create-horn-visuals`, `.agents/rules/testing-and-regression.md`
- `.vscode/tasks.json`, `AGENTS.md`

`HornDefinitions.java` é lido por scripts de áudio, então mudar de pasta quebra a geração se eles não mudarem junto.

## 8. Build

- **1.21.1:** ModDevGradle 2.0.144, como hoje, com os perfis `-PnoSable` e `-PnoLoconautics`.
- **Forge 1.20.1:** `net.neoforged.moddev.legacyforge` 2.0.144, como no Sophisticated Digital. Refmap, `MixinConfigs` no manifesto e JAR reobfuscado são obrigatórios.
- **Fabric 1.20.1:** Loom 1.9.2, com o transformador `NestedFabricMods` do `copycat-replace`.
- **Gradle 8.11.1** em todos. JDK 17 para 1.20.1 e JDK 21 para 1.21.1.
- **Create na CI:** `libs/*.jar` não vai para o Git. O build baixa a versão fixada do Modrinth (Forge `8amzvn9x`, Fabric `HAqwA6X1`) e confere o SHA-256.

**Combinação testada.** Nenhum projeto do workspace usava `legacyforge` com Create ou no mesmo build que o Loom. Um projeto temporário com os dois, no Gradle 8.11.1 e JDK 17, compilou o mesmo `SmartBlockEntity` contra o Create de cada loader e gerou os JARs remapeados. Nada foi executado no jogo. O teste deixou duas regras:

- No Forge, o Create precisa vir por coordenada Maven. O `legacyforge` recusa JAR solto em `modImplementation`. Ponder 1.0.91, Flywheel 1.0.5 e Registrate MC1.20-1.3.3 entram como `modCompileOnly`.
- No Fabric, sem o `NestedFabricMods` a compilação falha, porque o Loom descarta as bibliotecas aninhadas do Create.

**Nome dos JARs:** `horns-and-whistles-<versão>+<mc>-<loader>.jar`. Mantém o nome já publicado e usa o sufixo do Sophisticated Digital.

**Dependências declaradas:** `create` no Forge; `create`, `fabric-api` e `forgeconfigapiport` no Fabric. O JAR 1.20.1 não cita Sable, Aeronautics nem Loconautics, nem como opcionais.

### Verificação dos JARs

`tools/verify-jar.mjs` roda nos três e confere:

- versão, dependências e metadados expandidos;
- bytecode até Java 17 ou Java 21;
- as 15 buzinas, com sons, modelos, texturas, traduções, loot e as 12 receitas;
- mixins, refmap, access transformer ou access widener;
- ausência de testes, showcase, classes de outros mods e, na 1.20.1, das integrações da 1.21.1.

## 9. Testes

| Camada | Onde roda | Cobre |
| --- | --- | --- |
| JUnit em `common` | uma vez, Java 17 | animadores, Doppler, envelope, rolloff, overrides |
| JUnit da 1.21.1 | NeoForge, três perfis | a suíte atual, sem perder nenhum teste |
| GameTest em `targets/1.20.1/src/gameTest` | Forge e Fabric | blocos, redstone, NBT, rede, contraptions, trens, receitas |
| Verificação de JAR | três artefatos | empacotamento |
| Manual | três clientes e um servidor dedicado por target | som, imagem e poses |

O harness JUnit atual depende do `unitTest` do NeoForge. Por isso a 1.20.1 usa GameTest, como os outros projetos.

A [matriz de regressão](matriz-regressao.md) ganha uma coluna por target. Cada linha P0 precisa de teste automático ou de revisão manual registrada nos três. `SAB-*` e `LOC-*` ficam como "não se aplica" na 1.20.1.

## 10. Fases

Cada fase termina com os targets existentes passando.

### Fase 0: ponto de partida

- Fechar e integrar o trabalho aberto em `feat/new-horn-models`. A fase 1 move quase todos os arquivos, e mudanças paralelas gerariam conflito em massa.
- Rodar os três perfis e guardar a contagem de testes e a lista de conteúdo do JAR.

**Aceite:** árvore limpa, referência registrada.

### Fase 1: reorganização, só 1.21.1

- Criar `common`, `shared` e `targets/1.21.1/neoforge`, movendo com `git mv`.
- Atualizar scripts, skills e tarefas do VS Code.
- Criar o orquestrador e ajustar o `mod-pipeline.json` e a matriz de perfis do `ci.yml`.

**Aceite:** mesma contagem de testes nos três perfis e JAR com o mesmo conteúdo da fase 0, exceto o nome.

### Fase 2: separar API de lógica, só 1.21.1

- Aplicar os contratos da seção 5 e os ajustes da seção 4.
- Repetir a compilação de teste contra a 1.20.1 em `shared`.

**Aceite:** suíte 1.21.1 passando, formato dos pacotes preservado e `shared` sem erros na 1.20.1.

### Fase 3: base da 1.20.1

- Criar os builds Forge e Fabric, a conversão de recursos e as classes base da versão.
- Fazer protótipos dos três pontos de risco do Fabric antes de portar o resto.

**Aceite:** os dois loaders iniciam cliente e servidor com blocos registrados, e os três protótipos funcionam.

### Fase 4: Forge 1.20.1

- Portar servidor, rede e conteúdo; depois contraptions e trens; por último cliente, animações e áudio.

**Aceite:** GameTests e `verify-forge-1.20.1` passando. Pode ser lançado sem esperar o Fabric.

### Fase 5: Fabric 1.20.1

- Portar os mesmos blocos de trabalho, reutilizando `targets/1.20.1/src`.

**Aceite:** os mesmos cenários de GameTest do Forge e `verify-fabric-1.20.1` passando.

### Fase 6: validação e documentação

- Revisão manual por target, com e sem Flywheel: animação e iluminação das 15 buzinas, poses na mão, crossfade, Doppler e tremor.
- Multiplayer com servidor dedicado em cada target.
- README, changelog, página do projeto e `mod-docs` com a tabela de compatibilidade.

**Aceite:** linhas P0 da matriz fechadas nos três targets.

## 11. Riscos

| Risco | Como tratar |
| --- | --- |
| Hooks sem evento no Fabric | protótipo na fase 3, antes do porte |
| Iluminação errada nas peças animadas da 1.20.1 | helper de matriz e comparação visual lado a lado |
| Mixin que funciona em desenvolvimento e falha no JAR final | verificador com fixtures quebradas e teste do JAR em instância limpa |
| Classe de cliente carregada no servidor dedicado | manter o teste ASM `DIST-02` e iniciar servidor em cada target |
| Create Fabric parado na build 1744 | fixar a versão exata, como o `copycat-replace` |
| Mundo levado da 1.20.1 para a 1.21.1 | manter IDs, propriedades de bloco e chaves NBT iguais; a migração em si não é garantida |

## 12. Decisões

Adotadas neste plano:

1. Fabric só na 1.20.1.
2. GameTest na 1.20.1, em vez de refazer o harness JUnit.
3. Nome `horns-and-whistles-<versão>+<mc>-<loader>.jar`.
4. Forge antes do Fabric. É a versão mais pedida nos comentários e cria a base 1.20.1 que o Fabric reaproveita.

Em aberto:

- Lançar o Forge 1.20.1 assim que ficar pronto ou esperar o Fabric. O `mc-ci` permite publicar um target por vez.

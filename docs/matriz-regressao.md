# Matriz de regressão do Create Horns

**Suíte automatizada implementada (mod 0.3.2).** Três targets: NeoForge 1.21.1 com Create 6.0.10, Forge 1.20.1 com Create 6.0.8 e Fabric 1.20.1 com Create Fabric 6.0.8.1. Na 1.21.1, os cenários determinísticos rodam em JUnit 5 via `.\gradlew checkAll`; apenas as verificações perceptivas (`CLI-02` escuta, `VIS-02` captura in-game e `MAO-08` inspeção visual em primeira/terceira pessoa) permanecem como revisão manual complementar.

## Execução automatizada e perfis

```powershell
$env:GRADLE_USER_HOME = "$PWD\.gradle-create_horns"
.\gradlew :common:check check-neoforge-1.21.1  # Ferrovia (Create + Sable + Aeronautics + Loconautics)
.\gradlew check-neoforge-1.21.1-flight         # Voo (Create + Sable + Aeronautics)
.\gradlew check-neoforge-1.21.1-base           # Base (somente Create)
.\gradlew check-forge-1.20.1 check-fabric-1.20.1 # GameTests da 1.20.1
.\gradlew client-forge-1.20.1 client-fabric-1.20.1 # Cliente real da 1.20.1: abre uma janela, sem som
.\gradlew buildAll                             # Os três JARs, testados e inspecionados
```

A CI em `.github/workflows/ci.yml` executa em toda PR os perfis `base` e `flight`. O Ferrovia e os dois targets da 1.20.1 rodam no workflow compartilhado `mc-ci`, por `verify-<target>`, que também inspeciona o JAR com `tools/verify-jar.mjs`. O job `JAR inspector` roda `node --test tools/verify-jar.test.mjs`, que estraga cópias dos JARs da própria PR e confere que o inspetor recusa cada uma. O job `Client` joga os cenários de cliente da 1.20.1 em uma tela virtual. `PR checks` só passa se todos os outros passaram: é o único que a `main` precisa exigir.

### Cenários de cliente da 1.20.1

`ClientScenarios` abre o jogo de verdade em cada loader, cria um mundo plano e joga os cenários um após o outro. O OpenAL toca para um dispositivo nulo, então os clipes duram o tempo real sem som. O relatório e uma imagem de cada falha ficam em `targets/1.20.1/<loader>/build/test-results/clientTest/`.

| Cenário | O que quebra o teste |
|---|---|
| `cat_04_models_and_names` | Modelo, parte móvel ou textura ausente, item portátil sem o modelo próprio, nome ou tecla sem registro ou tradução |
| `vis_02_horns_with_flywheel`, `vis_02_horns_without_flywheel` | Uma das 15 buzinas não aparece ou não se move ao tocar, com o Flywheel ligado e desligado |
| `cli_02_every_horn_sounds` | Uma das 15 não toca ataque, loop e cauda nessa ordem, não termina, ou o clipe não passa pelo `PulseLock` |
| `vis_03_particles`, `vis_04_camera_shake` | Sem partículas ou tremor, ou a configuração não os desliga |
| `afi_02_tuning_screen` | Dica, abertura com a Wrench, clique, roda do mouse, estilo, valor salvo no servidor e reabertura |
| `mao_08_first_person`, `mao_08_third_person` | Portátil invisível, Bulb Horn que desce ao usar, item que não some da mão da campainha, braços fora da pose |
| `vei_01_key_on_a_contraption` | Buzina invisível na contraption, tecla sem efeito, som que não acompanha o movimento |
| `net_07_leaving_and_coming_back` | Som ou pose que sobra ao sair do mundo, buzina energizada que não volta ao reabrir |
| `multi_03_log_has_no_problem` | Aviso ou erro no log que cite o mod |

A contraption é conferida com o Flywheel ligado no Fabric e desligado no Forge: no ambiente de desenvolvimento, o Create não a desenha no Forge com ele ligado.

| Família / IDs | Classe de teste | Observação |
|---|---|---|
| `DIST-01`, `DIST-02`, `CAT-01` | `DistributionAndCatalogTest` | JAR de produção, pureza server/common via ASM, catálogo completo |
| `CAT-02` | `api/HornRegistryTest` | Registro isolado (`HornRegistry.Store`), congelamento e ID desconhecido |
| `CAT-03`, `CAT-04`, `CAT-05` | `ResourceAndRecipeIntegrityTest` | 15 receitas, blockstates/modelos/texturas/loot/lang EN+pt-BR e 1100 OGGs (25 notas por clipe) |
| `BL-01`..`BL-10`, `CAT-06` | `content/BlockAndPersistenceTest` | Blocos simples/duplos, Wrench, redstone, NBT e migração |
| `BL-11` | `content/HornHeadingTest` | Giro no chão e no teto: modelo, peças, formas, partículas e contraptions |
| `SOM-01`..`SOM-06` | `server/HornServiceLifecycleTest` | 15 buzinas em três notas, buzinas sem afinação, antispam, limpeza e dimensões |
| `SOM-07` | `SilentHornTest` | Buzinas sem clipe: fases, partículas e nenhum som |
| `SOM-08` | `client/sound/AirFlowTest` | Ar nos clipes de apitos e buzinas a vapor ou ar, em todas as notas |
| `CFG-01`, `CFG-02`, `FX-01`..`FX-03` | `server/ConfigAndWorldEffectsTest` | Escalas, overrides, bloqueios e raios de efeitos no mundo |
| `MAO-01`..`MAO-08` | `server/HandheldAndBulbHornTest` | Portáteis, Bulb dupla e ciclo/pose no cliente (+ revisão visual `MAO-08`) |
| `VEI-01`..`VEI-08`, `TRE-01`..`TRE-03` | `compat/VehicleAndTrainCompatTest` | Contraptions, trens Create, apito manual e chegada |
| `SAB-01`..`SAB-03` | `compat/SableCompatTest` | Subníveis Sable/Aeronautics (ignorado no perfil Base via assumption) |
| `LOC-01`..`LOC-04` | `LoconauticsCompatTest` | Mixins, consist, caldeira e chegada Loconautics (ignorado sem o mod) |
| `LOC-05`..`LOC-10` | `compat/LoconauticsPanelTest` | Botão, alavanca e interruptor do painel do Loconautics nas 15 buzinas, direto e por Redstone Link (ignorado sem o mod) |
| `NET-01`..`NET-06` | `server/NetworkAndObserverTest` | Ida e volta dos 9 pacotes, chaves `HornSource`, late-join e posição móvel |
| `NET-12` | `tuning/TunableHornTest`, `client/ClientAudioAndVisualTest`, `content/WindSirenTest` | Sinal de uma buzina distante |
| `NET-11` | `PacketFormatTest` | Bytes gravados dos 9 pacotes (`shared/src/test`), registro e tratadores completos |
| `CFG-03` | `config/ConfigFileTest` | Os dois arquivos TOML iguais aos gravados em `shared/src/test/resources` |
| `MULTI-01` | `common`: `SharedPurityTest` | `shared` e `common` sem loader, mod opcional ou classe de uma só versão do Minecraft |
| `MULTI-02` | 1.20.1: `SharedResourcesTest` e GameTest `CatalogScenarios` | As 15 receitas, loot tables e tags convertidas para cada loader, sem tag vazia |
| `BL`, `SOM`, `CFG`, `FX`, `AFI`, `NET`, `MAO`, `VEI` e `TRE` na 1.20.1 | GameTests `BlockScenarios`, `SoundScenarios`, `WorldScenarios` e `VehicleScenarios` | Os mesmos 36 cenários no Forge e no Fabric, em um servidor real. Cada nome começa pelos IDs que cobre |
| `CAT-04`, `VIS-02`..`VIS-04`, `CLI-02`, `AFI-02`, `MAO-08`, `VEI-01`, `NET-07` e `MULTI-03` no cliente da 1.20.1 | `gametest/client/ClientScenarios` | Os mesmos cenários no Forge e no Fabric, em um cliente real |
| `VIS-05` | `content/ScooterBeepPreviewBlockTest` | Grade, seleção e colisão da prévia da Scooter Horn |
| `VIS-06` | `prototype/WorkshopModelTest` | Integridade dos oito protótipos V1 da oficina, externos ao catálogo |
| `VIS-07`, `VIS-08` | `content/NewHornShapeTest` | Jericho Siren, Ocean Liner Whistle e British Twin Whistle: seleção, colisão, folgas, tremor dos sinos e retorno ao repouso |
| `VIS-09` | `client/anim/JerichoSirenAnimatorTest` | Hélice da Jericho no ritmo do som: tom medido nos clipes, 256 RPM, proporção no Expressivo, parada em meia-volta |
| `VENTO-01`, `VENTO-02` | `common`: `api/WindCurveTest`, `client/anim/JerichoSirenWindTest` | Jericho no modo Velocidade: curva de velocidade e giro livre |
| `VENTO-03`..`VENTO-06` | `content/WindSirenTest`, `client/tuning/TuningScreenTest` | Jericho no modo Velocidade: armar, tocar, blocos em volta, recarga e troca de modo, com um veículo simulado |
| `VIS-KLAXON` | `content/KlaxonHornPreviewBlockTest` | Folga do rotor, UVs, seleção e colisão da prévia da Classic Klaxon |
| `VIS-DUAL` | `content/CarDualHornPreviewBlockTest` | Encaixe móvel, malha, seleção e colisão da prévia da Dual Snail Horn |
| `VIS-BUGLE` | `content/BrassBuglePreviewBlockTest` | Abertura da espiral, comando e boca |
| `VIS-TRUCK` | `content/TruckAirhornPreviewBlockTest` | Profundidade das tampas, distribuidor e intervalo entre cornetas |
| `VIS-DIESEL` | `content/DieselTrainHornPreviewBlockTest` | Cinco bocas, coletor e espaço entre tubos |
| `VIS-STEAM` | `content/SteamChimeWhistlePreviewBlockTest` | Curso dos tubos, três alturas e alavanca |
| `VIS-TYFON` | `content/AirshipTyfonPreviewBlockTest` | Apoios, união e seleção das duas metades |
| `VIS-SUB` | `content/SubmarineKlaxonPreviewBlockTest` | Folga das venezianas, tampa e seleção da lanterna |
| `VIS-COMPARE` | `studio/ComparisonSiteTest` | Ordem, pares, orientações, apoios e reconstrução da bancada |
| `VIS-CLIPS` | `studio/ReleaseClipsTest` | Takes do roteiro 0.3.0 sem veículos: um comando para cada, duração, palco e alcance |
| `VIS-CLIPS` | `studio/SymphonyClipTest` | Quinta Sinfonia: afinação de cada buzina, melodia, duração e lugar no salão |
| `VIS-CLIPS` | `studio/MovementClipTest` | Primeiro movimento inteiro: afinação, notas sem sobreposição, lugares, gestos do maestro e planos da câmera |
| `VIS-CLIPS` | `studio/PreludeTest` | Prelúdio: gestos e caminho do maestro, câmera e tela de afinação com as mesmas notas nos mesmos ticks |
| `VIS-CLIPS` | `studio/AudienceTest` | Plateia: fileiras em níveis, lotação mínima e proporção de villagers, mobs pacíficos e hostis |
| `VIS-TANK` | `studio/WaterTankBuilderTest` | Tanque de vidro de 10 × 10 × 10, interior de água-fonte e reconstrução confinada ao volume |
| `NET-07`, `CLI-01`..`CLI-05`, `VIS-01`..`VIS-04` | `client/ClientAudioAndVisualTest` | Áudio, abafamento, culling, animadores, partículas e shake (+ revisão `CLI-02`/`VIS-02`) |
| `CLI-08`, `CLI-09` | `client/sound/PulseLockTest`, `client/ClientAudioAndVisualTest` | Clipes alinhados no pulso, medidos na mixagem real do OpenAL (dispositivo loopback); clipe seguinte lido antes da hora e sem buraco quando os ticks atrasam |
| `EST-01`, `EST-02` | `StabilityAndStressTest` | 100 ciclos sem vazamento e estabilidade sob jitter/perda de soltura |
| `AFI-01` | `tuning/TunableHornTest`, `studio/TuningSiteTest` | Afinação das 15 buzinas: ajustes nas duas metades, valor salvo e sincronizado, duração por estilo, redstone e pressão; bancada `/showcase tuning` |
| `AFI-02` | `client/tuning/TuningScreenTest` | Tela de afinação: alvo de cada nota, arraste, chips de estilo, roda do mouse, pacotes enviados, fechamento, abertura com a Wrench nas duas metades e dica ao mirar |
| `AFI-03` | `tuning/TunableHornTest` | Wrench sem efeito no servidor, cópia pelo Clipboard e valores fora do limite |
| `PRO-01`..`PRO-10` | `prototype/TuningBellTest` | Sinos de teste da afinação (`targets/1.21.1/neoforge/src/showcase`, fora do JAR): notas, acordes, painéis, persistência, toque, traduções, redstone, pressão e clipes sintetizados |

## Como usar

As três últimas colunas de cada tabela dizem como o cenário está coberto em cada target:

- **T**: teste automático naquele target (JUnit, GameTest, cenário de cliente ou `verify-jar`). Com outra letra ao lado, o teste cobre só parte do cenário.
- **C**: o código é o mesmo arquivo de `common` ou `shared` que a 1.21.1 testa. Na 1.20.1 ele compila, mas não tem teste próprio.
- **R**: conferido no jogo, com capturas do cliente.
- **P**: falta conferir à mão naquele target.
- **—**: não se aplica.

**Falta conferir na 1.20.1, nos dois loaders:** ouvir ataque, loop e cauda nas notas extremas, o crossfade, o Doppler e o abafado do Submarine; arrastar, copiar e colar na tela de afinação; um jogador canhoto; e um trem com vários vagões.

Cada ID descreve uma família de testes. Registrar por execução o ID, perfil, buzina, nota, entrada, tick, resultado esperado e observado. Para falhas de sincronização, guardar também a sequência de pacotes por jogador e a fase de cada fonte. Usar um mundo descartável por cenário de persistência.

- **P0** protege inicialização, perda de estado, duplicação, sons presos e interações básicas. Implementar primeiro.
- **P1** cobre regras específicas, combinações e compatibilidade. Executar antes de uma versão pública.
- **P2** cobre qualidade perceptiva, estabilidade prolongada e situações raras.
- **JAR** inspeciona o artefato distribuído. **Lógica** usa relógio controlado e eventos observáveis. **Mundo** exige registros e um mundo do loader. **Cliente** exige o cliente real. **MP** usa servidor dedicado com dois clientes independentes. **Revisão** exige escuta ou inspeção visual até haver referência aprovada.

`.\gradlew :common:dopplerBenchmark` mede o tempo do cálculo do Doppler por tick. Só relata: tempo de relógio varia demais para reprovar um build.

| Perfil | Ambiente futuro | O que comparar |
|---|---|---|
| Base | Create, sem Sable, Aeronautics ou Loconautics | Inicialização dos dois lados, conteúdo completo, veículos Create e ausência de dependências opcionais obrigatórias |
| Voo | Base + Sable 2.0.5 e Aeronautics 1.3.2 | Repetir os casos críticos da base e acrescentar subníveis móveis |
| Ferrovia | Voo + Loconautics 0.1.4BETA em desenvolvimento | Repetir controle e chegada do Create e acrescentar os casos LOC |
| Migração | Mundo salvo com a versão publicada anterior e dependências equivalentes | Reabrir cópia, comparar IDs, notas, energia e estruturas antes e depois de outro salvamento |

Para a primeira rodada, cruzar todas as notas com o ciclo de som em lógica. Em mundo, passar pelas 15 buzinas na nota padrão. Para MP e cliente, usar ao menos Bike Bell, Bulb Horn, Scooter, Diesel, Ship e Submarine, expandindo para os dois multiblocos e todos os modelos nos casos visuais. Evitar multiplicar todas as dimensões da matriz quando o comportamento é compartilhado.

## Referência independente do catálogo

Valores extraídos de `HornDefinitions`. Comparar com uma referência revisada ao alterar o balanceamento. As 15 são afináveis: 25 notas (0 a 24, padrão 12), 4 acordes e estilo de toque. As colunas Índice e Pitch por nota são as notas das versões até 0.3.0-beta.2, que `savedNote` converte ao abrir um mundo antigo, com índice começando em zero. Tempos em ticks na nota padrão. Para os dois portáteis, a dupla representa duração e intervalo de repetição sob energia. Para os demais, a tripla representa ataque, sustentação mínima e cauda.

| ID | Tier | Alcance | Volume | Índice | Pitch por nota | Tempos | Receita |
|---|---|---:|---:|---:|---|---|---|
| bike_bell | 1 | 24 | 0,40 | 1 | 0,89 / 1 / 1,12 | 19 / 9 | Bancada sem forma |
| bulb_horn | 1 | 28 | 0,425 | 1 | 0,84 / 1 / 1,19 | 10 / 10 | Bancada |
| scooter_beep | 1 | 32 | 0,425 | 1 | 0,89 / 1 / 1,12 | 6 / 6 / 8 | Bancada |
| klaxon_horn | 2 | 64 | 0,54 | 1 | 0,89 / 1 / 1,12 | 7 / 8 / 14 | Bancada |
| car_dual_horn | 2 | 72 | 0,552 | 1 | 0,89 / 1 / 1,12 / 1,26 | 5 / 8 / 8 | Bancada |
| brass_bugle | 2 | 80 | 0,57 | 1 | 0,84 / 1 / 1,19 / 1,33 | 10 / 8 / 15 | Bancada |
| truck_airhorn | 3 | 160 | 0,71 | 2 | 0,79 / 0,89 / 1 / 1,12 | 8 / 10 / 19 | Sequenciada |
| diesel_train_horn | 3 | 200 | 0,71 | 2 | 0,79 / 0,89 / 1 / 1,12 / 1,26 | 9 / 12 / 31 | Mecânica |
| steam_chime_whistle | 3 | 192 | 0,71 | 2 | 0,75 / 0,89 / 1 / 1,19 | 14 / 12 / 45 | Mecânica |
| ship_foghorn | 4 | 384 | 1 | 1 | 0,84 / 1 / 1,19 | 16 / 24 / 39 | Mecânica |
| airship_tyfon | 4 | 448 | 1 | 1 | 0,84 / 1 / 1,19 | 9 / 24 / 53 | Mecânica |
| submarine_klaxon | 4 | 320 | 1 | 1 | 0,84 / 1 / 1,19 | 10 / 16 / 25 | Sequenciada |
| jericho_siren | 4 | 448 | 1 | 1 | 0,84 / 1 / 1,19 | 40 / 10 / 55 | Mecânica |
| ocean_liner_whistle | 3 | 192 | 0,71 | 1 | 0,84 / 1 / 1,19 | 22 / 20 / 29 | Mecânica |
| british_whistle | 3 | 192 | 0,71 | 1 | 0,84 / 1 / 1,19 | 16 / 12 / 13 | Mecânica |

## Distribuição, registros e recursos

| ID | Prioridade · ambiente | Cenário e critério de aceite | 1.21.1 | Forge 1.20.1 | Fabric 1.20.1 |
|---|---|---|---|---|---|
| DIST-01 | P0 · JAR | Abrir o JAR de produção. Conferir metadados expandidos, versão, dependências, extensão de enum e classes referenciadas. Excluir showcase, testes e cópias dos mods externos. | T | T | T |
| DIST-02 | P0 · Mundo + Cliente | Iniciar cliente e dedicado em cada perfil. Entrar no mundo, recarregar dados e recursos, sair e reabrir. Sem falha de registro, classe opcional ausente ou classe exclusiva do cliente no dedicado. | T | T R | T R |
| CAT-01 | P0 · Mundo | Conferir as 15 definições da tabela, bloco, item, entidade de bloco, aba criativa e suporte ao apito. Todas funcionam como apito de trem. Nenhum bloco de prévia fica registrado. Os dois itens intermediários devem existir com IDs distintos. | T | T | T |
| CAT-02 | P1 · Lógica | Em registro isolado, tentar ID duplicado e registro após congelamento. Ambos falham sem substituir a definição anterior. Consulta desconhecida não inicia som. | T | C | C |
| CAT-03 | P0 · JAR + Mundo | Validar os 15 caminhos de receita, um por buzina e sem desenho mecânico repetido, ingredientes, padrões e saída. Fabricar um exemplar por tipo. Nas duas sequenciadas, acompanhar intermediário, operações, repetições e produto final. | T | T | T |
| CAT-04 | P1 · JAR | Resolver estados, modelos de bloco e item, pais, texturas, peças móveis e loot. Validar chaves EN/pt-BR de nomes, notas, legendas, atalhos e dicas, com parâmetros compatíveis. Conferir nas UVs laterais do atlas o tom mais claro do latão em uma peça visível de cada horn ajustada (Bulb, Classic, Bugle, Truck, as cinco bocas da Train, Steam, Tyfon e Submarine), o reflexo da Bugle já na campana, e o cobre mais escuro que o latão na cinta e na garganta das duas saídas da Tyfon. No inventário, Multi-Tone Steam, Dual Truck (também a incompleta), Ocean Liner, British Twin e Bike Bell apontam para cima. | T | T | T |
| CAT-05 | P0 · JAR + Cliente | Para cada uma das 15 buzinas, conferir os clipes das 25 notas, incluindo as variantes abafadas do Submarine. Cruzar sounds.json, legenda, caminho com capitalização exata e OGG decodificável. Os 44 eventos registrados sem nota tocam a nota do meio. Não sobra clipe sem uso nem recurso `new_` no JAR. | T | T | T |
| CAT-06 | P1 · Mundo | Reabrir um mundo de antes da afinação, com `Note` de 0 a 4, água e energia salvas. Cada nota antiga vira a mais próxima da escala, em nota única e estilo Normal. Conferir os dois controladores grandes e ausência de itens perdidos ou substituídos. | T | T | T |

## Blocos, afinação e redstone

| ID | Prioridade · ambiente | Cenário e critério de aceite | 1.21.1 | Forge 1.20.1 | Fabric 1.20.1 |
|---|---|---|---|---|---|
| BL-01 | P0 · Mundo | Colocar cada modelo simples nas seis faces, seco e na água. Conferir boca, colisão, seleção, estado do fluido e remoção. | T | T | T |
| BL-02 | P0 · Mundo | Colocar Ship e Airship nas quatro direções horizontais. Frente obstruída, fora do limite ou sem espaço deve impedir colocação parcial e consumo indevido. | T | T | T |
| BL-03 | P0 · Mundo | Acionar, afinar e energizar por cada metade. Ambas apontam ao mesmo controlador. Quebrar qualquer metade no survival remove o par e devolve um item. No criativo, nenhum drop. | T | T | T |
| BL-04 | P0 · Mundo | Bloco recém-colocado no tick 100. Clicar de mão vazia, interromper o som, repetir após 3 e 4 ticks. Esperar início, bloqueio e novo início. Repetir com item comum, cooldown zero e segundo bloco independente. Ver risco R1. | T | T | T |
| BL-05 | P0 · Mundo | Em buzina sem afinação (só por addon), usar Wrench até completar a volta. Conferir nota padrão, avanço modular, prévia sem efeitos e texto dos óculos. Shift + Wrench desmonta sem tocar prévia. | T | C | C |
| BL-06 | P1 · Mundo | Em buzina sem afinação, usar a Wrench durante toque curto e durante som sustentado. O curto é substituído pela prévia. O sustentado permanece ativo e a próxima ativação usa a nota salva. | T | C | C |
| BL-07 | P0 · Mundo | Aplicar sinal por 1, 4, 5 e 6 ticks no Scooter. Abaixo de 5 completa o ciclo curto. A partir de 5, soltar durante ataque leva à cauda sem sustentação mínima. Repetir atualizações idênticas sem reiniciar. | T | T | T |
| BL-08 | P0 · Mundo | Alimentar ambas as metades e desligar uma por vez. Só a retirada do último sinal libera o som. Verificar quebra durante sustentação e ausência de fonte órfã. | T | T | T |
| BL-09 | P0 · Mundo | Salvar, descarregar e recarregar com e sem energia. Conferir Tuning e Powered, retomada única no controlador e silêncio após desligar. Afinação ausente ou desconhecida usa a padrão. | T | T | T |
| BL-10 | P1 · MP | Afinar por um cliente e observar óculos e nota no segundo após entrada tardia e recarga de chunk. O segundo jogador deve ouvir o mesmo pitch na próxima ativação. | T | C | C |
| BL-11 | P0 · Mundo + Cliente | Colocar cada modelo simples no chão e no teto olhando para as quatro direções. O topo do modelo fica voltado para o jogador no chão e para longe dele no teto. Modelo, peças móveis, seleção, colisão e partículas giram juntos, também em contraptions que param giradas. Nas paredes nada muda, e horns já colocadas ficam como estavam. | T | T C | T C |
| AFI-01 | P0 · Lógica + Cliente | Nas 15 buzinas, a escolha de nota, acorde e estilo (sem estilo nas de toque único) persiste ao salvar, sincroniza e acompanha contraptions. Todo toque dura o mesmo em qualquer nota. Curto toca uma vez por sinal, Normal segura e Expressivo segue a força do sinal; sem sinal (prévia ou clique), sobe uma vez de 0 a 15 em 30 ticks e solta no 15. Usar `/showcase tuning`, com as 15 e uma Analog Lever em cada. | T | T | T |
| AFI-02 | P0 · Cliente | Mirar uma buzina com a Wrench mostra a afinação e "Clique para editar", sem nada desenhado sobre o modelo. Um clique em qualquer face ou metade abre a tela, sem tocar a buzina. Clicar ou arrastar nas tracks toca cada nota e salva a última. A roda move uma nota, ou uma oitava com Shift, e leva o cursor do mouse junto. O chip do estilo ativo fica verde. Trocar de estilo, de modo ou do papel do sinal não toca a buzina; o botão ▶ toca. Bike Bell e Bulb Horn não têm chips. ✓, Esc e a tecla do inventário fecham. Quebrar a buzina fecha a tela. Conferir em inglês e português, com a maior escala de interface que a janela aceita. | T | T R | T R |
| AFI-03 | P1 · Mundo | Copiar com o Clipboard a afinação de uma buzina para outra. O estilo só vai para as que têm estilo. | T | T | T |

## Ciclo do servidor e efeitos

| ID | Prioridade · ambiente | Cenário e critério de aceite | 1.21.1 | Forge 1.20.1 | Fabric 1.20.1 |
|---|---|---|---|---|---|
| SOM-01 | P0 · Lógica | Para as 15 buzinas na nota mais grave, na do meio e na mais aguda, e para buzinas sem afinação em cada nota, observar o tick anterior e o tick de cada transição. Toque único termina em repouso. Os demais passam por ataque, sustentação, cauda e repouso. A nota não muda a duração; sem afinação, arredondar duração do clipe dividida pelo pitch. Sustentação mínima permanece fixa. | T | T | T |
| SOM-02 | P0 · Lógica | Segurar além da duração mínima. Liberar durante ataque e durante sustentação. Conferir uma única cauda. Novo toque durante cauda reinicia o ataque sem perder ouvintes. | T | T | T |
| SOM-03 | P1 · Lógica | Repetir clique durante ataque e sustentação curta. Ataque não reinicia, novo clique na sustentação renova o mínimo e entrada contínua assume o controle. | T | T | T |
| SOM-04 | P0 · Lógica | Manter Bike e Bulb energizadas por três repetições. Conferir intervalos por pitch, interrupção das repetições ao soltar e término do último clipe. | T | T | T |
| SOM-05 | P0 · Lógica | Ativar oito colossais próximas. A nona a 128 blocos é recusada e a 129 é aceita. Excluir a própria fonte e caudas da contagem. Conferir prévia, bypass e outra dimensão. | T | T | T |
| SOM-06 | P0 · Mundo | Comparar mesma posição em duas dimensões. Remover fonte, matar entidade, parar servidor e reabrir. Limpar apenas a fonte afetada durante o jogo e todas no encerramento. | T | T | T |
| SOM-07 | P0 · Lógica | Acionar uma buzina declarada muda (nenhuma do catálogo é, então o teste cria uma). As fases, a animação e as partículas seguem os tempos, sem evento de áudio, reação de entidades ou troca do apito de trem. Várias mudas não tiram o canal de uma buzina com som. | T | C | C |
| SOM-08 | P1 · Lógica + Revisão | Nas 25 notas do Multi-Tom, Transatlântico, Britânico, Caminhão e Ferroviária, o ar entre os tons fica acima de −13 dB e o chiado acima de 1,4 kHz fica acima de −16 dB, em relação aos tons. O Tyfon e o Foghorn ficam fora até decisão. No cliente real, comparar de ouvido com o Multi-Tom. | T | C | C |
| CFG-01 | P1 · Lógica | Combinar alcance e volume globais, por tier e por ID. A substituição individual precede o multiplicador global. Testar ID curto, qualificado, valor inválido e recarga sem cache antigo. | T | T | T |
| CFG-02 | P0 · Mundo | Desabilitar por tier e por ID. Conferir clique, prévia, redstone, tecla e bypass. Nenhum inicia áudio ou efeitos. Reabilitar e tentar novamente. | T | T | T |
| CFG-03 | P1 · Lógica | Gerar os arquivos de configuração de cliente e servidor. Caminhos, comentários, faixas e padrões iguais aos gravados, para que ninguém perca ajustes ao atualizar. | T | C | C |
| FX-01 | P1 · Mundo | Em cada raio abaixo, posicionar alvos dentro, na borda e fora, inclusive na diagonal. Observar ação correspondente e ausência de reação fora da esfera. | T | T | T |
| FX-02 | P1 · Mundo | Comparar animal livre, domesticado, sentado, na guia e com passageiro. Domesticados e sentados são ignorados. Guia ou passageiro impedem fuga. Usar terreno com rota de fuga viável. | T | T | T |
| FX-03 | P1 · Mundo | Comparar prévia, clique e sustentação por 59, 60 e 61 ticks. Prévia não afeta entidades. Validar repetição sob energia, opção de acordar jogadores desligada e substituição de raio por ID. | T | T | T |

| Tier | Olhar | Fugir | Acordar aldeão | Acordar jogador |
|---|---:|---:|---:|---:|
| 1 | 6 | 0 | 0 | 0 |
| 2 | 12 | 8 | 6 | 0 |
| 3 | 24 | 16 | 16 | 12 |
| 4 | 48 | 32 | 32 | 24 |

## Itens de mão e Bulb Horn

| ID | Prioridade · ambiente | Cenário e critério de aceite | 1.21.1 | Forge 1.20.1 | Fabric 1.20.1 |
|---|---|---|---|---|---|
| MAO-01 | P0 · Mundo | Bike e Bulb no ar tocam sem consumir o item. Contra superfície válida colocam o bloco. Repetir andando e montado. O som acompanha o jogador. | T | T | T |
| MAO-02 | P1 · Mundo | Segurar o uso da Bike Bell repete o toque no intervalo do ciclo. Soltar interrompe a repetição. Recusa por configuração não consome cooldown. Testar mão secundária e troca de item. | T | T | T |
| MAO-03 | P0 · Lógica | Bulb em uma mão, pressionar em 0 e renovar a cada 4 ticks. Esperar batidas em 0, 12 e 24. Soltar interrompe a próxima repetição. Repetir só na secundária. | T | T | T |
| MAO-04 | P0 · MP | Duas Bulb, toque no tick 0 e soltura no 1. Principal em 0 e secundária em 6, sem terceiro toque. Com uso contínuo, principal em 0/12/24 e secundária em 6/18/30. Verificar áudio, mão, pose e intervalo em ambos os clientes. | T | T | T |
| MAO-05 | P0 · Lógica | Repetir com cooldown 10 e 16. Dupla usa intervalo máximo entre 6 e cooldown, ciclo de dois intervalos. Individual usa máximo entre 12 e cooldown. Cliques próximos não aceleram o relógio. | T | T | T |
| MAO-06 | P0 · MP | Retirar a secundária antes da segunda batida, trocar a principal, morrer, virar espectador ou parar de renovar por mais de 6 ticks. Não criar batida de uma mão ausente nem manter repetição presa. | T | T | T |
| MAO-07 | P0 · MP | Recusar a primeira batida por configuração. Não enviar pose nem agendar segunda batida. Reabilitar e testar primeiro toque válido. Dois jogadores não compartilham relógio. | T | T | T |
| MAO-08 | P1 · Cliente + Revisão | Canhoto e destro, primeira e terceira pessoa, andando e parado. Em uso contínuo ou cliques próximos, braço permanece erguido, cada aperto completa e a mão volta ao repouso após parar. Verificar também no observador. | T | T R P | T R P |

## Veículos e trens

| ID | Prioridade · ambiente | Cenário e critério de aceite | 1.21.1 | Forge 1.20.1 | Fabric 1.20.1 |
|---|---|---|---|---|---|
| VEI-01 | P0 · MP | Controlador usa H em contraption e trem com vários vagões. Cada controlador de buzina toca uma vez. Outro veículo fica silencioso. Conferir tecla remapeada e liberação ao perder controle. | T | T | T |
| VEI-02 | P0 · MP | Tentar iniciar com entidade inexistente, veículo alheio, passageiro sem controle e controlador a 127 e 128 blocos da entidade Create. Só controle válido abaixo de 128 autoriza essa via. | T | T | T |
| VEI-03 | P0 · Lógica | Renovar a cada 5 ticks, duplicar pressionamento e perder soltura. Aos 20 ticks desde a última renovação ainda há sessão, aos 21 expira. Revalidar ocupação a cada 10. Desconexão e troca de dimensão encerram a sessão. | T | T | T |
| VEI-04 | P0 · Mundo | Combinar H, apito, redstone e dois jogadores autorizados. Permutar ordem de soltura, incluindo redstone primeiro. Cada fonte inicia uma vez e sustenta até o último responsável sair. No estilo Curto, segurar a tecla toca uma vez só. | T | T | T |
| VEI-05 | P0 · Mundo | Em movimento, alternar alavanca, contato, bloco e tocha de redstone adjacentes. Conferir direção de saída e ambas as metades. Fonte que depende de rede indisponível não deve travar a estrutura. | T | T | T |
| VEI-06 | P1 · Mundo | Montar uma buzina afinada, clicar e usar Wrench em movimento, desmontar e montar novamente. Persistir a nota no controlador, sem fonte duplicada. Shift + Wrench não altera afinação em movimento. | T | T | T |
| VEI-07 | P0 · MP | Girar, mover, desmontar e remover veículo durante sustentação. Comparar posição mundial com a boca do modelo, som e partículas. Ausência temporária de rastreamento no cliente não deve deslocar o som para a origem do mundo. | T | T | T |
| VEI-08 | P1 · Mundo + Cliente | Tocar em contraption e trem com ouvinte embarcado e fora. Embarcado em qualquer vagão do mesmo trem ouve a nota pura. Outro trem não conta como o mesmo veículo. | T | C | C |
| TRE-01 | P0 · MP | Sprint nos Train Controls aciona apenas buzinas elegíveis do trem dirigido. Rejeitar UUID inválido ou de outro trem. Repetir com apito Create instalado e H simultâneo. | T | T | T |
| TRE-02 | P0 · Mundo | Iniciar navegação a 99, 100 e 101 blocos. Observar a flag de anúncio do Create e passagem por 60. Só uma transição armada para desarmada perto do destino gera fila. Testar cancelamento distante e múltiplos vagões observando o mesmo evento. | T | T | T |
| TRE-03 | P1 · Mundo | Usar trem reto com buzinas separadas por 3 blocos. Conferir disparos defasados em 6 ticks e ordem invertida na marcha a ré. Repetir viagem e parar servidor com fila pendente. | T | T | T |
| SAB-01 | P0 · MP | Sentar em subnível com duas buzinas e outro veículo ao lado. H alcança apenas controladores carregados do veículo ocupado. Sair do assento, trocar de veículo ou remover subnível libera a sessão. | T | — | — |
| SAB-02 | P0 · Mundo + Cliente | Transladar e rotacionar subnível. Resolver posição, orientação e efeitos no mundo, mantendo a identidade da fonte do início à parada. Comparar com bloco comum fora do plot. | T | — | — |
| SAB-03 | P1 · Mundo + Cliente | Projetar a posição anterior do subnível e reconhecer quem está sentado ou em pé nele, sem Doppler para essa pessoa. | T | — | — |
| VENTO-01 | P1 · Lógica | Jericho no modo Velocidade: silêncio abaixo de 15 blocos/s, 15 níveis em partes iguais até 35, e 1 bloco/s de folga ao cair de nível. | T | — | — |
| VENTO-02 | P1 · Lógica + Cliente | A hélice acompanha a velocidade mesmo desarmada, até 256 RPM em 35 blocos/s, e perde giro aos poucos. | T | — | — |
| VENTO-03 | P1 · Mundo | O sinal só desarma ou, com o botão invertido, só arma. A velocidade conta ao longo do eixo da sirene, inclinado com o veículo. Clique, tecla de veículo, apito e contraption do Create não a tocam. | T | — | — |
| VENTO-04 | P1 · Mundo | Blocos colados à hélice ou à frente dela não impedem o toque. | T | — | — |
| VENTO-05 | P1 · Mundo | Continua armada após recarregar, não salva o vento do momento e não fica tocando depois de descarregada. | T | — | — |
| VENTO-06 | P1 · Mundo + Cliente | Só a Jericho tem os modos Redstone e Velocidade na tela, e só onde há veículos de blocos. O padrão é Redstone. Trocar de modo não deixa som preso e preserva o tipo de toque e o papel do sinal. O botão do papel do sinal só aparece em Velocidade. Sem o Sable, uma sirene salva em Velocidade toca pelo redstone. No cliente real, conferir as tooltips dos dois modos em inglês e português. | T | — | — |

### Loconautics em desenvolvimento

Antes de implementar, cruzar LOC-01 a LOC-04 com `LoconauticsCompatTest`, em desenvolvimento paralelo. O arquivo já contempla aplicação de Mixins, renovação e soltura, expiração com outro controle ativo e chegada. Reaproveitar essas verificações e identificar o que ainda precisa de mundo ou multiplayer.

| ID | Prioridade · ambiente | Cenário e critério provisório | 1.21.1 | Forge 1.20.1 | Fabric 1.20.1 |
|---|---|---|---|---|---|
| LOC-01 | P0 · Mundo | Sem Loconautics, carregar sem erro de Mixin. Com ele, preservar apito Create escolhido. Sem apito nativo, selecionar buzina elegível mais próxima em coordenadas mundiais da composição conectada. | T | — | — |
| LOC-02 | P0 · MP | Acionar o controle em composição com veículos conectados e um desacoplado. Incluir cada controlador conectado uma vez, sem duplicar a origem. Soltar, desacoplar, remover e perder renovação sem som preso. | T | — | — |
| LOC-03 | P1 · Mundo | Colocar buzinas energizadas e desligadas junto à caldeira e à fornalha. Somente as energizadas entram no conjunto, sem duplicação por múltiplas faces. Soltar controle preserva redstone ativa. | T | — | — |
| LOC-04 | P1 · Mundo | Chegada com modelo duplo, fonte já sustentada e bloco descarregado. Tocar uma vez pelo controlador disponível, sem reiniciar som mantido ou carregar região à força. | T | — | — |
| LOC-05 | P0 · Lógica | Toda buzina do catálogo está na tag `create_horns:horns`, que o data map `loconautics:redstone_target` aponta como alvo analógico, de 0 a 15. Uma buzina nova fora da tag falha aqui e no `verify-jar.mjs`. | T | — | — |
| LOC-06 | P0 · Mundo | Agachar e clicar com o botão em cada buzina, e em cada metade das de dois blocos, vincula em vez de colocar. No painel, toca ao apertar e para quando o botão solta. | T | — | — |
| LOC-07 | P0 · Mundo | O mesmo com a alavanca. A buzina recebe a mesma força, acompanha cada mudança e para em 0. | T | — | — |
| LOC-08 | P0 · Mundo | O mesmo com o interruptor. Sustenta até ser desligado. | T | — | — |
| LOC-09 | P1 · Mundo | Os três módulos com frequência, e um Redstone Link receptor encostado na buzina. | T | — | — |
| LOC-10 | P1 · Mundo | Tirar o módulo ou descarregar o painel solta a buzina. Quebrar a buzina deixa o módulo sem vínculo. | T | — | — |

## Rede e observadores

| ID | Prioridade · ambiente | Cenário e critério de aceite | 1.21.1 | Forge 1.20.1 | Fabric 1.20.1 |
|---|---|---|---|---|---|
| NET-01 | P0 · Lógica | Codificar e decodificar HornStart, HornPhase, HornPosition, HornStop, BulbHonk, BulbRelease, BikeBellGesture, VehicleHorn e TrainWhistle. Conferir IDs, sentido, campos e consumo completo do buffer. Usar coordenadas negativas, UUID opcional e velocidade fracionária com tolerância de float. | T | T | T |
| NET-02 | P0 · Lógica | Comparar bloco, entidade, fonte fixa, mãos e dois veículos de mesma posição local. As mãos usam chaves diferentes, mas resolvem a mesma posição do jogador. Alterar posição mutável original não altera chave registrada. | T | T | T |
| NET-03 | P0 · MP | Scooter no tick 0, ouvinte a 49 blocos. Entrar a 48 no tick 8, sair a 49 no 12. Esperar sincronização em sustentação com 2 ticks decorridos e uma parada. Entre 32 e 48 há rastreamento com ganho zero. | T | T | T |
| NET-04 | P0 · MP | Entrar durante ataque, sustentação, cauda e toque único. Ataque tardio entra no loop, cauda não inicia voz e toque único só admite entrada até 6 ticks decorridos. Alinhar início à verificação periódica de 4 ticks. | T | T | T |
| NET-05 | P1 · MP | Fonte móvel sem rastreamento local. Deslocar 4 blocos em 4 ticks e validar velocidade de 1 bloco/tick. Verificar deslocamentos abaixo de 0,05, extrapolação e retorno à resolução local. | T | C | C |
| NET-06 | P0 · MP | Um ouvinte sai, troca de dimensão e reconecta durante loop. O outro ouvinte continua normalmente. Ao reentrar, receber apenas a fase atual e limpar vozes antigas. | T | T | T |
| NET-07 | P1 · Cliente | Receber fase, posição ou parada sem início conhecido, parada duplicada e novo início sobre a mesma fonte. Não criar voz fantasma nem deixar duas sustentações simultâneas. | T | T C | T C |
| NET-08 | P0 · MP | Fonte fora do alcance do cliente anda e para. O som para no mesmo lugar. Sem novas atualizações, a extrapolação termina em 10 ticks. | T | T | T |
| NET-12 | P1 · MP | Mudar o sinal de uma buzina Expressiva, ou a velocidade da Jericho, com o ouvinte longe demais para ter o bloco. Volume e tom acompanham sem recomeçar o som, e quem entra no alcance recebe o sinal atual. Os outros tipos de toque não mandam nada. | T | — | — |
| NET-09 | P1 · Lógica | Fonte muito lenta informa a velocidade real, medida entre amostras consecutivas. | T | C | C |
| NET-10 | P1 · Lógica | 300 fontes móveis geram no máximo 2 pacotes de posição por ouvinte a cada 4 ticks, com inícios defasados. | T | C | C |
| NET-11 | P0 · Lógica | Comparar os bytes de cada pacote com os gravados na versão 3 do protocolo. Todo pacote registrado tem amostra, e todo pacote para o cliente tem tratador. | T | T | T |
| MULTI-01 | P0 · Lógica | Procurar em `shared` e `common` nomes de loader, de mod que só existe em um target ou de classe de uma só versão. Nada pode aparecer. | T | T | T |
| MULTI-02 | P0 · Mundo | Na 1.20.1, em cada loader, montar cada receita com os ingredientes que ela pede. Todas dão a sua buzina, e nenhuma pede uma tag vazia. | — | T | T |
| MULTI-03 | P0 · Cliente | Abrir o cliente, jogar os cenários e fechar. Nenhum aviso ou erro do log cita o mod. | — | T | T |

## Áudio, animação e estabilidade

| ID | Prioridade · ambiente | Cenário e critério de aceite | 1.21.1 | Forge 1.20.1 | Fabric 1.20.1 |
|---|---|---|---|---|---|
| CLI-01 | P0 · Lógica | Por alcance, medir ganho em 0, 1, ponto intermediário, limite e além. Até 1, ganho integral antes do teto. Depois, queda monotônica até zero. Conferir alcance mínimo, volume mestre zero e teto padrão de 0,85. | T | C | C |
| CLI-01b | P0 · Lógica | Medir ganho de 0,5 a 16 blocos. Colossais em volume integral até 8 blocos e pelo menos 35% acima de qualquer outro tier. Reduzir `gainHardCap` ainda reduz as colossais; as demais mantêm o teto de 0,85. | T | C | C |
| CLI-02 | P0 · Cliente + Revisão | Escutar ataque, loop prolongado, cauda e novo ataque nas notas extremas. Conferir transição de 3 ticks sem estalo, buraco ou clipe preso. Em portáteis, a cauda anterior pode terminar sem cortar o novo toque. | T | T C P | T C P |
| CLI-03 | P1 · Cliente | Cruzar bloco seco ou alagado com câmera seca ou submersa. Somente fonte alagada e câmera seca usam variante abafada no Submarine ou ganho ×0,45 nos demais simples. Comparar entrada e saída da água durante loop. Ver R2. | T | C | C |
| CLI-04 | P1 · Cliente | Criar 23, 24 e 25 fontes sustentadas com distâncias distintas. As 24 mais próximas permanecem audíveis. Mover a câmera e reduzir quantidade para conferir recuperação. Repetir com limite 1. | T | C | C |
| CLI-05 | P1 · Cliente | Provocar falha de início do loop em ambiente isolado. Verificar nova tentativa após 20 ticks e encerramento após parada. Sair do mundo com vozes e caudas ativas deve silenciar ambas. | T | C | C |
| CLI-06 | P0 · Cliente | Acima do limite, a voz não ocupa canal, segue as fases e volta sem começar clipe pelo meio. Soltar em silêncio não toca cauda. | T | C | C |
| CLI-07 | P1 · Cliente | Duas fontes quase à mesma distância no limite não trocam de canal a cada tick. | T | C | C |
| CLI-08 | P0 · Lógica + Revisão | Em buzina com `pulse`, soltar em instantes variados. O nível no cruzamento varia menos de 0,5 dB, tanto do início para o loop quanto do loop para a cauda. Sem o alinhamento, a mesma medida passa de 3 dB. No cliente real, escutar toques rápidos seguidos, inclusive em movimento. | T | C P | C P |
| CLI-09 | P0 · Lógica + Revisão | Ao começar o ataque, os clipes de loop e cauda de cada voz já são lidos. Com os ticks 8% atrasados, a Jericho não perde mais de 2 dB entre início e loop, e em toda buzina o clipe de início dura pelo menos 0,3 s além da troca. No cliente real, escutar o primeiro toque de cada nota depois de abrir o jogo. | T | C P | C P |
| DOP-01 | P0 · Lógica | A 28 blocos/s, cerca de +1,47 semitom aproximando e −1,36 afastando. Movimento conjunto é neutro. Pitch final sempre entre 0,5 e 2. | T | C | C |
| DOP-02 | P0 · Lógica | Passagem rente sem salto nem repique. Teleporte segura o fator por 2 ticks e depois relaxa. | T | C | C |
| DOP-03 | P0 · Lógica | 100 vozes por 1000 ticks sem alocar memória. | T | C | C |
| DOP-04, DOP-05 | P0 · Cliente + Revisão | Nas 15 buzinas, mover a fonte e depois o ouvinte. Pitch certo desde o primeiro instante e volta à nota ao parar. | T | C P | C P |
| DOP-06 | P0 · Cliente | Passageiro e movimento em formação ouvem a nota pura, mesmo com a câmera interpolada por frame. | T | C | C |
| DOP-07, DOP-08 | P0 · Cliente | Teleporte, troca de câmera, veículo recriado e troca entre posição local e do servidor não geram pico. | T | C | C |
| DOP-09 | P1 · Cliente | Pausa congela o fator, `/tick rate` o escala e a config muda sem salto. | T | C | C |
| DOP-10 | P1 · Cliente | Transições seguem o áudio tocado, sem buraco com pitch alto nem corte com pitch baixo. | T | C | C |
| DOP-11, DOP-12 | P0 · MP | Os mesmos pacotes soam mais agudos à frente, mais graves atrás e normais a bordo. Portátil muda para os outros, nunca para quem segura. | T | C | C |
| DOP-13 | P0 · Cliente | Sem buzina tocando, nenhuma leitura de câmera, ouvinte ou fonte. | T | C | C |
| DOP-14, DOP-15 | P0 · Cliente + Revisão | A bordo de um sublevel do Sable a 20 blocos/s ou mais, com a buzina de frente e o veículo andando de lado, e com a buzina de lado (90° da câmera), o som é contínuo nos dois ouvidos. A buzina fica parada em relação ao ouvinte em todo frame, inclusive no que vem logo depois de um tick. Fonte parada não é movida. No cliente real, escutar em pé e sentado. | T | C P | C P |
| VIS-01 | P1 · Lógica | Instanciar animador de cada ID. Conferir peças, hierarquia, matrizes finitas, reação à fase, reinício na mesma fase e retorno ao repouso. Interpolar em 0, 0,5 e 1. | T | C | C |
| VIS-02 | P1 · Cliente + Revisão | Capturar os 15 modelos em inventário, bloco, estrutura móvel e, quando aplicável, na mão. Comparar Flywheel e renderização alternativa. Conferir pivôs, partes emissivas, encaixe das metades, orientação e ausência de peças duplicadas. | T | T R | T R |
| VIS-03 | P1 · Cliente | Conferir partículas na boca durante rotação, movimento, água e redução de densidade até zero. Verificar recarga de recursos e retorno de região descarregada sem animação congelada. | T | T R | T R |
| VIS-04 | P1 · Cliente | Tremor só no tier 4, menos na Jericho. Com envelope cheio, força relativa 1, 0,25 e 0 a 0, 5 e 10 blocos. Múltiplas fontes usam o máximo. Desligar, zerar intensidade ou pausar elimina o efeito. | T | T C | T C |
| VIS-05 | P1 · Lógica + Cliente | Scooter Horn mantém as duas fendas visíveis e o disco ligado à bobina durante o ataque. Comparar seleção com a malha em repouso e colisão em caixa única nas seis direções. Mirar no vão sob o disco deve alcançar o fundo. | T | C | C |
| VIS-06 | P1 · Oficina | Verificar o atlas PNG embutido, os limites dos cubos antes das rotações de grupo, as seis faces com UVs válidos e a associação única de cada cubo a um grupo nas oito V1. Revisar a silhueta e os movimentos no comparador e nas fichas individuais. | T | — | — |
| VIS-07 | P1 · Lógica + Cliente | A hélice da Jericho sai até meio bloco do próprio bloco, e o rotor gira com folga até os postes da janela. Mirar nas pás ou nos quadrantes vazios alcança o fundo nas seis direções. O contorno nunca inclui a parte que gira. | T | C | C |
| VIS-08 | P1 · Lógica + Cliente | Seleção dos dois apitos igual à malha, com os vãos entre campânulas livres. A alavanca não toca a base, não passa do batente e volta ao repouso. Os sinos tremem sem salto, presos às hastes, e acompanham ataque, cauda e pressão. O vapor não esconde as campânulas. | T | C | C |
| VIS-09 | P1 · Lógica + Cliente | A velocidade da hélice da Jericho segue o tom medido nos clipes de início e fim, com erro de até 3%. O pico é 256 RPM em todas as notas e estilos, e 256 × sinal / 15 no Expressivo. Ela para junto com o som, em meia-volta, sem recuar, saltar nem trocar os pixels do eixo, inclusive após corte brusco, toque rápido e novo toque. No cliente real, mudar o sinal na alavanca analógica e, ao parar, olhar o eixo. | T | C | C |
| VIS-KLAXON | P1 · Lógica + Cliente | Classic Klaxon tem quatro pás de 6,5 px de diâmetro na janela de 2,5 px. Conferir folga em todo o giro, UVs e malha do item. Nas seis orientações, mirar na boca, no motor, no colar e na placa, liberar o vão sob o cone e preservar a colisão. Comparar o giro, a junta e o pulso durante o toque. | T | C | C |
| VIS-DUAL | P1 · Lógica + Cliente | Dual Snail Horn mantém os dois braços no eixo durante o toque. Nas seis orientações, conferir malha do item e seleção em repouso, acertar os aros, fundos e suporte e liberar os vãos acima do relé e sob a aguda. Manter a colisão em caixa única. Comparar o encaixe por baixo e a alternância dos jatos no cliente. | T | C | C |
| VIS-BUGLE | P1 · Lógica + Cliente | Coiled Brass Bugle deixa passar a mira lateral em Y 7, Z 9 e mantém selecionáveis as duas curvas, o comando e a boca. Acompanhar o giro e a volta da válvula pelo lado direito. | T | C | C |
| VIS-TRUCK | P1 · Lógica + Cliente | Dual Truck Air Horn responde nas tampas em Z 0 e 3 e no distribuidor em Z 12. Mirar entre tubos por cima. Conferir as dobradiças e a ligação das raízes durante a abertura defasada e o retorno. | T | C | C |
| VIS-DIESEL | P1 · Lógica + Cliente | 5-Chime Train Horn preserva três saídas à frente e duas atrás. Conferir a profundidade do coletor entre os tubos, o vão superior e o apoio no recuo. | T | C | C |
| VIS-STEAM | P1 · Lógica + Cliente | Multi-Tone Steam Whistle mantém os tubos ligados à cuba durante a elevação. Mirar nas três tampas e no punho. Verificar a alavanca e o alívio sob o vapor. | T | C | C |
| VIS-TYFON | P1 · Lógica + Cliente | Airship Tyfon mantém os dois ressonadores assentados e o intervalo central aberto até o tanque. Conferir dianteira e traseira nas quatro direções, a junta no recuo, o manômetro e a descarga. | T | C | C |
| VIS-SUB | P1 · Lógica + Cliente | Submarine Klaxon abre as venezianas sem atravessar a grade. Conferir o apoio da tampa nos quatro postes, a visibilidade da lâmpada girando e o vazio lateral acima da carcaça. | T | C | C |
| VIS-BELL | P1 · Lógica + Cliente | Bike Bell mantém a seleção igual à malha em repouso nas seis orientações e a colisão em caixa única. Segurar o uso ergue as duas mãos e repete a puxada. | T | C | C |
| VIS-SHIP | P1 · Lógica + Cliente | Cargo Ship Foghorn tem contorno próprio em cada metade nas quatro direções. Mirar no aro, na base e na ponta do pistão na frente e na cinta, no cilindro e no escape atrás. Manter a colisão. | T | C | C |
| VIS-COMPARE | P1 · Lógica + Cliente | Executar `/showcase compare` duas vezes. Conferir as 15 horns em cada fileira, na ordem do catálogo. Parede voltada ao sul e bancada para cima, com Ship e Airship horizontais sobre as duas prateleiras. | T | — | — |
| VIS-CLIPS | P1 · Lógica + Cliente | Executar `/showcase release` com as cenas 4, 5, 6, 9, 10 e 11 na 1.21.1 e 7 na 1.20.1. Cada take roda sozinho do início ao fim e devolve posição, inventário e opções do jogador. Na 1.21.1, o jogador e o maestro usam a skin do showcase (`studio/ShowcaseSkinTest`) e o nome é `Radaeli`. Na cena 11, o falso começo, a afinação e a volta ao púlpito são contínuos, e as buzinas só aparecem na órbita (`studio/PreludeTest`). Depois do último acorde, a câmera desce da parede de buzinas até os olhos do maestro, que vira, guarda as batutas e faz uma mesura (`studio/FinaleTest`). Com `-Pfilm`, o relógio do jogo só anda por quadro durante o filme, e com `-Plive` um quadro atrasado traz os ticks dos que perdeu (`studio/FrameClockTest`) ([showcase-clips.md](showcase-clips.md)). | T | T | T |
| VIS-TANK | P1 · Lógica + Cliente | Executar `/showcase water_tank` e conferir as seis faces de vidro e o interior preenchido. Remover um vidro e um bloco de água e executar novamente para restaurar o tanque. | T | — | — |
| EST-01 | P2 · MP | Repetir 100 ciclos de montar, tocar, abandonar e desmontar. Após as caudas, conferir ausência de fontes, sessões, sons, poses e filas pendentes. Comparar memória e tempo por tick com o início. | T | C | C |
| EST-02 | P2 · MP + Revisão | Repetir Bulb dupla e veículo sob latência, variação de TPS e perda de foco. Registrar tempos em ticks e tempo real. Detectar batidas duplicadas, braço preso e divergência persistente entre clientes. | T | C | C |
| EST-03 | P0 · Lógica + Cliente + MP | 100 buzinas no mesmo tick, em 1 e em 10 veículos, com vários ouvintes: até 48 canais, um pacote de posição por ouvinte a cada 4 ticks e nada restante no fim. No cliente real, capturar spark em idle, com 1 e com 100, movendo a buzina e movendo o jogador, com o efeito ligado e desligado. | T | C | C |

## Riscos e decisões resolvidas

- **R1 — Primeiro clique (Resolvido).** `HornBlockEntity.click` tratava `lastClickTick = Long.MIN_VALUE` por subtração direta causando estouro em `long`, e gravava o timestamp mesmo quando recusado. Corrigido com guarda explícita `lastClickTick != Long.MIN_VALUE` e registro de cooldown apenas quando `HornsApi.start` retorna `true` (`BL-04`).
- **R2 — Água em movimento (Resolvido).** `HornVoice.isSubmergedToDryListener` e `HornParticles.submarineKlaxon` agora consultam `PositionResolver.isSubmerged`, garantindo paridade entre blocos fixos, contraptions e subníveis Sable (`CLI-03`, `VIS-03`).
- **R3 — Limite zero (Resolvido).** `tier4MaxConcurrent = 0` passa a significar **ilimitado** em `HornService.tooManyColossal` (`if (max <= 0) return false;`), coberto explicitamente para `0`, `1` e `2` em `SOM-05`.
- **R4 — Ambiente (Resolvido).** `build.gradle` anexa `byte-buddy-agent` via `-javaagent` (eliminando erros de pipe no sandbox Windows), isola `-PnoSable`, injeta `create_horns.modJar` e falha o build se `result.testCount == 0`.
- **R5 — Evidência (Resolvido).** Cada ID da matriz está mapeado para asserções determinísticas em `common/src/test/java/` com isolamento de estado em `@AfterEach`. Revisões perceptivas (`CLI-02`, `VIS-02`, `MAO-08`) permanecem complementares via `showcase`/capturas.
- **R6 — Redstone e tecla (Resolvido).** `HornBlockEntity.updateRedstone` agora verifica `!VehicleHornHolds.isHeld(server, source)` antes de liberar o som, evitando que o desligamento da redstone corte uma buzina ainda segurada pela tecla de veículo (`VehicleAndTrainCompatTest.vei04PlacedRedstoneAndVehicleKey`).

## Ordem proposta

1. Viabilizar o executor e o relatório. Proteger catálogo, JAR, primeiro clique, ciclos por nota e Bulb dupla.
2. Exercitar mundo real, multiblocos, persistência, limites, sessões e Create.
3. Repetir os fluxos críticos em dedicado com dois clientes e nos perfis opcionais.
4. Consolidar referências audiovisuais e rodadas prolongadas. Promover para a CI os casos determinísticos conforme estabilizarem.

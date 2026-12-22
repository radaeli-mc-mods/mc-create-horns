# Integração com trens e veículos (Fase 3)

Notas técnicas de como o Create 6.0.10 toca o Steam Whistle nos trens e de como o Create: Horns & Whistles reproduz os mesmos eventos (PRD, decisão 6 e §4.1/§4.4). Tudo foi conferido no jar `create-1.21.1-6.0.10.jar` decompilado.

## 1. Como o Create toca o apito no trem

### 1.1. Apito manual (maquinista)

| Peça | O que faz |
| :-- | :-- |
| `TrainHUD.tick()` (cliente) | Enquanto o jogador usa os controles de um vagão (`ControlsHandler.getContraption()` é uma `CarriageContraptionEntity`), lê a **tecla de correr** (`options.keySprint`) via `ControlsUtil.isActuallyPressed`. |
| | Segurando: chama `train.determineHonk(level)` e, **só se o trem tiver um Steam Whistle** (`train.lowHonk != null`), envia `HonkPacket.Serverbound(train, true)`. Repete a cada **5 ticks** (`honkPacketCooldown`). |
| | Ao soltar: envia `HonkPacket.Serverbound(train, false)` uma vez. |
| `HonkPacket.Serverbound.handle` (servidor) | Dá a conquista `TRAIN_WHISTLE`, reenvia `HonkPacket.Clientbound(train, isHonk)` para **todos** os clientes e emite `GameEvent.RESONATE_15`. Não valida quem mandou além de o trem existir. |
| `HonkPacket.Clientbound.handle` (cliente) | `isHonk`: `train.honkTicks = honkTicks == 0 ? 20 : 13`. Soltar: `honkTicks = honkTicks > 5 ? 6 : 0`. |
| `CarriageSounds.tick` (cliente) | Enquanto `honkTicks > 0`, decrementa e toca o loop `whistle_train_manual(_low)` com fade-in/out; em `honkTicks == 5` toca o fim (`..._end`). O tom vem do primeiro apito do trem (`ArrivalSoundQueue.getFirstWhistle`). |

Resumo: segurar = pacote de manutenção a cada 5 ticks; sem pacote por ~20 ticks o som morre sozinho; soltar = fim em ~6 ticks. O campo `Train.honk` existe mas não é usado em lugar nenhum.

### 1.2. Apito automático (trens com agenda)

Não existe "apito de partida". O único evento automático é o **anúncio de chegada**:

1. `Navigation.startNavigation`: se a distância até o destino for **> 100 blocos**, marca `navigation.announceArrival = true`.
2. `CarriageContraptionEntity.tickContraption` (servidor): quando `announceArrival` está ligado, `|distanceToDestination| < 60` e esta entidade é o vagão da frente (o último se `speed < 0`), zera `announceArrival` e começa a tocar a `ArrivalSoundQueue`.
3. A `ArrivalSoundQueue` é montada na montagem do trem com **sinos, note blocks e Steam Whistles** (`ArrivalSoundQueue.isPlayable`, lista fixa). Ela percorre o trem de ponta a ponta avançando **1 posição de bloco a cada 2 ticks** e toca, para cada apito, um `whistle_train(_low)` curto via `level.playSound` no servidor.

## 2. Como as buzinas reproduzem isso

Por padrão, todas as buzinas nascem com `supportsTrainWhistle = true` (opt-out via `noTrainWhistle()`) e entram no apito do trem. Código em `compat/create/TrainHornEvents.java` e `client/VehicleHornKeys.java`.

### 2.1. Manual

- **Mesma entrada e mesmo ritmo:** o cliente repete a lógica do `TrainHUD`: tecla de correr nos controles de um vagão → `TrainWhistlePayload(trainId, true)` no aperto e a cada 5 ticks; `false` ao soltar. Diferente do Create, não exige um Steam Whistle no trem (o `HonkPacket` do Create nem é enviado quando o trem não tem um, e o mod não usa mixins para interceptá-lo).
- **Servidor:** valida que o jogador é o `controllingPlayer` de algum vagão daquele trem e segura (`HELD`) todas as buzinas de apito do trem enquanto o maquinista segura. Soltar faz o `end`; um toque com menos de 5 ticks toca o ciclo curto até o fim (mesma regra do pulso de redstone).
- **Tolerância:** sem pacote de manutenção por **20 ticks** (o mesmo `honkTicks = 20` do Create), sair dos controles ou deslogar solta a buzina.
- Se o trem também tiver Steam Whistles, os dois tocam juntos, cada um com o seu som.

### 2.2. Automático

- Cada `HornMovementBehaviour` num vagão chama `TrainHornEvents.observe` uma vez por tick por trem e guarda o valor anterior de `announceArrival`.
- A transição `true → false` com `|distanceToDestination| < 60` é exatamente o momento em que o Create começa a fila de chegada. Nesse tick cada buzina de apito do trem recebe um toque curto (`CLICK`), em ordem a partir do vagão da frente, com atraso de **2 ticks por bloco** de distância, imitando a fila do Create.

## 3. Outras entradas em veículos

| Entrada | Onde | Comportamento |
| :-- | :-- | :-- |
| Redstone dentro da contraption | `content/contraption/HornMovementBehaviour` + `ContraptionRedstone` | Contraptions não têm rede de redstone. Valem os blocos cujo sinal depende só do próprio estado e que o Create mantém atualizados: alavanca (clicável em movimento), Redstone Contact, bloco de redstone, tocha. Sinal contínuo = `HELD`; pulso < 5 ticks = ciclo curto. |
| Clique na buzina em movimento | `HornMovingInteraction` | Toque curto; com a Wrench (sem agachar) troca a nota salva na contraption. |
| Tecla de veículo (`H`) | `client/VehicleHornKeys` + `compat/VehicleHornKeyHandler` | Nos controles de um trem/contraption: todas as buzinas do trem inteiro (ou da contraption). Sentado num assento de Sublevel (Sable/Aeronautics): todas as buzinas do sublevel. O servidor valida o assento a cada 10 ticks. |

Várias entradas podem segurar a mesma buzina ao mesmo tempo (`compat/VehicleHornHolds`): ela só solta quando a última solta.

## 4. Posição das buzinas em movimento

| Tipo de fonte (`HornSource.kind`) | Identidade | Resolução |
| :-- | :-- | :-- |
| `create_horns:carriage` | id do trem + índice do vagão + posição local | `Create.RAILWAYS.sided(level)` → entidade do vagão → `toGlobalVector`. O id do trem é estável mesmo quando a entidade do vagão é recriada. |
| `create_horns:contraption` | id/UUID da entidade + posição local | `toGlobalVector` da `AbstractContraptionEntity`. |
| `create_horns:sable_block` | posição no plot | `SubLevel.logicalPose().transformPosition` (só carregado com Sable). |

Todos marcam `syncsPosition()`: enquanto a buzina toca, o servidor manda `HornPositionsPayload` a cada 4 ticks, com posição e velocidade por tick das buzinas que se moveram ou mudaram de velocidade. É um pacote por ouvinte (dividido acima de 256 buzinas), agrupado por veículo. Uma buzina que para recebe uma última atualização. O cliente só usa isso quando não consegue resolver sozinho (vagão fora do alcance de entidades, sublevel não carregado) e extrapola com a velocidade entre os pacotes, por no máximo 10 ticks.

### Efeito Doppler

É calculado só no cliente, uma vez por tick, e apenas para vozes com canal de áudio (`client/sound/doppler`). O servidor não participa. O pitch da nota é multiplicado por um fator em `HornSoundInstance`; o Doppler do OpenAL não é usado, porque o Sable altera seus valores globais.

Um resolver de fonte móvel deve implementar também:

- `previousPosition`: posição um tick atrás, para a buzina já começar com o pitch certo;
- `sharesVehicle`: se o ouvinte está no mesmo veículo, caso em que a nota não muda.

O ouvinte é a posição por tick da entidade da câmera. A posição da câmera é interpolada por frame e criaria um efeito falso para passageiros.

A animação continua lendo o `HornClientState` do block entity renderizado: na contraption é `Contraption.getBlockEntityClientSide(localPos)`; no sublevel é o próprio block entity do plot.

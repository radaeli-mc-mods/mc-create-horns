# Matriz de regressão do Create Horns

Referência da camada P0 em 0.2.0, Minecraft 1.21.1, NeoForge 21.1.236, Java 21 e Create 6.0.10. A matriz descreve o comportamento esperado. A tabela de cobertura distingue a verificação automatizada das etapas que ainda exigem jogo real.

## Executar a camada P0

A tarefa `test` inicia o ambiente de testes do NeoForge com os registros do mod e inspeciona o JAR de produção. A CI executa Base e Voo em jobs próprios e Ferrovia pelo fluxo compartilhado. Para repetir os três perfis localmente, execute na raiz com Java 21. No Linux, conceda permissão de execução ao wrapper com `chmod +x gradlew` se necessário.

| Perfil | Windows | Linux |
|---|---|---|
| Base | `.\gradlew.bat test -PnoSable` | `./gradlew test -PnoSable` |
| Voo | `.\gradlew.bat test -PnoLoconautics` | `./gradlew test -PnoLoconautics` |
| Ferrovia (padrão da CI) | `.\gradlew.bat build` | `./gradlew build` |

Cada execução substitui o relatório em `build/reports/tests/test/index.html` e os XML em `build/test-results/test`. Os perfis restringem os mods carregados durante a execução. A compilação ainda requer as dependências opcionais. Os testes específicos de Sable e Loconautics só entram quando o perfil inclui o respectivo mod.

### Cobertura automatizada por família

As classes ficam em [src/test/java/com/radaeli/create_horns](../src/test/java/com/radaeli/create_horns). O relógio de `HornFixture` avança os ticks do serviço real em um nível simulado. O envio de pacotes é interceptado antes do transporte. A suíte não inicia clientes gráficos nem um servidor dedicado.

| IDs P0 | Classe | Evidência automatizada | Validação restante |
|---|---|---|---|
| DIST-01, DIST-02, CAT-01 | DistributionTest, CatalogTest | Conteúdo do JAR, metadados, carregamento do perfil, registros, definições e itens | Inicialização dos dois lados, recargas e aba criativa na tela |
| CAT-03, CAT-05 | DistributionTest | Leitura das receitas pelo codec do jogo, saídas, sequências, loot, eventos, legendas e decodificação dos 35 OGG | Fabricação completa e reprodução após recarga |
| BL-01, BL-02, BL-03, BL-08 | BlockTest | Estados por direção e fluido, formas, obstrução, borda, criação e remoção das metades, controlador compartilhado e sinal combinado | Colocação com inventário, drops em survival e criativo e atualizações reais de vizinhos |
| BL-04, BL-05, BL-07, BL-09 | BlockTest | Primeiro clique, cooldown, volta de notas, prévia, pulsos, serialização e retomada de energia | Interação com outros itens, óculos, desmontagem e recarga física do chunk |
| SOM-01, SOM-02, SOM-04, SOM-05, SOM-06, CFG-02 | CycleTest, HandheldTest, VehicleTest | 42 ciclos por nota, repetição, liberação, limite colossal, isolamento por dimensão, fontes removidas, desligamento e bloqueio por configuração | Aplicação das configurações em um servidor real |
| MAO-01, MAO-03 a MAO-07 | HandheldTest | Uso dos itens, mãos, tempo, rejeição, duas fontes, observador, remoção e cancelamento | Montaria, postura e sincronização percebida em dois clientes |
| VEI-01 a VEI-05, VEI-07 | VehicleTest, ContraptionRedstoneTest | Controle, validade e expiração de sessão, sobreposição de entradas, sinais capturados, transformação e remoção | Tecla remapeada, montagem e desmontagem, rotação e partículas em movimento |
| TRE-01, TRE-02 | VehicleTest | Apito em dois vagões, autoridade, transição da flag de chegada e fila sem duplicação | Trajeto real para validar quando o Create arma e consome a flag |
| SAB-01, SAB-02 | SableTest | Assento, busca em chunk, posição e normal projetadas, remoção do subnível | Física, troca de veículo e isolamento entre subníveis reais |
| LOC-01, LOC-02 | LoconauticsCompatTest | Aplicação dos Mixins, seleção, composição conectada, renovação e expiração | Apito nativo presente e desacoplamento durante controle |
| NET-01 a NET-04, NET-06 | NetworkTest | Registro e codecs dos oito pacotes, identidade, alcance, sincronização tardia e retorno de ouvinte | Transporte real, reconexão e troca de dimensão dos clientes |
| CLI-01, CLI-02 | CatalogTest, VoiceTest | Atenuação, teto, sequência de clipes, potência durante a transição e término com gerenciador de som simulado | Escuta de estalos, notas extremas e sobreposição de portáteis |

## Como usar

Cada ID descreve uma família de testes. Registrar por execução o ID, perfil, buzina, nota, entrada, tick, resultado esperado e observado. Para falhas de sincronização, guardar também a sequência de pacotes por jogador e a fase de cada fonte. Usar um mundo descartável por cenário de persistência.

- **P0** protege inicialização, perda de estado, duplicação, sons presos e interações básicas. Implementar primeiro.
- **P1** cobre regras específicas, combinações e compatibilidade. Executar antes de uma versão pública.
- **P2** cobre qualidade perceptiva, estabilidade prolongada e situações raras.
- **JAR** inspeciona o artefato distribuído. **Lógica** usa relógio controlado e eventos observáveis. **Mundo** exige registros e mundo NeoForge. **Cliente** exige o cliente real. **MP** usa servidor dedicado com dois clientes independentes. **Revisão** exige escuta ou inspeção visual até haver referência aprovada.

| Perfil | Ambiente | O que comparar |
|---|---|---|
| Base | Create, sem Sable, Aeronautics ou Loconautics | Inicialização dos dois lados, conteúdo completo, veículos Create e ausência de dependências opcionais obrigatórias |
| Voo | Base + Sable 2.0.5 e Aeronautics 1.3.2 | Repetir os casos críticos da base e acrescentar subníveis móveis |
| Ferrovia | Voo + Loconautics 0.1.4BETA | Repetir controle e chegada do Create e acrescentar os casos LOC |
| Migração | Mundo salvo com a versão publicada anterior e dependências equivalentes | Reabrir cópia, comparar IDs, notas, energia e estruturas antes e depois de outro salvamento |

Para a primeira rodada, cruzar todas as notas com o ciclo de som em lógica. Em mundo, passar pelas 12 buzinas na nota padrão. Para MP e cliente, usar ao menos Bike Bell, Bulb Horn, Scooter, Diesel, Ship e Submarine, expandindo para os dois multiblocos e todos os modelos nos casos visuais. Evitar multiplicar todas as dimensões da matriz quando o comportamento é compartilhado.

## Referência independente do catálogo

Valores extraídos de `HornDefinitions`. Comparar com uma referência revisada ao alterar o balanceamento. As notas estão em ordem, com índice padrão começando em zero. Tempos em ticks na nota padrão. Para os dois portáteis, a dupla representa duração e intervalo de repetição sob energia. Para os demais, a tripla representa ataque, sustentação mínima e cauda.

| ID | Tier | Alcance | Volume | Índice | Pitch por nota | Tempos | Receita |
|---|---|---:|---:|---:|---|---|---|
| bike_bell | 1 | 24 | 0,80 | 1 | 0,89 / 1 / 1,12 | 19 / 9 | Bancada sem forma |
| bulb_horn | 1 | 28 | 0,85 | 1 | 0,84 / 1 / 1,19 | 10 / 10 | Bancada |
| scooter_beep | 1 | 32 | 0,85 | 1 | 0,89 / 1 / 1,12 | 6 / 6 / 8 | Bancada |
| klaxon_horn | 2 | 64 | 0,90 | 1 | 0,89 / 1 / 1,12 | 7 / 8 / 14 | Bancada |
| car_dual_horn | 2 | 72 | 0,92 | 1 | 0,89 / 1 / 1,12 / 1,26 | 5 / 8 / 8 | Bancada |
| brass_bugle | 2 | 80 | 0,95 | 1 | 0,84 / 1 / 1,19 / 1,33 | 10 / 8 / 15 | Bancada |
| truck_airhorn | 3 | 160 | 1 | 2 | 0,79 / 0,89 / 1 / 1,12 | 8 / 10 / 19 | Sequenciada |
| diesel_train_horn | 3 | 200 | 1 | 2 | 0,79 / 0,89 / 1 / 1,12 / 1,26 | 9 / 12 / 31 | Mecânica |
| steam_chime_whistle | 3 | 192 | 1 | 2 | 0,75 / 0,89 / 1 / 1,19 | 14 / 12 / 45 | Mecânica |
| ship_foghorn | 4 | 384 | 1 | 1 | 0,84 / 1 / 1,19 | 16 / 24 / 39 | Mecânica |
| airship_tyfon | 4 | 448 | 1 | 1 | 0,84 / 1 / 1,19 | 9 / 24 / 53 | Mecânica |
| submarine_klaxon | 4 | 320 | 1 | 1 | 0,84 / 1 / 1,19 | 10 / 16 / 25 | Sequenciada |

## Distribuição, registros e recursos

| ID | Prioridade · ambiente | Cenário e critério de aceite |
|---|---|---|
| DIST-01 | P0 · JAR | Abrir o JAR de produção. Conferir metadados expandidos, versão, dependências, extensão de enum e classes referenciadas. Excluir showcase, testes e cópias dos mods externos. |
| DIST-02 | P0 · Mundo + Cliente | Iniciar cliente e dedicado em cada perfil. Entrar no mundo, recarregar dados e recursos, sair e reabrir. Sem falha de registro, classe opcional ausente ou classe exclusiva do cliente no dedicado. |
| CAT-01 | P0 · Mundo | Conferir as 12 definições da tabela, bloco, item, entidade de bloco, aba criativa e suporte ao apito. Os dois itens intermediários devem existir com IDs distintos. |
| CAT-02 | P1 · Lógica | Em registro isolado, tentar ID duplicado e registro após congelamento. Ambos falham sem substituir a definição anterior. Consulta desconhecida não inicia som. |
| CAT-03 | P0 · JAR + Mundo | Validar os 12 caminhos de receita, ingredientes, padrões e saída. Fabricar um exemplar por tipo. Nas duas sequenciadas, acompanhar intermediário, operações, repetições e produto final. |
| CAT-04 | P1 · JAR | Resolver estados, modelos de bloco e item, pais, texturas, peças móveis e loot. Validar chaves EN/pt-BR de nomes, notas, legendas, atalhos e dicas, com parâmetros compatíveis. |
| CAT-05 | P0 · JAR + Cliente | Conferir 35 eventos de áudio esperados, incluindo três variantes abafadas. Cruzar registro, sounds.json, legenda, caminho com capitalização exata e OGG decodificável. Reproduzir após recarga. |
| CAT-06 | P1 · Mundo | Reabrir o mundo de migração com notas extremas, água e energia salvas. Conferir os dois controladores grandes e ausência de itens perdidos ou substituídos. |

## Blocos, afinação e redstone

| ID | Prioridade · ambiente | Cenário e critério de aceite |
|---|---|---|
| BL-01 | P0 · Mundo | Colocar cada modelo simples nas seis faces, seco e na água. Conferir boca, colisão, seleção, estado do fluido e remoção. |
| BL-02 | P0 · Mundo | Colocar Ship e Airship nas quatro direções horizontais. Frente obstruída, fora do limite ou sem espaço deve impedir colocação parcial e consumo indevido. |
| BL-03 | P0 · Mundo | Acionar, afinar e energizar por cada metade. Ambas apontam ao mesmo controlador. Quebrar qualquer metade no survival remove o par e devolve um item. No criativo, nenhum drop. |
| BL-04 | P0 · Mundo | Bloco recém-colocado no tick 100. Clicar de mão vazia, interromper o som, repetir após 3 e 4 ticks. Esperar início, bloqueio e novo início. Repetir com item comum, cooldown zero e segundo bloco independente. Ver risco R1. |
| BL-05 | P0 · Mundo | Usar Wrench até completar a volta. Conferir nota padrão, avanço modular, prévia sem efeitos e texto dos óculos. Shift + Wrench desmonta sem tocar prévia. |
| BL-06 | P1 · Mundo | Afinar durante toque curto e durante som sustentado. O curto é substituído pela prévia. O sustentado permanece ativo e a próxima ativação usa a nota salva. |
| BL-07 | P0 · Mundo | Aplicar sinal por 1, 4, 5 e 6 ticks no Scooter. Abaixo de 5 completa o ciclo curto. A partir de 5, soltar durante ataque leva à cauda sem sustentação mínima. Repetir atualizações idênticas sem reiniciar. |
| BL-08 | P0 · Mundo | Alimentar ambas as metades e desligar uma por vez. Só a retirada do último sinal libera o som. Verificar quebra durante sustentação e ausência de fonte órfã. |
| BL-09 | P0 · Mundo | Salvar, descarregar e recarregar com e sem energia. Conferir Note e Powered, retomada única no controlador e silêncio após desligar. Nota ausente usa padrão e índice positivo excedente volta ao intervalo. |
| BL-10 | P1 · MP | Afinar por um cliente e observar óculos e nota no segundo após entrada tardia e recarga de chunk. O segundo jogador deve ouvir o mesmo pitch na próxima ativação. |

## Ciclo do servidor e efeitos

| ID | Prioridade · ambiente | Cenário e critério de aceite |
|---|---|---|
| SOM-01 | P0 · Lógica | Para cada uma das 42 combinações de buzina e nota, observar o tick anterior e o tick de cada transição. Toque único termina em repouso. Os demais passam por ataque, sustentação, cauda e repouso. Arredondar duração do clipe dividida pelo pitch. Sustentação mínima permanece fixa. |
| SOM-02 | P0 · Lógica | Segurar além da duração mínima. Liberar durante ataque e durante sustentação. Conferir uma única cauda. Novo toque durante cauda reinicia o ataque sem perder ouvintes. |
| SOM-03 | P1 · Lógica | Repetir clique durante ataque e sustentação curta. Ataque não reinicia, novo clique na sustentação renova o mínimo e entrada contínua assume o controle. |
| SOM-04 | P0 · Lógica | Manter Bike e Bulb energizadas por três repetições. Conferir intervalos por pitch, interrupção das repetições ao soltar e término do último clipe. |
| SOM-05 | P0 · Lógica | Ativar oito colossais próximas. A nona a 128 blocos é recusada e a 129 é aceita. Excluir a própria fonte e caudas da contagem. Conferir prévia, bypass e outra dimensão. |
| SOM-06 | P0 · Mundo | Comparar mesma posição em duas dimensões. Remover fonte, matar entidade, parar servidor e reabrir. Limpar apenas a fonte afetada durante o jogo e todas no encerramento. |
| CFG-01 | P1 · Lógica | Combinar alcance e volume globais, por tier e por ID. A substituição individual precede o multiplicador global. Testar ID curto, qualificado, valor inválido e recarga sem cache antigo. |
| CFG-02 | P0 · Mundo | Desabilitar por tier e por ID. Conferir clique, prévia, redstone, tecla e bypass. Nenhum inicia áudio ou efeitos. Reabilitar e tentar novamente. |
| FX-01 | P1 · Mundo | Em cada raio abaixo, posicionar alvos dentro, na borda e fora, inclusive na diagonal. Observar ação correspondente e ausência de reação fora da esfera. |
| FX-02 | P1 · Mundo | Comparar animal livre, domesticado, sentado, na guia e com passageiro. Domesticados e sentados são ignorados. Guia ou passageiro impedem fuga. Usar terreno com rota de fuga viável. |
| FX-03 | P1 · Mundo | Comparar prévia, clique e sustentação por 59, 60 e 61 ticks. Prévia não afeta entidades. Validar repetição sob energia, opção de acordar jogadores desligada e substituição de raio por ID. |

| Tier | Olhar | Fugir | Acordar aldeão | Acordar jogador |
|---|---:|---:|---:|---:|
| 1 | 6 | 0 | 0 | 0 |
| 2 | 12 | 8 | 6 | 0 |
| 3 | 24 | 16 | 16 | 12 |
| 4 | 48 | 32 | 32 | 24 |

## Itens de mão e Bulb Horn

| ID | Prioridade · ambiente | Cenário e critério de aceite |
|---|---|---|
| MAO-01 | P0 · Mundo | Bike e Bulb no ar tocam sem consumir o item. Contra superfície válida colocam o bloco. Repetir andando e montado. O som acompanha o jogador. |
| MAO-02 | P1 · Mundo | Bike Bell aceita nova tentativa após o cooldown. Recusa por configuração não consome cooldown. Testar mão secundária e troca de item. |
| MAO-03 | P0 · Lógica | Bulb em uma mão, pressionar em 0 e renovar a cada 4 ticks. Esperar batidas em 0, 12 e 24. Soltar interrompe a próxima repetição. Repetir só na secundária. |
| MAO-04 | P0 · MP | Duas Bulb, toque no tick 0 e soltura no 1. Principal em 0 e secundária em 6, sem terceiro toque. Com uso contínuo, principal em 0/12/24 e secundária em 6/18/30. Verificar áudio, mão, pose e intervalo em ambos os clientes. |
| MAO-05 | P0 · Lógica | Repetir com cooldown 10 e 16. Dupla usa intervalo máximo entre 6 e cooldown, ciclo de dois intervalos. Individual usa máximo entre 12 e cooldown. Cliques próximos não aceleram o relógio. |
| MAO-06 | P0 · MP | Retirar a secundária antes da segunda batida, trocar a principal, morrer, virar espectador ou parar de renovar por mais de 6 ticks. Não criar batida de uma mão ausente nem manter repetição presa. |
| MAO-07 | P0 · MP | Recusar a primeira batida por configuração. Não enviar pose nem agendar segunda batida. Reabilitar e testar primeiro toque válido. Dois jogadores não compartilham relógio. |
| MAO-08 | P1 · Cliente + Revisão | Canhoto e destro, primeira e terceira pessoa, andando e parado. Em uso contínuo ou cliques próximos, braço permanece erguido, cada aperto completa e a mão volta ao repouso após parar. Verificar também no observador. |

## Veículos e trens

| ID | Prioridade · ambiente | Cenário e critério de aceite |
|---|---|---|
| VEI-01 | P0 · MP | Controlador usa H em contraption e trem com vários vagões. Cada controlador de buzina toca uma vez. Outro veículo fica silencioso. Conferir tecla remapeada e liberação ao perder controle. |
| VEI-02 | P0 · MP | Tentar iniciar com entidade inexistente, veículo alheio, passageiro sem controle e controlador a 127 e 128 blocos da entidade Create. Só controle válido abaixo de 128 autoriza essa via. |
| VEI-03 | P0 · Lógica | Renovar a cada 5 ticks, duplicar pressionamento e perder soltura. Aos 20 ticks desde a última renovação ainda há sessão, aos 21 expira. Revalidar ocupação a cada 10. Desconexão e troca de dimensão encerram a sessão. |
| VEI-04 | P0 · Mundo | Combinar H, apito, redstone e dois jogadores autorizados. Permutar ordem de soltura, incluindo redstone primeiro. Cada fonte inicia uma vez e sustenta até o último responsável sair. |
| VEI-05 | P0 · Mundo | Em movimento, alternar alavanca, contato, bloco e tocha de redstone adjacentes. Conferir direção de saída e ambas as metades. Fonte que depende de rede indisponível não deve travar a estrutura. |
| VEI-06 | P1 · Mundo | Montar uma buzina afinada, clicar e usar Wrench em movimento, desmontar e montar novamente. Persistir a nota no controlador, sem fonte duplicada. Shift + Wrench não altera afinação em movimento. |
| VEI-07 | P0 · MP | Girar, mover, desmontar e remover veículo durante sustentação. Comparar posição mundial com a boca do modelo, som e partículas. Ausência temporária de rastreamento no cliente não deve deslocar o som para a origem do mundo. |
| TRE-01 | P0 · MP | Sprint nos Train Controls aciona apenas buzinas elegíveis do trem dirigido. Rejeitar UUID inválido ou de outro trem. Repetir com apito Create instalado e H simultâneo. |
| TRE-02 | P0 · Mundo | Iniciar navegação a 99, 100 e 101 blocos. Observar a flag de anúncio do Create e passagem por 60. Só uma transição armada para desarmada perto do destino gera fila. Testar cancelamento distante e múltiplos vagões observando o mesmo evento. |
| TRE-03 | P1 · Mundo | Usar trem reto com buzinas separadas por 3 blocos. Conferir disparos defasados em 6 ticks e ordem invertida na marcha a ré. Repetir viagem e parar servidor com fila pendente. |
| SAB-01 | P0 · MP | Sentar em subnível com duas buzinas e outro veículo ao lado. H alcança apenas controladores carregados do veículo ocupado. Sair do assento, trocar de veículo ou remover subnível libera a sessão. |
| SAB-02 | P0 · Mundo + Cliente | Transladar e rotacionar subnível. Resolver posição, orientação e efeitos no mundo, mantendo a identidade da fonte do início à parada. Comparar com bloco comum fora do plot. |

### Loconautics

| ID | Prioridade · ambiente | Cenário e critério provisório |
|---|---|---|
| LOC-01 | P0 · Mundo | Sem Loconautics, carregar sem erro de Mixin. Com ele, preservar apito Create escolhido. Sem apito nativo, selecionar buzina elegível mais próxima em coordenadas mundiais da composição conectada. |
| LOC-02 | P0 · MP | Acionar o controle em composição com veículos conectados e um desacoplado. Incluir cada controlador conectado uma vez, sem duplicar a origem. Soltar, desacoplar, remover e perder renovação sem som preso. |
| LOC-03 | P1 · Mundo | Colocar buzinas energizadas e desligadas junto à caldeira e à fornalha. Somente as energizadas entram no conjunto, sem duplicação por múltiplas faces. Soltar controle preserva redstone ativa. |
| LOC-04 | P1 · Mundo | Chegada com modelo duplo, fonte já sustentada e bloco descarregado. Tocar uma vez pelo controlador disponível, sem reiniciar som mantido ou carregar região à força. |

## Rede e observadores

| ID | Prioridade · ambiente | Cenário e critério de aceite |
|---|---|---|
| NET-01 | P0 · Lógica | Codificar e decodificar HornStart, HornPhase, HornPosition, HornStop, BulbHonk, BulbRelease, VehicleHorn e TrainWhistle. Conferir IDs, sentido, campos e consumo completo do buffer. Usar coordenadas negativas, UUID opcional e velocidade fracionária com tolerância de float. |
| NET-02 | P0 · Lógica | Comparar bloco, entidade, fonte fixa, mãos e dois veículos de mesma posição local. As mãos usam chaves diferentes, mas resolvem a mesma posição do jogador. Alterar posição mutável original não altera chave registrada. |
| NET-03 | P0 · MP | Scooter no tick 0, ouvinte a 49 blocos. Entrar a 48 no tick 8, sair a 49 no 12. Esperar sincronização em sustentação com 2 ticks decorridos e uma parada. Entre 32 e 48 há rastreamento com ganho zero. |
| NET-04 | P0 · MP | Entrar durante ataque, sustentação, cauda e toque único. Ataque tardio entra no loop, cauda não inicia voz e toque único só admite entrada até 6 ticks decorridos. Alinhar início à verificação periódica de 4 ticks. |
| NET-05 | P1 · MP | Fonte móvel sem rastreamento local. Deslocar 4 blocos em 4 ticks e validar velocidade de 1 bloco/tick. Verificar deslocamentos abaixo de 0,05, extrapolação e retorno à resolução local. |
| NET-06 | P0 · MP | Um ouvinte sai, troca de dimensão e reconecta durante loop. O outro ouvinte continua normalmente. Ao reentrar, receber apenas a fase atual e limpar vozes antigas. |
| NET-07 | P1 · Cliente | Receber fase, posição ou parada sem início conhecido, parada duplicada e novo início sobre a mesma fonte. Não criar voz fantasma nem deixar duas sustentações simultâneas. |

## Áudio, animação e estabilidade

| ID | Prioridade · ambiente | Cenário e critério de aceite |
|---|---|---|
| CLI-01 | P0 · Lógica | Por alcance, medir ganho em 0, 1, ponto intermediário, limite e além. Até 1, ganho integral antes do teto. Depois, queda monotônica até zero. Conferir alcance mínimo, volume mestre zero e teto padrão de 0,85. |
| CLI-02 | P0 · Cliente + Revisão | Escutar ataque, loop prolongado, cauda e novo ataque nas notas extremas. Conferir transição de 3 ticks sem estalo, buraco ou clipe preso. Em portáteis, a cauda anterior pode terminar sem cortar o novo toque. |
| CLI-03 | P1 · Cliente | Cruzar bloco seco ou alagado com câmera seca ou submersa. Somente fonte alagada e câmera seca usam variante abafada no Submarine ou ganho ×0,45 nos demais simples. Comparar entrada e saída da água durante loop. Ver R2. |
| CLI-04 | P1 · Cliente | Criar 23, 24 e 25 fontes sustentadas com distâncias distintas. As 24 mais próximas permanecem audíveis. Mover a câmera e reduzir quantidade para conferir recuperação. Repetir com limite 1. |
| CLI-05 | P1 · Cliente | Provocar falha de início do loop em ambiente isolado. Verificar nova tentativa após 20 ticks e encerramento após parada. Sair do mundo com vozes e caudas ativas deve silenciar ambas. |
| VIS-01 | P1 · Lógica | Instanciar animador de cada ID. Conferir peças, hierarquia, matrizes finitas, reação à fase, reinício na mesma fase e retorno ao repouso. Interpolar em 0, 0,5 e 1. |
| VIS-02 | P1 · Cliente + Revisão | Capturar os 12 modelos em inventário, bloco, estrutura móvel e, quando aplicável, na mão. Comparar Flywheel e renderização alternativa. Conferir pivôs, partes emissivas, encaixe das metades, orientação e ausência de peças duplicadas. |
| VIS-03 | P1 · Cliente | Conferir partículas na boca durante rotação, movimento, água e redução de densidade até zero. Verificar recarga de recursos e retorno de região descarregada sem animação congelada. |
| VIS-04 | P1 · Cliente | Tremor só no tier 4. Com envelope cheio, força relativa 1, 0,25 e 0 a 0, 5 e 10 blocos. Múltiplas fontes usam o máximo. Desligar, zerar intensidade ou pausar elimina o efeito. |
| EST-01 | P2 · MP | Repetir 100 ciclos de montar, tocar, abandonar e desmontar. Após as caudas, conferir ausência de fontes, sessões, sons, poses e filas pendentes. Comparar memória e tempo por tick com o início. |
| EST-02 | P2 · MP + Revisão | Repetir Bulb dupla e veículo sob latência, variação de TPS e perda de foco. Registrar tempos em ticks e tempo real. Detectar batidas duplicadas, braço preso e divergência persistente entre clientes. |

## Riscos e decisões antes de automatizar

- **R1 — Primeiro clique.** Reproduzido e corrigido. `BlockTest.firstClickAndCooldown` verifica a fase real no primeiro toque e após 3 e 4 ticks. O retorno da interação sozinho pode indicar sucesso mesmo sem som.
- **R2 — Água em movimento.** `HornVoice.isSubmergedToDryListener` consulta bloco comum carregado. Medir a diferença em contraptions e subníveis e decidir se devem reproduzir o abafamento antes de exigir paridade.
- **R3 — Limite zero.** Definir se `tier4MaxConcurrent=0` significa ilimitado ou bloqueado. O algoritmo atual compara o limite ao contar outra fonte. Cobrir zero, uma e duas fontes depois da decisão.
- **R4 — Ambiente.** O executor de testes usa até 3 GiB de heap independentemente do daemon Gradle. Conferir o total e as classes no XML do perfil correspondente.
- **R5 — Evidência.** Para cada caso automatizado, ligar o ID ao relatório e demonstrar que uma alteração controlada quebra a expectativa. Para revisão, guardar captura ou áudio com perfil, nota, câmera e tick. Manter a revisão perceptiva separada da validação de arquivos.

- **R6 — Redstone e tecla.** Reproduzido e corrigido. `VehicleTest.placedRedstoneAndKey` verifica as duas ordens de soltura. A fonte continua sustentada enquanto qualquer uma das entradas estiver ativa.

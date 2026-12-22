# Backlog do showcase

Fonte: [comentários do vídeo](../comments-71wm8rYBcTk.jsonl). Os números são linhas do JSONL, contando a partir de 1. Respostas da comunidade também entram na análise. Elogios, memes e perguntas sem pedido de mudança ficam fora, salvo quando esclarecem uma sugestão.

**Resolvido** indica atendimento encontrado na versão atual do código. **Parcial** indica que existe suporte relacionado, mas parte do pedido continua aberta. A avaliação é estática, sem teste em jogo nesta revisão.

## Mecânicas e integração

- **Resolvido — Acionamento em trens Create e veículos Aeronautics.** Todos os 12 tipos respondem ao Sprint nos controles de trem; há também a tecla H para veículos e anúncios de chegada. Linhas 66, 85, 113, 121, 143, 151. Evidência em `compat/create/TrainHornEvents.java`, `compat/VehicleHornKeyHandler.java` e changelog 0.1.1.
- **Resolvido — Controles analógicos de Loconautics.** Suporte aos controles de apito, caldeiras e anúncios de chegada, incluindo modos manual e automático. Linhas 15, 76–77, 106, 116. Evidência em `compat/loconautics/` e changelog 0.2.0.
- **Resolvido — Acionamento por redstone e Redstone Link.** Os blocos aceitam sinal de redstone e há suporte a redstone em contraptions. Linha 141. Evidência em `content/HornBlock.java` e `content/contraption/ContraptionRedstone.java`.
- **Parcial — Duração do toque.** Há ataque, sustentação e encerramento, com duração mínima para toques curtos. Avaliar se um toque muito breve pode terminar mais cedo sem cortes audíveis. Linha 97. Evidência em `server/HornService.java` e `client/HornVoice.java`.
- **Aberto — Integração com Electro Energistics.** Investigar acionamento direto por fios elétricos. Um conversor para redstone foi citado como possível alternativa, ainda sem confirmação. Linhas 38 e 40.
- **Aberto — Integração com energia rotacional do Create.** Explorar uma interação mecânica útil preservando a liberdade de montagem nas contraptions. Linha 19; contexto do autor na linha 17.
- **Aberto — Efeito Doppler.** Variar a frequência percebida conforme o movimento relativo entre fonte e ouvinte. Linhas 44 e 167.
- **Aberto — Quilling do apito a vapor.** Permitir modulação expressiva durante a execução. Linha 138.
- **Parcial — Buzinas multibloco.** Cargo Ship Foghorn e Airship Tyfon ocupam dois blocos. Falta avaliar alimentação por ar e variação de grave e volume conforme o tamanho. Linha 60. Evidência em `registry/HornDefinitions.java`.

## Afinação e personalização

- **Parcial — Afinação por semitons e acordes.** A chave já alterna 3–5 notas predefinidas, com indicação nos óculos. Ampliar para seleção cromática, acordes e opções compactas para locomotivas. Linhas 7, 32 e 104. Evidência em `registry/HornDefinitions.java` e changelog 0.1.1.
- **Aberto — Skins e texturas alternativas.** Oferecer variações visuais selecionáveis para os mesmos tipos. Linha 4.
- **Aberto — Sons externos personalizados.** Avaliar carregamento de arquivos de áudio fornecidos pelo jogador. Linha 64.
- **Aberto — Escapamentos e partículas configuráveis.** Avaliar blocos de escape e controles de emissão. A densidade global de partículas já é configurável, sem bloco de escape dedicado. Linha 97. Evidência em `config/HornsClientConfig.java`.

## Modelos, seleção e áudio

- **Parcial — Estilo visual Create/Minecraft.** Simplificar geometria e texturas e revisar movimentos de balanço e compressão. Há prévias de Bike Bell, Bulb Horn, Ship Foghorn e Scooter Beep em desenvolvimento; elas não substituem automaticamente os modelos principais. Linhas 18, 24, 32, 34, 111 e 123. Evidência em `docs/polimento/` e `docs/models/`.
- **Parcial — Formato de seleção e colisão.** Há formas específicas e rotação por direção. Algumas ainda são caixas únicas ou abrangem grande parte do bloco; revisar a fidelidade por modelo e nas duas metades. Linha 32. Evidência em `content/HornShapes.java` e `registry/HornDefinitions.java`.
- **Aberto — Revisão das descrições públicas.** Conferir se cada descrição corresponde ao modelo e à animação reais, incluindo a referência ao rotor do Klaxon. Linha 35. A página externa citada não foi verificada nesta revisão.
- **Aberto — Percepção de volume do Ship Horn.** Conferir a mixagem e a apresentação no showcase antes de alterar o ganho. Linha 108. O alcance configurado é 384 blocos; alcance e volume percebido são aspectos distintos.

## Novos sons

- **Parcial — Apitos e buzinas de locomotivas.** Já existem 5-Chime Train Horn e Multi-Tone Steam Whistle. Avaliar modelos adicionais inspirados em locomotivas clássicas e britânicas, inclusive opções baixas. Linhas 3, 7, 68 e 94. Evidência em `registry/HornDefinitions.java`.
- **Parcial — Apitos de navios e transatlânticos.** Cargo Ship Foghorn já cobre a buzina grave. Avaliar apitos de vapor de transatlânticos e formatos longos de flauta. Linhas 62 e 129. Evidência em `registry/HornDefinitions.java`.
- **Aberto — Apito antigo de fábrica.** Adicionar um tipo dedicado. Linha 49.
- **Aberto — Sirene eletromecânica.** Avaliar uma variante de alarme civil com som menos estridente. Linha 14.
- **Aberto — Sirene temática Jericho.** Pedido repetido nas linhas 6 e 110. Avaliar apenas como opção sonora temática.
- **Aberto — Variações de buzinas musicais e memes.** Avaliar o som do vídeo citado para a buzina de cinco tons e o pedido “NHAY3PRO”, cuja referência precisa ser esclarecida. Linhas 58 e 137.

## Versões e distribuição

- **Aberto — Forge 1.20.1.** Há plano de migração em `docs/multiloader-plan.md`; a configuração atual continua NeoForge 1.21.1. Linhas 12, 52 e 69.
- **Aberto — Minecraft Bedrock.** Pedido de porte específico para Bedrock, sem implementação encontrada. Linha 119.
- **Resolvido — Disponibilidade no Modrinth.** O autor confirmou a publicação no próprio fio e publicou o link. Linhas 131, 135 e 157. A disponibilidade externa não foi revalidada nesta revisão.

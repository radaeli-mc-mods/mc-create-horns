# Roteiro: Short da 0.3.0, "You asked. We built it."

> **Ideia:** cada comentário do último vídeo aparece na tela e a resposta é a feature funcionando.
> **Formato:** vertical `9:16` (`1080 × 1920`), 60 fps, cerca de **32s**. Textos em inglês, sem narração: as buzinas são o áudio.
> **Safe zones, paleta e fonte:** as mesmas do [roteiro anterior](ROTEIRO.md).

## Linha do tempo

| # | Tempo | Imagem | Texto na tela | Som |
| :-- | :-- | :-- | :-- | :-- |
| 1 | 0–3s | Avião com a Jericho Siren mergulha na direção da câmera. Sem logo nem intro | 💬 "Add the jericho trumpet" | Sirene subindo desde o primeiro frame |
| 2 | 3–6s | O avião passa rente e se afasta | 💬 "Please tell me the Doppler effect is modeled" → **It is.** | O tom cai na passagem |
| 3a | 6–8s | Trem com a British Twin Whistle | 💬 "You should definitely add those British locomotive whistles!" | Um toque, no corte |
| 3b | 8–10s | Navio com a Ocean Liner Whistle | 💬 "Ocean liner steam whistles please" | Um toque, no corte |
| 4 | 10–16s | Wrench abre a tela, notas subindo, acorde "Train", Clipboard copia para outra buzina | **25 notes. 4 chords. Copy & paste.** | Escala rápida, depois o acorde cheio |
| 5 | 16–21s | Short, Normal e Expressive, este com a Analog Lever | 💬 "If you add a way to quill the steam whistle […] I'll sell you my soul." → **Soul, please.** | Toque curto, toque longo, toque que sobe e desce |
| 6 | 21–24s | Antes/depois de 3 buzinas, corte seco (1s cada) | 💬 "These are super overmodeled" → **Fair. We remade them.** | Som antigo → som novo |
| 7 | 24–26s | Dois cortes na 1.20.1, um em cada loader | 💬 "Will You add 1.20.1 Forge Support,Please🥺!!" → **Forge ✅ Fabric ✅** | Duas buzinadas |
| 8 | 26–30s | Veículo com as 15 buzinas, jogador segura `H` | **15 horns. All at once.** Pequeno: *less lag, better outlines, bug fixes* | Todas juntas, depois corte para silêncio |
| 9 | 30–32s | Jogador parado toca a Bike Bell | **What should we add next?** | *Ding.* |

O corte do "ding" de volta para a sirene faz o loop.

**Versão de 25s:** na cena 5, mostrar só o Expressive (−2s), encurtar a cena 4 (−2s) e a cena 8 (−1s), e sobrepor o texto da 1.20.1 ao começo da cena 8 (−2s). Nesse caso, o veículo da cena 8 precisa ser um trem ou contraption do Create.

## Takes para gravar

Grave cada take com 2 a 3 segundos de sobra antes e depois, com a ação no centro do quadro.

### Mais difíceis, gravar primeiro

- [ ] **T1: mergulho e passagem do avião** (cenas 1 e 2, em um take só). 1.21.1 com Create Aeronautics.
  - A câmera fica **fora** do veículo: quem está a bordo ouve a nota normal, sem Doppler.
  - Usar uma segunda conta ou ligar a sirene por redstone no próprio avião.
  - Começar a gravar antes de a sirene ligar, para pegar a subida.
  - Plano B: trem rápido passando ao lado da câmera.
- [ ] **T2: veículo com as 15 buzinas** (cena 8). Segurar `H` por uns 4 segundos e soltar de uma vez.
  - Conferir se o áudio não estoura.
  - No corte para o silêncio, remover na edição a cauda do som.

### Buzinas novas

- [ ] **T3: trem com a British Twin Whistle** (3a).
- [ ] **T4: navio com a Ocean Liner Whistle** (3b).

### Afinação

- [ ] **T5: tela de afinação** (4). Apontar a Wrench, abrir, subir 5 ou 6 notas, escolher "Train".
- [ ] **T6: Clipboard** (4). Copiar de uma buzina, colar em outra e tocar a segunda.
- [ ] **T7: Short, Normal e Expressive** (5). Mesma buzina e mesmo ângulo nos três. No Expressive, subir e descer a Analog Lever aos poucos.

### Restante

- [ ] **T8, T9, T10: "depois" de 3 buzinas** (6), no mesmo ângulo e fundo dos clipes antigos. Sugestão: Classic Klaxon, 5-Chime Train Horn e Cargo Ship Foghorn.
- [ ] **T11: 1.20.1 Forge** (7).
- [ ] **T12: 1.20.1 Fabric** (7).
- [ ] **T13: Bike Bell na mão** (9), com a outra mão livre para a animação da alavanca aparecer.

## Preparação

- **Cena pronta:** no client de showcase (task "Create Horns: Run Showcase Client", 1.21.1), `/showcase tuning` monta as 15 buzinas com uma Analog Lever em cada. Serve para T5, T6 e T7.
- **"Antes" da cena 6:** já gravado em `videos/public/clips/` (`t2_klaxon_horn.mp4`, `t3_diesel_train_horn.mp4`, `t4_ship_foghorn.mp4`). A pasta está no `.gitignore`, então só existe nesta máquina.
- **HUD:** não usar F1 em T5 e T6, porque esconde o contorno de seleção. Nos outros takes, usar F1.
- **GUI Scale:** aumentar em T5, para a tela ficar legível na vertical.
- **1.20.1:** sem Create Aeronautics, Sable ou Loconautics. Usar trem, contraption ou bloco parado em T11 e T12.

## Edição

- Música baixa ou nenhuma até os 26s, para não brigar com as notas e o Doppler.
- O comentário entra junto com o corte ou pouco antes, e a resposta entra com o som.
- Mostrar os comentários sem nome nem foto de quem escreveu.
- Evitar voz de IA: parte das críticas ao último vídeo foi sobre uso de IA.
- Se sair antes da versão final, escrever "0.3.0 beta" no último card.

**Título:** You asked for a Jericho Siren in Create. We added it.

## Cobertura da 0.3.0

| Mudança | Cena |
| :-- | :-- |
| Jericho Siren, Ocean Liner Whistle, British Twin Whistle | 1, 3a, 3b |
| Doppler | 2 |
| Tela de afinação, 25 notas, 4 acordes, Clipboard | 4 |
| Short, Normal, Expressive | 5 |
| Modelos refeitos e sons novos | 6 |
| 1.20.1 em Forge e Fabric | 7 |
| Muitas buzinas ao mesmo tempo | 8 |
| Contorno no formato da buzina | 4 (visível) e 8 (texto) |
| Bike Bell com duas mãos | 9 |
| Clique direito toca a buzina, som debaixo d'água e outras correções | 8 (texto "bug fixes") |

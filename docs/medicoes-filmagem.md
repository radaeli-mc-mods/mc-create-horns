# Medições da filmagem

Base comparativa da filmagem quadro a quadro (`-Pfilm`, em [showcase-clips.md](showcase-clips.md#filming)) no PC e no Google
Colab ([tools/cloud-film](../tools/cloud-film/README.md)). Toda medição nova entra aqui, também as que deram errado.

## Como ler

- **Tempo** é o da linha `Filmed ... pictures in ... s` do log: do primeiro quadro até o ffmpeg fechar o arquivo. Não inclui
  abrir o jogo. O log arredonda para baixo, em segundos inteiros, então trechos curtos têm erro de até 1 s.
- **q/s** é quadros dividido pelo tempo. O vídeo sai sempre a 60 q/s, seja qual for a velocidade da filmagem.
- **Trecho** são os primeiros 200 ticks de `fifth_symphony_movement` (597 quadros, 9,95 s). **Inteiro** são os 25.128 quadros
  (418,8 s).
- Shader em todas, salvo nota: ComplementaryReimagined r5.10.1 + EuphoriaPatches 1.11.7, Iris 1.8.14-beta.1.
- *Estimado* é conta em cima do trecho, não medição.

## Máquinas

| Nome | GPU | CPU | RAM | Sistema | Driver |
|---|---|---|---|---|---|
| PC | Radeon RX 5700 XT | i5-12600K | 16 GB | Windows 11 | 32.0.21045.35002 |
| L4 | NVIDIA L4, 23 GB, 72 W | 12 vCPU Xeon 2,2 GHz | 52 GB | Ubuntu 24.04 (Colab) | 580.82.07 |

## Codificadores

| Nome | Configuração |
|---|---|
| x264 | `libx264 -preset veryfast -crf 8`, yuv444p. O padrão do `Film.java` |
| NVENC | `hevc_nvenc -preset p4 -tune hq -rc vbr -cq 12`, yuv444p, conversão de cor na CPU com 6 threads |

## Filmagens

| Data | Máquina | Clipe | Resolução | Codificador | Cópia | Quadros | Tempo | q/s | Arquivo |
|---|---|---|---|---|---|---|---|---|---|
| 27/12 | PC | versão antiga, 2,95 s | 1080p | x264 | direta | 177 | 5 s | ~35 | 42 MB |
| 27/12 | PC | versão antiga, abertura de 26 s | 4K | x264 | direta | 1.563 | 213 s | 7,3 | 1,72 GB |
| 27/12 | PC | versão antiga, rascunho | 1080p | x264 | direta | 2.169 | 64 s | 33,9 | |
| 27/12 | PC | versão antiga, rascunho | 854x480 | x264 | direta | 2.289 | 45 s | 50,9 | |
| 27/12 | PC | inteiro | 1080p | x264 | direta | 25.128 | 885 s | 28,4 | 6,1 GB |
| 28/12 | L4 | trecho | 1080p | x264 | direta | 597 | 20 s | 29,9 | 90 MB |
| 28/12 | L4 | inteiro | 1080p | x264 | direta | 25.128 | 872 s | 28,8 | 6,34 GB |
| 28/12 | L4 | trecho | 4K | x264 | direta | 597 | 47 s | 12,7 | 377 MB |
| 28/12 | L4 (outra) | trecho | 4K | x264 | direta | 597 | 47 s | 12,7 | 375 MB |
| 28/12 | L4 (outra) | trecho | 4K | NVENC | direta | 597 | 31 s | 19,3 | 353 MB |
| 28/12 | L4 (outra) | inteiro | 4K | NVENC | direta | 25.128 | 1.315 s | 19,1 | 22,9 GB |
| 28/12 | L4 (outra) | trecho | 4K | NVENC | PBO | 597 | **17 s** | **35,1** | 352 MB |
| 28/12 | L4 (terceira) | trecho | 4K | NVENC | PBO | 597 | 17 s | 35,1 | 352 MB |
| 29/12 | L4 (quarta) | inteiro | 4K | NVENC | PBO | 25.128 | **752 s** | **33,4** | 22,9 GB |
| 28/12 | PC | trecho | 1080p | x264 | direta | 597 | 14 s | 42,6 | 90 MB |
| 28/12 | PC | trecho | 1080p | x264 | PBO | 597 | 9 s | 66,3 | |
| 28/12 | PC | trecho | 4K | x264 | direta | 597 | 82 s | 7,3 | 377 MB |
| 28/12 | PC | trecho | 4K | x264 | PBO | 597 | 87 s | 6,9 | |
| 28/12 | PC | fim, a partir do tick 8054 | 1080p | x264 | PBO | 966 | 15 s | 64,4 | |

**Cópia direta**: o jogo para e espera a imagem sair da placa. **PBO**: a placa copia enquanto o jogo segue.

Em tempo real (`-Plive`, PC, 1080p, 27/12): 965 quadros em 16 s, dos quais 543 repetidos em 420 pontos. São uns 26 quadros
diferentes por segundo. Com PBO (28/12, trecho): 597 quadros em 10 s, 2 repetidos em 1 ponto. Os trechos são diferentes.

**PBO no PC:** em 1080p o tempo caiu 36%. Em 4K não ajudou, porque o limite é o x264 no processador: sozinho,
sem o jogo, ele faz uns 6 q/s em 4K (40 quadros em 7,0 s), e a conversão de cor, 32 q/s.

**PBO na L4:** em 4K com NVENC, o tempo caiu de 31 para 17 s. SSIM de 0,983 contra a cópia direta (1 quadro a cada 20).

### Clipe inteiro em 4K, estimado

| Máquina | Codificador | Cópia | Tempo | Conta |
|---|---|---|---|---|
| PC | x264 | direta | ~57 min | 25.128 / 7,3, medido em outro trecho |
| L4 | x264 | direta | ~33 min | 25.128 x 47 / 597 |
| L4 | NVENC | direta | ~22 min | 25.128 x 31 / 597. Confirmado: 21 min 55 s |
| L4 | NVENC | PBO | ~12 min | 25.128 x 17 / 597. Confirmado: 12 min 32 s |

## Uso das máquinas durante a filmagem

| Máquina | Caso | GPU | Chip NVENC | Potência | ffmpeg | Java |
|---|---|---|---|---|---|---|
| L4 | 1080p, x264 | 30 a 45% | | ~27 W | 3 a 6 núcleos | 1,1 a 1,4 |
| L4 | 4K, x264 | 29 a 46% | | 27 a 42 W | 6 a 9 núcleos | 1,1 a 2,3 |
| L4 | 4K, NVENC, PBO | 61 a 75% | 19 a 23% | 70 a 72 W, o máximo dela | 5,1 a 5,6 núcleos | 1,9 a 2,2 |
| L4 | 4K, NVENC | 34 a 45% | 9 a 14% | 52 a 63 W | 2,3 a 2,8 núcleos | 1,3 a 2,8 |

### Onde o jogo gasta o tempo

40 amostras da `Render thread` (jstack a cada 0,25 s) na L4, em 4K com NVENC e cópia direta, no início do clipe inteiro:

| Parte | Amostras |
|---|---|
| Esperando a imagem sair da placa (`glGetTexImage` em `Film.take`) | 28 (70%) |
| Todo o resto: cena, entidades, buzinas, shaders | 12 (30%) |

São poucas amostras: vale como ordem de grandeza.

## Só o codificador (L4, 4K)

90 quadros crus iguais para todos, sem o jogo. A leitura do arquivo pelo pipe limita tudo a cerca de 33 q/s.

| Codificador | q/s | Taxa |
|---|---|---|
| x264 | 14,8 | 305 Mbps |
| NVENC, 1 thread de conversão | 29,7 | 280 Mbps |
| NVENC, 12 threads de conversão | 33,3 | 280 Mbps |
| NVENC recebendo RGB direto | 31,0 | 291 Mbps |
| NVENC no mínimo (`p1`, `cq 40`), para achar o teto | 33,1 | 3 Mbps |

Qualidade contra os quadros de origem, 1 a cada 6. A origem já tinha passado pelo x264, o que favorece um pouco o x264.

| Codificador | SSIM | PSNR médio |
|---|---|---|
| x264 | 0,9969 | 54,2 dB |
| NVENC | 0,9946 | 52,1 dB |

## Diferença de imagem entre duas filmagens

| Comparação | Quadros | SSIM |
|---|---|---|
| L4 x PC, 1080p, trecho | 30 em 10 s | 0,968 |
| L4 x PC, 1080p, começo do inteiro | 20 em 20 s | 0,952 |
| PC x PC, 1080p, trecho, cópia direta x PBO | 597 | 0,978 |

Com PBO, a ordem e a contagem dos quadros são as mesmas. O fim natural do clipe também sai certo. Já o corte com `-Puntil`
pode deixar o **último** quadro com o mundo do lado de fora: o servidor devolve o jogador um instante antes de a filmagem
fechar. Aconteceu nos dois testes rápidos em 1080p, e não em 4K.

## Tocar o filme no PC

O 4K inteiro (HEVC, yuv444p, 438 Mbps) parece câmera lenta no PC, mas o arquivo está certo: 60 q/s e os mesmos 25.128 quadros do
1080p. O PC só decodifica uns 28 q/s dele. Para assistir, use uma cópia em yuv420p.

| Arquivo | Trecho decodificado | Tempo | q/s |
|---|---|---|---|
| 4K original | 10 s, a partir de 60 s | 21,7 s | ~28 |
| 1440p, H.264, yuv420p, pela CPU | 6 s, a partir de 300 s | 2,3 s | ~158 |

A cópia 1440p sai do 4K, sem filmar de novo: `h264_amf` com QP 16, em três partes ao mesmo tempo, 9 min 19 s, 4,2 GB com som.
SSIM de 0,993 contra o 4K reduzido (2 s, a partir de 300 s).

## Colab

| O que | Medida |
|---|---|
| Gasto da L4 | 2,73 créditos/h |
| Saldo mensal | 200 créditos |
| Pacote do projeto | 108 MB, 95 s para enviar |
| Preparar a máquina (`setup.sh`) | 33 s |
| Primeira abertura do jogo, com downloads e compilação | ~5 min até filmar |
| Aberturas seguintes, na mesma máquina | ~1,5 min até filmar |
| Download do 4K inteiro, 8 pedaços de 25 MB por vez, com retomada | ~4 a 4,7 MB/s, com muitas conexões refeitas |
| Cópia de 352 MB da máquina para o Google Drive | 4 s para copiar e verificar, 15 s para o Drive enviar |
| Cópia do 4K inteiro (22,9 GB) para o Google Drive | 7 min 39 s até o Drive confirmar o envio. Ler tudo de volta para conferir: 4 min 18 s |
| Download, melhor caso por conexão | 5,5 MB/s |
| Download com 8 conexões longas | Travou: 4 de 6,3 GB em 21 min, depois 0,03 MB/s em quase todas |

- **G4 indisponível em 28/12:** com uma L4 aberta, recusa imediata (412). Sem nenhuma aberta, 503 após 30 s.
- **Inatividade:** a primeira L4 caiu depois de uns 20 minutos com o núcleo Python parado, durante um download. Download não
  conta como uso.
- **Fechar o jogo:** trava em "Saving worlds" no Linux do Colab, depois do vídeo pronto. O `film.sh` encerra o jogo.

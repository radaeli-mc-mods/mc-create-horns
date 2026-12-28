# Gravar o clipe em outra máquina

Passo a passo para filmar `fifth_symphony_movement` em um PC com Windows e placa NVIDIA (pensado para a RTX 3090), sem o
repositório e sem ajuda do Claude. O resultado é um MP4 em 4K, a 60 quadros por segundo e **sem som**: o som é gravado no
outro PC e alinhado depois.

A filmagem é quadro a quadro. O jogo desenha cada quadro no tempo que precisar, então uma máquina lenta demora mais, mas não
perde quadros. Por isso a janela parece em câmera lenta: é assim mesmo.

## O que você precisa

- Windows 10 ou 11, com o driver da NVIDIA atualizado.
- Internet na primeira vez: o Gradle baixa o Minecraft, o NeoForge e as bibliotecas. Não precisa de conta do Minecraft.
- 16 GB de memória ou mais.
- **40 GB livres** no disco. O clipe inteiro em 4K tem uns 23 GB.
- O pacote `horns-film.tar.gz` (108 MB). Ele está em `runs/film/pacote-3090/` no PC principal: leve por pendrive ou rede.

O pacote traz o código, os mods, o shader, as configurações e o mundo. Para gerar outro depois de mudar o código, no Git Bash
do PC principal: `bash tools/cloud-film/pack.sh runs/film/pacote-3090/horns-film.tar.gz`.

Todos os comandos abaixo são no **PowerShell**.

## 1. Instalar o Java 21 e o ffmpeg

```powershell
winget install -e --id EclipseAdoptium.Temurin.21.JDK
```

```powershell
winget install -e --id Gyan.FFmpeg
```

**Feche o PowerShell e abra outro**, para ele enxergar os programas. Depois confira:

```powershell
java -version
```

```powershell
ffmpeg -hide_banner -f lavfi -i testsrc2=s=3840x2160:r=60:d=1 -pix_fmt yuv444p -c:v hevc_nvenc -f null -
```

- O primeiro tem que mostrar a versão `21`.
- O segundo testa o codificador da placa em 4K. Tem que terminar com uma linha `frame=   60`, sem erro. Se reclamar da versão
  do driver, atualize o driver da NVIDIA.

## 2. Extrair o pacote

Use um caminho curto e sem espaços. Este exemplo supõe o pacote em Downloads:

```powershell
mkdir C:\horns
```

```powershell
tar -xzf "$HOME\Downloads\horns-film.tar.gz" -C C:\horns
```

```powershell
cd C:\horns
```

**Todos os próximos comandos são rodados dentro de `C:\horns`.** Se abrir outro PowerShell, repita o `cd`.

## 3. Deixar o jogo mudo

O som não entra no vídeo. Este comando evita que ele toque nas caixas, e vale só para esta janela do PowerShell:

```powershell
$env:ALSOFT_DRIVERS = "null"
```

## 4. Teste de 10 segundos

Faça sempre antes do clipe inteiro:

```powershell
.\targets\1.21.1\gradlew.bat -p targets\1.21.1 --no-daemon --console=plain :neoforge:runShowcase "-Prehearse=play fifth_symphony_movement" "-Ppictures=0" "-Psize=3840x2160" "-Pencoder=nvenc" "-Puntil=200" "-Pfilm=runs/film/teste.mp4"
```

Na primeira vez, baixar e compilar leva alguns minutos antes de a janela do jogo abrir. Depois tudo anda sozinho: o jogo abre
o mundo, monta a sala, filma e fecha.

**Enquanto a janela estiver aberta:**

- não minimize (o shader falha); pode deixar outra janela na frente;
- não clique nem mexa o mouse dentro do jogo;
- não deixe o PC dormir nem bloquear a tela.

As opções:

| Opção | O que faz |
|---|---|
| `-Psize=3840x2160` | Tamanho do vídeo. Não depende do monitor. Para 1080p, `1920x1080` |
| `-Pencoder=nvenc` | A placa NVIDIA codifica o vídeo. Sem ela, o processador faz isso (x264) e o 4K fica bem mais lento |
| `-Puntil=200` | Para depois de 200 ticks (10 s). Tire para filmar tudo |
| `-Pfilm=...` | Onde salvar. **Um arquivo com o mesmo nome é sobrescrito** |

## 5. Conferir o teste

```powershell
Select-String -Path runs\rehearsal\1.21.1\logs\latest.log -Pattern "OpenGL Renderer","Using shaderpack","Films ","Filmed ","film stops","No film"
```

Está certo se:

- `OpenGL Renderer` mostra a **RTX 3090**, e não um vídeo integrado;
- `Using shaderpack` mostra o ComplementaryReimagined;
- `Films 3840 x 2160 to ... with nvenc`;
- `Filmed 597 pictures in ... s, 0 of them repeated in 0 places, ffmpeg ended with 0`.

**Anote os segundos dessa última linha**: é a medida que vai para [medicoes-filmagem.md](medicoes-filmagem.md). Para estimar o
clipe inteiro, multiplique por 42. Na L4 do Colab este mesmo teste levou 17 s, o que dá uns 12 minutos
para o clipe inteiro.

O último quadro do teste pode mostrar outro lugar do mundo. É efeito do corte com `-Puntil`, pode ignorar.

## 6. Filmar o clipe inteiro

O mesmo comando, sem `-Puntil` e com outro nome:

```powershell
.\targets\1.21.1\gradlew.bat -p targets\1.21.1 --no-daemon --console=plain :neoforge:runShowcase "-Prehearse=play fifth_symphony_movement" "-Ppictures=0" "-Psize=3840x2160" "-Pencoder=nvenc" "-Pfilm=runs/film/clipe-4k.mp4"
```

Espere o jogo fechar e o PowerShell voltar a aceitar comandos. **O MP4 só abre depois disso**: o índice do arquivo é escrito no
fim, então fechar o jogo no meio estraga o vídeo.

## 7. Conferir o resultado

Repita o comando do passo 5. A linha final tem que dizer `Filmed 25128 pictures`, `0 of them repeated` e
`ffmpeg ended with 0`. Depois confira o arquivo:

```powershell
ffprobe -v error -select_streams v -show_entries "stream=codec_name,pix_fmt,width,height,nb_frames,duration" runs\film\clipe-4k.mp4
```

Esperado: `hevc`, `yuv444p`, 3840 x 2160, `nb_frames=25128` e `duration=418.800000`.

**O MP4 final é `C:\horns\runs\film\clipe-4k.mp4`.** Esse é o arquivo para levar ao PC principal. Para saber se a cópia chegou
inteira, rode isto nos dois computadores e compare o resultado:

```powershell
Get-FileHash runs\film\clipe-4k.mp4
```

### Uma cópia para assistir

O original guarda a cor completa (4:4:4), e muitos players não abrem isso ou travam. O VLC e o mpv costumam abrir. Para uma
cópia leve, que toca em qualquer lugar:

```powershell
ffmpeg -i runs\film\clipe-4k.mp4 -c:v hevc_nvenc -preset p5 -cq 22 -pix_fmt yuv420p -tag:v hvc1 runs\film\clipe-4k-assistir.mp4
```

Use a cópia só para ver. Para a edição, leve sempre o original.

## Se algo der errado

| Sintoma | O que fazer |
|---|---|
| `JAVA_HOME is set to an invalid directory` ou versão errada do Java | Rode `$env:JAVA_HOME = (Get-Item "C:\Program Files\Eclipse Adoptium\jdk-21*")[0].FullName` e tente de novo |
| `No film. Is ffmpeg installed?` no log | `ffmpeg -version` tem que funcionar no mesmo PowerShell. Abra um novo depois de instalar |
| `The film stops at picture ...` no log | O motivo está em `runs\film\<nome>.mp4.log`. Os mais comuns são driver antigo e disco cheio |
| O NVENC não funciona de jeito nenhum | Troque `-Pencoder=nvenc` por `-Pencoder=x264`. Sai igual, só demora mais |
| `OpenGL Renderer` mostra outra placa | Ligue o monitor na RTX 3090. Em Configurações > Sistema > Tela > Elementos gráficos, ponha o `java.exe` em alto desempenho |
| O Gradle termina com erro que cita `failed.txt` | Algo tirou a câmera do roteiro, quase sempre o mouse. Filme de novo |
| O jogo não fecha depois de `Rehearsal over` no log | Se a linha `Filmed ...` já apareceu, o vídeo está pronto. Pode fechar o jogo |
| Memória insuficiente | Feche o navegador e outros programas |

Para mandar um erro para análise, guarde `runs\rehearsal\1.21.1\logs\latest.log` e `runs\film\<nome>.mp4.log`.

## O que anotar para comparar

Processador, memória, versão do driver, segundos do teste de 10 s, segundos do clipe inteiro e tamanho do arquivo. Para ver a
carga da placa durante a filmagem, em outro PowerShell:

```powershell
nvidia-smi --query-gpu=utilization.gpu,utilization.encoder,power.draw,clocks.gr --format=csv -l 5
```

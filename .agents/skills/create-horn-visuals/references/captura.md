# Captura no cliente de desenvolvimento

Na raiz do projeto, use Java 21 e o wrapper local. Confira `runShowcase` e o source set de desenvolvimento em `targets/1.21.1/neoforge/build.gradle`. Se existir o cache local, use `$env:GRADLE_USER_HOME="$PWD\.gradle-create_horns"`. O [init script](../assets/review.gradle) inclui o [diretor temporário](../assets/HornReview.java) apenas no showcase da execução. Ele constrói um estúdio em Y 220 e fecha o cliente ao terminar.

Use somente uma cópia de um mundo descartável de desenvolvimento fechado. Se o exemplo não existir, crie um mundo plano de teste pelo cliente isolado. Nunca aponte o diretor para um save de uso real. Verifique ID e montagem em ShowcaseScenes e substitua as variáveis abaixo. Use `double` para dois blocos, `up` para montagem vertical e `wall` para a parede. A captura horizontal aponta ao norte. Escolha um nome novo para cada sessão.

```powershell
$original = 'ship_foghorn'
$id = "new_$original"
$mount = 'double'
$take = 'polimento01'
$world = 'build/honktest/saves/probe'
$skill = '.agents/skills/create-horn-visuals'
$dir = "build/horn-review/$id/$take"
if ($id -notmatch '^[a-z0-9_]+$' -or $take -notmatch '^[a-zA-Z0-9_-]+$' -or (Test-Path $dir) -or !(Test-Path "$world/level.dat")) {throw 'Confira ID, mundo e nome inédito da captura'}
New-Item -ItemType Directory "$dir/src","$dir/game/saves" -ErrorAction Stop | Out-Null
Copy-Item "$skill/assets/HornReview.java" "$dir/src/"
Copy-Item -LiteralPath $world -Destination "$dir/game/saves/review" -Recurse -ErrorAction Stop
@'
version:3955
renderDistance:4
simulationDistance:5
onboardAccessibility:false
pauseOnLostFocus:false
maxFps:60
fov:-0.8
soundCategory_master:0.02
bobView:false
enableVsync:false
clouds:false
'@ | Set-Content "$dir/game/options.txt" -Encoding ascii
```

Para diagnóstico sem prévia, use `$id = $original` e uma tomada própria. O diretor padrão captura um bloco por vez. Para comparar lado a lado, faça uma passagem adicional manualmente ou adapte apenas a cópia em `$dir/src`. Posicione as duas versões em paralelo, sem sobrepor as metades. Enquadre as duas e acione cada uma pela própria entidade de bloco. Registre qual está à esquerda em cada vista. Teste também os comandos no jogo.

```mcfunction
/give @s create_horns:<id>
/give @s create_horns:new_<id>
```

Ajuste apenas a cópia de HornReview.java em `$dir/src` se o objeto for pequeno, o suporte ocultar a traseira ou se o mecanismo exigir outros ângulos. Para montagem vertical, o topo mostra a boca. Em modelos de parede, use vista oblíqua para o encaixe. Os tempos padrão reproduzem a Ship Foghorn. Verifique a duração de cada fase antes de usar em outra horn, ajustando gatilhos, intervalos e encerramento juntos. O diretor usa CLICK para disparo único e HELD seguido de release para toque contínuo. O volume do cliente de teste fica baixo e positivo porque HornVoice pode antecipar transições com som inativo. Preserve o volume do sistema.

```powershell
.\targets\1.21.1\gradlew.bat -p targets/1.21.1 -I "$skill/assets/review.gradle" "-PreviewId=$id" "-PreviewMount=$mount" "-PreviewTake=$take" :neoforge:runShowcase
```

Verifique o log e os arquivos antes de aceitar o teste. O limite de espera também encerra o cliente se o mundo não carregar. Na configuração original, são dez vistas e quatro sequências de 110, 110, 100 e 100 quadros. A e B mostram os lados opostos, C e D aproximam os encaixes. A captura amostra um quadro por tick, não mede FPS. Inspecione a imagem inicial e os quadros em movimento para detectar travamentos ou peças cortadas.

```powershell
$frames = "$dir/game/screenshots"
$out = "runs/$id-review/$take"
New-Item -ItemType Directory $out -ErrorAction Stop | Out-Null
Get-ChildItem $frames -Filter '*.png' | Where-Object Name -NotMatch '^[A-D][0-9]+\.png$' | Copy-Item -Destination $out
ffmpeg -v error -n -framerate 20 -i "$frames/A%d.png" -framerate 20 -i "$frames/B%d.png" -framerate 20 -i "$frames/C%d.png" -framerate 20 -i "$frames/D%d.png" -filter_complex "[0:v][1:v][2:v][3:v]concat=n=4:v=1:a=0[v]" -map "[v]" -c:v libx264 -crf 14 -preset fast -pix_fmt yuv420p -movflags +faststart "$out/ciclo.mp4"
ffprobe -v error -show_entries stream=width,height,nb_frames,duration "$out/ciclo.mp4"
```

O vídeo padrão tem 420 quadros, 21 s e nenhuma faixa sonora. Copie os PNGs de evidência para a pasta de saída antes de limpar o build. Organize uma galeria local com imagens originais, legendas por ângulo e links para o ciclo. Registre a montagem, as opções e qualquer ajuste de câmera necessário para repetir o teste.

# Media kit

Gera o hero e as quatro seções (`Light`, `Medium`, `Heavy`, `Colossal`) da página do mod a partir dos modelos do próprio repositório. Não roda o jogo nem altera o mod.

## Pré-requisitos

- Node 22 ou mais novo no `PATH`.
- O motor [`mc-mods-media-kit`](https://github.com/radaeli-mc-mods/mc-mods-media-kit) clonado, com `npm ci` executado nele.
- Chromium do Playwright: `npx playwright install chromium`, dentro do motor.

O mod não tem `node_modules` próprio: todas as dependências vêm do motor.

O commit do motor usado em cada render fica em `tools/media-kit/assets/renders/provenance.json`.

## Onde o motor é procurado

1. `MEDIA_KIT_HOME`, se definido. Um valor sem `cli.mjs` é erro, sem tentar os demais.
2. `../mc-mods-media-kit/`, ao lado deste repositório.
3. `../media-kit/`, ao lado deste repositório.

## Comandos

Na raiz do repositório:

```sh
node tools/media-kit/cli.mjs prepare-assets   # 16 renders + provenance.json
node tools/media-kit/render-title.mjs         # título com as duas horns (precisa de videos/public/anim)
node tools/media-kit/cli.mjs render --all     # 5 PNGs + preview.html
node tools/media-kit/verify.mjs               # critérios de aceite
```

Em máquina sem GPU (servidor, CI), use WebGL por software:

```sh
export MEDIA_KIT_GL=swiftshader
```

## Arquivos

| Caminho | Conteúdo |
| --- | --- |
| `tools/media-kit/manifests/media-kit.json` | Textos, lineup do hero e receitas dos renders |
| `tools/media-kit/theme/` | Tema próprio do mod (derivado do `pastel` do motor): título em imagem no hero e seções sem cabeçalho, com o mesmo fundo creme |
| `tools/media-kit/render-title.mjs` | Compõe o título com a Scooter Horn e a Bulb Horn atrás, na mesma posição de repouso da intro do vídeo |
| `docs/gallery/horns_&_whistles_horns.png` | Essa composição em tamanho cheio, para usar em outros lugares |
| `tools/media-kit/assets/title.png` | A mesma composição com 1400 px de largura, usada no hero |
| `tools/media-kit/assets/renders/` | Renders transparentes (1024×1024) e proveniência |
| `docs/gallery/media-kit/` | `hero.png`, `light.png`, `medium.png`, `heavy.png`, `colossal.png` e `preview.html` |

Depois de mudar um modelo ou uma textura, rode os três comandos de novo e versione o resultado.

## Buzina nova

1. Inclua a receita em `blockAssets`. Buzinas com a boca para cima no inventário (apitos, Dual Truck, Bike Bell) usam `"view": { "rotation": [120, 0, 135] }`.
2. Inclua o cartão na seção do tier dela. `columns` diz quantos cartões cabem por linha (3 se omitido), e a última linha incompleta fica centralizada.
3. Atualize o total no texto do hero e, em `verify.mjs`, o número de receitas, `PANELS` e a altura da seção.

## Variante `pt_br`

O idioma principal é `en_us` e nenhum arquivo `pt_br` é versionado até existir um texto aprovado. Para gerar uma variante local, crie um arquivo de substituições fora do repositório, só com os campos que mudam:

```json
{
  "sections": {
    "hero": { "description": "...", "aside": "..." }
  }
}
```

```sh
node tools/media-kit/cli.mjs render --all \
  --overrides /caminho/pt_br.json \
  --output-dir docs/gallery/media-kit/pt_br
```

Não faça commit de `docs/gallery/media-kit/pt_br/`. O `verify.mjs` confere apenas a versão `en_us`.

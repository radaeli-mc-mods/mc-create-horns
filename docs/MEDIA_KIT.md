# Media kit

Gera o hero e as quatro seções (`Light`, `Medium`, `Heavy`, `Colossal`) da página do mod a partir dos modelos do próprio repositório. Não roda o jogo nem altera o mod.

## Pré-requisitos

- Node 22 ou mais novo no `PATH`.
- O motor [`mc-mods-media-kit`](https://github.com/radaeli-mc-mods/mc-mods-media-kit) clonado, com `npm ci` executado nele.
- Chromium do Playwright: `npx playwright install chromium`, dentro do motor.

O mod não tem `node_modules` próprio: todas as dependências vêm do motor.

### Dependência temporária

Até o merge da [PR #1 do motor](https://github.com/radaeli-mc-mods/mc-mods-media-kit/pull/1), o checkout precisa estar na branch `feat/pastel-theme-and-mod-resources` (tema `pastel` e renders a partir de `src/main/resources`). Depois do merge, basta o `main`. O commit do motor usado em cada render fica em `tools/media-kit/assets/renders/provenance.json`.

## Onde o motor é procurado

1. `MEDIA_KIT_HOME`, se definido. Um valor sem `cli.mjs` é erro, sem tentar os demais.
2. `../mc-mods-media-kit/`, ao lado deste repositório.
3. `../media-kit/`, ao lado deste repositório.

## Comandos

Na raiz do repositório:

```sh
node tools/media-kit/cli.mjs prepare-assets   # 12 renders + provenance.json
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
| `tools/media-kit/manifests/media-kit.json` | Textos, cores por seção e receitas dos renders |
| `tools/media-kit/assets/renders/` | Renders transparentes (1024×1024) e proveniência |
| `docs/gallery/media-kit/` | `hero.png`, `light.png`, `medium.png`, `heavy.png`, `colossal.png` e `preview.html` |

Depois de mudar um modelo ou uma textura, rode os três comandos de novo e versione o resultado.

## Variante `pt_br`

O idioma principal é `en_us` e nenhum arquivo `pt_br` é versionado até existir um texto aprovado. Para gerar uma variante local, crie um arquivo de substituições fora do repositório, só com os campos que mudam:

```json
{
  "sections": {
    "light": { "title": "Leves", "description": "..." }
  }
}
```

```sh
node tools/media-kit/cli.mjs render --all \
  --overrides /caminho/pt_br.json \
  --output-dir docs/gallery/media-kit/pt_br
```

Não faça commit de `docs/gallery/media-kit/pt_br/`. O `verify.mjs` confere apenas a versão `en_us`.

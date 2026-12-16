# Create Horns

Reusable minimal project foundation for NeoForge 21.1.236 and Minecraft 1.21.1.

## Start a new project

1. Copy this folder to a new project directory, including `.github/`.
2. Update the project values in `gradle.properties` (`mod_id`, name, version,
   package, authors, description, and license).
3. Rename `src/main/java/com/radaeli/create_horns/neoforge/CreateHornsMod.java` and
   its package to match the new mod ID.
4. Update the `MOD_ID` constant and the labels in `.vscode/tasks.json`.
5. Set `rootProject.name` in `settings.gradle`.
6. Fill in `.github/mod-pipeline.json` (see [Pipeline settings](#pipeline-settings)).

The resource metadata is expanded from `gradle.properties` during the build.
The Java entry point is intentionally the only source file; add gameplay code
after the project identity has been replaced.

## Development

- Build: `./gradlew build` (Windows: `gradlew.bat build`)
- Run client: `./gradlew runClient` (Windows: `gradlew.bat runClient`)
- VS Code: use `Create Horns: Build` or `Create Horns: Run NeoForge Client` from
  the task runner.

Page art (hero and showcase images) is documented in [docs/MEDIA_KIT.md](docs/MEDIA_KIT.md) (Portuguese).

## CI and releases

The workflows in `.github/workflows` only call the shared pipelines in
[`radaeli-mc-mods/mc-ci`](https://github.com/radaeli-mc-mods/mc-ci):

| Workflow      | Trigger                       | What it does                                                                                              |
| ------------- | ----------------------------- | --------------------------------------------------------------------------------------------------------- |
| `ci.yml`      | Pull requests, manual run     | Runs the configured checks, builds every target and previews the release. Jars are kept for seven days.   |
| `tag.yml`     | Push to `main`                | Creates the annotated tag `v<mod_version>` when `mod_version` changed and that tag does not exist yet.    |
| `release.yml` | Push of a `v*` tag            | Builds the targets, waits for approval of the `curseforge` environment and uploads the jars to CurseForge. |

`dependabot.yml` checks for GitHub Actions updates weekly. The pipeline does not
create GitHub Releases.

### Pipeline settings

The values in `.github/mod-pipeline.json` are placeholders. JSON has no
comments and the schema rejects extra keys, so use this table to find what to
fill in:

| Field                      | Template value                          | What to put there                                                                                                                                              |
| -------------------------- | --------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `displayName`              | `REPLACE_ME Create Horns`                | **Required.** The mod name used in CurseForge file titles.                                                                                                     |
| `curseforge.projectId`     | `"0"`                                   | **Required.** The numeric CurseForge project ID, as a string of digits (for example `"123456"`), not the slug. `"0"` passes validation, so replace it yourself. |
| `targets[].files`          | `build/libs/create_horns-neoforge-*.jar`  | **Required.** Replace `create_horns` with your `mod_id`.                                                                                                         |
| `targets[].dependencies`   | `[]`                                    | One entry per CurseForge dependency, such as `"r-ui-lib(required)"` or `"jei(optional)"`. Keep `[]` if there are none.                                         |
| `curseforge.releaseType`   | `auto`                                  | `auto`, `alpha`, `beta` or `release`. See the note on the release channel below.                                                                               |
| `checks`                   | `["test"]`                              | Gradle tasks to run before releasing and on pull requests.                                                                                                     |
| `java`, `targets[]` others | Java 21, NeoForge, Minecraft 1.21.1     | Change only if you change the toolchain or add targets.                                                                                                        |

**Release channel:** as of December 2026, the release workflow on `mc-ci`'s
`main` branch does not apply `releaseType`. It reuses the channel of the latest
file in the CurseForge project, which needs the optional `CURSEFORGE_API_KEY`
secret, and otherwise publishes as beta. `mod_version` must be a semantic
version such as `0.1.0` or `0.2.0-beta.1`.

Each target must produce exactly one primary jar. The `-sources` jar that this
build also produces matches the same glob and is uploaded as an additional file.

With `mc-ci` checked out next to the new project, validate the file from the
project root:

```
python ../mc-ci/scripts/config.py
```

It prints the parsed settings, or `Invalid pipeline config` with the reason.

### Repository setup

Do this once for each new GitHub repository, before the first release:

- Create it as a public repository in `radaeli-mc-mods`, with `main` as the
  default branch.
- Give it access to the release GitHub App (Contents read/write), the
  organization variable `RELEASE_APP_ID` and the organization secrets
  `RELEASE_APP_PRIVATE_KEY` and `CURSEFORGE_TOKEN` (plus `CURSEFORGE_API_KEY`,
  if you want the release channel read from CurseForge).
- Create a `curseforge` environment with a required reviewer and a custom
  deployment policy that allows tags matching `v*`.
- Optionally protect the branch and the `v*` tags with
  `mc-ci/scripts/configure-rulesets.sh`, after the first pull request shows the
  name of the aggregate `result` check.

The workflow files are already here, so `mc-ci/scripts/onboard-repo.sh --apply`
refuses to run on a copy of this boilerplate; create the environment manually.
Jar dependencies that exist only on your machine are not available on GitHub
runners: commit them or resolve them from a repository.

### Releasing

1. Set `mod_version` in `gradle.properties`.
2. Add the notes under a `## [x.y.z]` heading in `CHANGELOG.md`. Without them,
   the release falls back to a compare link when one is available.
3. Merge into `main`. The tag is created from the version change, and the tag
   starts the release.
4. Approve the `curseforge` deployment.

The push that creates `main` never creates a tag. To release the version already
in the first commit, push its tag yourself (if tag rulesets are active, this
needs an organization admin):

```
git tag -a v0.1.0 -m "Release v0.1.0"
git push origin v0.1.0
```

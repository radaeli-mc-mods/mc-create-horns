# Create: Horns & Whistles — Agent Guidelines

- **Layout** ([details](docs/multiloader-plan.md))**:** `common/` is code without Minecraft, `shared/` is mod code and assets that compile on every target without loader types, and `targets/<minecraft>/<loader>/` holds the rest. Each target is a Gradle build of its own; run one directly with `.\targets\1.21.1\gradlew.bat -p targets\1.21.1 :neoforge:runClient` (or `:neoforge:test --tests <Class>`).
- **1.20.1:** the classes both loaders share are in `targets/1.20.1/src/main`, and its tests are GameTests in `targets/1.20.1/src/gameTest`, run by `:forge:runGameTestServer` and `:fabric:runGameTestServer`. Its recipes, loot tables and tags are converted from the ones of 1.21.1 by `prepareSharedResources`: edit only those. On `:forge:runClient`, contraptions only show with `/flywheel backend flywheel:off`.
- **Testing & Regression (Mandatory):** Follow [testing-and-regression.md](.agents/rules/testing-and-regression.md) for all code, asset, config, and compat changes. New features and bugfixes must include automated JUnit 5 tests and update [matriz-regressao.md](docs/matriz-regressao.md).
- **Shared Test Harnesses:** Reuse `TestWorldHarness`, `ClientTestHarness`, and `ConfigTestSupport` in `targets/1.21.1/neoforge/src/test/java/com/radaeli/create_horns/testutil/`, and `PacketCapture` and `PacketSamples` in `shared/src/test/`, which every target compiles. A GameTest of 1.20.1 is a scenario registered in `HornGameTests`, written with `Scene` (place, time, configuration) and `TestPlayer` (someone whose packets go through the loader), and named after the matrix IDs it covers. One that changes the configuration needs a batch of its own. What only shows on a client (drawing, sound, screens, keys, poses) is a scenario in `ClientScenarios`, written with `Game`, which runs each step on the thread it belongs to.
- **Verification Profiles (Windows PowerShell with local Gradle home `$env:GRADLE_USER_HOME = "$PWD\.gradle-create_horns"`):**
  - Ferrovia (all mods): `.\gradlew :common:check check-neoforge-1.21.1`
  - Voo (no Loconautics): `.\gradlew check-neoforge-1.21.1-flight`
  - Base (Create only): `.\gradlew check-neoforge-1.21.1-base`
  - Forge and Fabric 1.20.1: `.\gradlew check-forge-1.20.1 check-fabric-1.20.1`
  - Client of 1.20.1 (opens a window for about 2 minutes per loader, silent): `.\gradlew client-forge-1.20.1 client-fabric-1.20.1`
  - Every target, tested, built and inspected, without the client scenarios: `.\gradlew buildAll`
- **Project Skills:**
  - Audio / SFX & timings: [.agents/skills/create-horn-sfx/SKILL.md](.agents/skills/create-horn-sfx/SKILL.md)
  - **Every steam, compressed air or whistle horn must sound full of flowing air**, like the current `steam_chime_whistle`: see [Full of air](tools/audio/synth/README.md#full-of-air) and check with `node tools/audio/synth/air.mjs`.
  - Models, partials, animations & visual inspection: [.agents/skills/create-horn-visuals/SKILL.md](.agents/skills/create-horn-visuals/SKILL.md)

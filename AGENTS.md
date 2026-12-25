# Create: Horns & Whistles — Agent Guidelines

- **Layout:** `common/` is code without Minecraft, `shared/` is mod code and assets that compile on every target without loader types, and `targets/<minecraft>/<loader>/` holds the rest. Each target is a Gradle build of its own; run one directly with `.\targets\1.21.1\gradlew.bat -p targets\1.21.1 :neoforge:runClient` (or `:neoforge:test --tests <Class>`).
- **Testing & Regression (Mandatory):** Follow [testing-and-regression.md](.agents/rules/testing-and-regression.md) for all code, asset, config, and compat changes. New features and bugfixes must include automated JUnit 5 tests and update [matriz-regressao.md](docs/matriz-regressao.md).
- **Shared Test Harnesses:** Reuse `TestWorldHarness`, `ClientTestHarness`, `ConfigTestSupport`, and `PacketCapture` in `targets/1.21.1/neoforge/src/test/java/com/radaeli/create_horns/testutil/`.
- **Verification Profiles (Windows PowerShell with local Gradle home `$env:GRADLE_USER_HOME = "$PWD\.gradle-create_horns"`):**
  - Ferrovia (all mods): `.\gradlew :common:check check-neoforge-1.21.1`
  - Voo (no Loconautics): `.\gradlew check-neoforge-1.21.1-flight`
  - Base (Create only): `.\gradlew check-neoforge-1.21.1-base`
  - Every target, tested, built and inspected: `.\gradlew buildAll`
- **Project Skills:**
  - Audio / SFX & timings: [.agents/skills/create-horn-sfx/SKILL.md](.agents/skills/create-horn-sfx/SKILL.md)
  - Models, partials, animations & visual inspection: [.agents/skills/create-horn-visuals/SKILL.md](.agents/skills/create-horn-visuals/SKILL.md)

# Create: Horns & Whistles — Agent Guidelines

- **Testing & Regression (Mandatory):** Follow [testing-and-regression.md](.agents/rules/testing-and-regression.md) for all code, asset, config, and compat changes. New features and bugfixes must include automated JUnit 5 tests and update [matriz-regressao.md](docs/matriz-regressao.md).
- **Shared Test Harnesses:** Reuse `TestWorldHarness`, `ClientTestHarness`, `ConfigTestSupport`, and `PacketCapture` in `src/test/java/com/radaeli/create_horns/testutil/`.
- **Verification Profiles (Windows PowerShell with local Gradle home `$env:GRADLE_USER_HOME = "$PWD\.gradle-create_horns"`):**
  - Ferrovia (all mods): `.\gradlew test`
  - Voo (no Loconautics): `.\gradlew test -PnoLoconautics`
  - Base (Create only): `.\gradlew test -PnoSable`
  - Production JAR build: `.\gradlew build`
- **Project Skills:**
  - Audio / SFX & timings: [.agents/skills/create-horn-sfx/SKILL.md](.agents/skills/create-horn-sfx/SKILL.md)
  - Models, partials, animations & visual inspection: [.agents/skills/create-horn-visuals/SKILL.md](.agents/skills/create-horn-visuals/SKILL.md)

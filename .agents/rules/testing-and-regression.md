# Testing & Regression Guidelines

Every engineering change in **Create: Horns & Whistles** must ship with automated JUnit 5 tests and pass the regression suite before completion.

## Mandatory Test Requirements

1. **New Features & Mechanics**: Add automated tests covering the happy path, boundary/edge cases, and failure/cleanup paths (e.g., server stop, entity/block removal, disconnect, timeout).
2. **Bug Fixes**: Write a regression test that reproduces the exact failure condition first, verify it fails without the fix, and keep it in the suite.
3. **Catalog, Assets, Audio & Models**: A new horn goes in the block tag `create_horns:horns`, which is what lets Loconautics panels be bound to it (`LoconauticsPanelTest`). Any change to `HornDefinitions`, recipes, blockstates, models, partials, textures, loot tables, `.ogg` sounds, `sounds.json`, or `en_us`/`pt_br` lang files must pass `DistributionAndCatalogTest` and `ResourceAndRecipeIntegrityTest` (including exact-case JAR path checks and 45 `horn × note` state-machine transitions in `HornServiceLifecycleTest`).
4. **Configuration & World Effects**: Any new config key or override must be tested via `ConfigTestSupport` (including reload cache invalidation and disable flags).
5. **Network & Compat**: Any new `CustomPacketPayload` must have a `FriendlyByteBuf` round-trip test (`PacketCapture.roundTrip`) verifying full buffer consumption (`readableBytes() == 0`).
6. **Optional Mod Compatibility**: Tests for optional mods (`sable`, `aeronautics_bundled`, `loconautics`, or future integrations) must **never** reference optional-mod types in class fields or method signatures; keep them inside method bodies and guard execution with `Assumptions.assumeTrue(ModList.get().isLoaded("<modid>"))`.
7. **Server/Common Purity**: Server, common, and compat classes must never reference client-only classes (`net.minecraft.client.*` or `com.radaeli.create_horns.client.*`), enforced automatically via ASM in `DistributionAndCatalogTest` (`DIST-02`).
8. **State Isolation**: Always reset global and config state in `@AfterEach` using `TestWorldHarness.resetGlobalState()`, `ConfigTestSupport.resetAll()`, `PacketCapture.close()`, and `ClientTestHarness.close()`.
9. **Matrix Sync**: Update `docs/matriz-regressao.md` whenever new subsystems, horns, or regression scenarios are added.

## Verification Profiles

On Windows PowerShell (when `.gradle` in user home is restricted), set the local Gradle cache first:
```powershell
$env:GRADLE_USER_HOME = "$PWD\.gradle-create_horns"
```

Run the relevant profiles before finishing:
- **Ferrovia (all mods — default):** `.\gradlew :common:check check-neoforge-1.21.1` (must finish with 0 failures and 0 skipped).
- **Voo (Sable + Aeronautics, no Loconautics):** `.\gradlew check-neoforge-1.21.1-flight` (0 failures; only `LoconauticsCompatTest` and `LoconauticsPanelTest` skipped).
- **Base (Create only):** `.\gradlew check-neoforge-1.21.1-base` (0 failures; only `SableCompatTest`, `LoconauticsCompatTest` and `LoconauticsPanelTest` skipped).
- **Client of 1.20.1:** `.\gradlew client-forge-1.20.1 client-fabric-1.20.1` (0 failures) for any change to client code, models, sounds, or to what a loader connects. It plays `ClientScenarios` in a real client.
- **Full artifact build:** `.\gradlew buildAll` (tests, builds and inspects the JAR of every target with `tools/verify-jar.mjs`).
- **One class while working:** `.\targets\1.21.1\gradlew.bat -p targets\1.21.1 :neoforge:test --tests <Class>`

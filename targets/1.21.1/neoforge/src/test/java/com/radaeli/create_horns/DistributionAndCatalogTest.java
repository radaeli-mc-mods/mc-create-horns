package com.radaeli.create_horns;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.content.HandheldHornItem;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.registry.ModBlockEntities;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.registry.ModCreativeTabs;
import com.radaeli.create_horns.registry.ModItems;
import com.radaeli.create_horns.registry.ModSounds;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Covers matrix IDs DIST-01, DIST-02, and CAT-01.
 */
class DistributionAndCatalogTest {
    private static final Pattern UNEXPANDED_PLACEHOLDER = Pattern.compile("\\$\\{[^}]+}");

    private record ExpectedHorn(
            String id, HornTier tier, int maxDistance, float volume,
            float[] oldPitches, AudioMode mode, int t1, int t2, int t3,
            boolean handheld, HornMultiblock multiblock, boolean muffled) {}

    private static final List<ExpectedHorn> EXPECTED_CATALOG = List.of(
            new ExpectedHorn("bike_bell", HornTier.LIGHT, 24, 0.4f, new float[]{0.89f, 1.0f, 1.12f}, AudioMode.ONESHOT, 19, 9, 0, true, HornMultiblock.SINGLE, false),
            new ExpectedHorn("bulb_horn", HornTier.LIGHT, 28, 0.425f, new float[]{0.84f, 1.0f, 1.19f}, AudioMode.ONESHOT, 10, 10, 0, true, HornMultiblock.SINGLE, false),
            new ExpectedHorn("scooter_beep", HornTier.LIGHT, 32, 0.425f, new float[]{0.89f, 1.0f, 1.12f}, AudioMode.THREE_PART, 6, 6, 8, false, HornMultiblock.SINGLE, false),
            new ExpectedHorn("klaxon_horn", HornTier.MEDIUM, 64, 0.54f, new float[]{0.89f, 1.0f, 1.12f}, AudioMode.THREE_PART, 7, 8, 14, false, HornMultiblock.SINGLE, false),
            new ExpectedHorn("car_dual_horn", HornTier.MEDIUM, 72, 0.552f, new float[]{0.89f, 1.0f, 1.12f, 1.26f}, AudioMode.THREE_PART, 5, 8, 8, false, HornMultiblock.SINGLE, false),
            new ExpectedHorn("brass_bugle", HornTier.MEDIUM, 80, 0.57f, new float[]{0.84f, 1.0f, 1.19f, 1.33f}, AudioMode.THREE_PART, 10, 8, 15, false, HornMultiblock.SINGLE, false),
            new ExpectedHorn("truck_airhorn", HornTier.HEAVY, 160, 0.71f, new float[]{0.79f, 0.89f, 1.0f, 1.12f}, AudioMode.THREE_PART, 8, 10, 19, false, HornMultiblock.SINGLE, false),
            new ExpectedHorn("diesel_train_horn", HornTier.HEAVY, 200, 0.71f, new float[]{0.79f, 0.89f, 1.0f, 1.12f, 1.26f}, AudioMode.THREE_PART, 9, 12, 31, false, HornMultiblock.SINGLE, false),
            new ExpectedHorn("steam_chime_whistle", HornTier.HEAVY, 192, 0.71f, new float[]{0.75f, 0.89f, 1.0f, 1.19f}, AudioMode.THREE_PART, 14, 12, 45, false, HornMultiblock.SINGLE, false),
            new ExpectedHorn("ship_foghorn", HornTier.COLOSSAL, 384, 1f, new float[]{0.84f, 1.0f, 1.19f}, AudioMode.THREE_PART, 16, 24, 39, false, HornMultiblock.TWO_BLOCK, false),
            new ExpectedHorn("airship_tyfon", HornTier.COLOSSAL, 448, 1f, new float[]{0.84f, 1.0f, 1.19f}, AudioMode.THREE_PART, 9, 24, 53, false, HornMultiblock.TWO_BLOCK, false),
            new ExpectedHorn("submarine_klaxon", HornTier.COLOSSAL, 320, 1f, new float[]{0.84f, 1.0f, 1.19f}, AudioMode.THREE_PART, 10, 16, 25, false, HornMultiblock.SINGLE, true),
            new ExpectedHorn("jericho_siren", HornTier.HEAVY, 192, 0.71f, new float[]{0.84f, 1.0f, 1.19f}, AudioMode.THREE_PART, 40, 10, 55, false, HornMultiblock.SINGLE, false),
            new ExpectedHorn("ocean_liner_whistle", HornTier.HEAVY, 192, 0.71f, new float[]{0.84f, 1.0f, 1.19f}, AudioMode.THREE_PART, 22, 20, 29, false, HornMultiblock.SINGLE, false),
            new ExpectedHorn("british_whistle", HornTier.HEAVY, 192, 0.71f, new float[]{0.84f, 1.0f, 1.19f}, AudioMode.THREE_PART, 16, 12, 13, false, HornMultiblock.SINGLE, false)
    );

    static Path modJarPath() {
        String prop = System.getProperty("create_horns.modJar");
        assertNotNull(prop, "create_horns.modJar system property must be set by Gradle");
        Path path = Path.of(prop);
        assertTrue(Files.isRegularFile(path), () -> "Production JAR not found at " + path);
        return path;
    }

    @Test
    @DisplayName("DIST-01: Production JAR metadata, enum extensions, mixins, and exclusions")
    void dist01ProductionJarIntegrity() throws IOException {
        try (JarFile jar = new JarFile(modJarPath().toFile())) {
            // 1. neoforge.mods.toml
            JarEntry tomlEntry = jar.getJarEntry("META-INF/neoforge.mods.toml");
            assertNotNull(tomlEntry, "META-INF/neoforge.mods.toml missing");
            String toml = readString(jar, tomlEntry);
            assertFalse(UNEXPANDED_PLACEHOLDER.matcher(toml).find(), "Unexpanded placeholder in neoforge.mods.toml");
            assertTrue(toml.contains("modId=\"create_horns\""), "modId missing in neoforge.mods.toml");
            assertTrue(toml.contains("enumExtensions=\"META-INF/enumextensions.json\""), "enumExtensions missing");
            assertTrue(toml.contains("config=\"create_horns.loconautics.mixins.json\""), "mixin config missing");
            for (String dep : List.of("neoforge", "minecraft", "create", "sable", "aeronautics_bundled", "loconautics")) {
                assertTrue(toml.contains("modId=\"" + dep + "\""), "Dependency missing: " + dep);
            }

            // 2. enumextensions.json
            JarEntry enumEntry = jar.getJarEntry("META-INF/enumextensions.json");
            assertNotNull(enumEntry, "META-INF/enumextensions.json missing");
            JsonObject enumJson = JsonParser.parseString(readString(jar, enumEntry)).getAsJsonObject();
            JsonArray entries = enumJson.getAsJsonArray("entries");
            assertFalse(entries.isEmpty());
            for (JsonElement el : entries) {
                JsonObject params = el.getAsJsonObject().getAsJsonObject("parameters");
                String cls = params.get("class").getAsString() + ".class";
                assertNotNull(jar.getJarEntry(cls), "EnumExtension target class missing in JAR: " + cls);
            }

            // 3. Mixin config & referenced mixin classes
            JarEntry mixinEntry = jar.getJarEntry("create_horns.loconautics.mixins.json");
            assertNotNull(mixinEntry, "create_horns.loconautics.mixins.json missing");
            JsonObject mixinJson = JsonParser.parseString(readString(jar, mixinEntry)).getAsJsonObject();
            String pkg = mixinJson.get("package").getAsString().replace('.', '/');
            for (JsonElement m : mixinJson.getAsJsonArray("mixins")) {
                String cls = pkg + "/" + m.getAsString() + ".class";
                assertNotNull(jar.getJarEntry(cls), "Mixin class missing in JAR: " + cls);
            }

            assertNotNull(jar.getJarEntry("META-INF/accesstransformer.cfg"), "PulseLock needs the access transformer");

            // 4. Exclusions: no showcase, tests, or bundled third-party mods
            Enumeration<JarEntry> all = jar.entries();
            while (all.hasMoreElements()) {
                String name = all.nextElement().getName();
                assertFalse(name.startsWith("com/radaeli/create_horns/showcase/"), "Showcase leaked into JAR: " + name);
                assertFalse(name.contains("/new_") || name.contains("create_horns_synth"), "Copy of a horn left in the JAR: " + name);
                assertFalse(name.startsWith("assets/create_horns_showcase/"), "Showcase assets leaked into JAR: " + name);
                assertFalse(name.endsWith("Test.class"), "Test class leaked into JAR: " + name);
                assertFalse(name.startsWith("com/simibubi/create/"), "Create leaked into JAR: " + name);
                assertFalse(name.startsWith("dev/ryanhcode/sable/"), "Sable leaked into JAR: " + name);
                assertFalse(name.startsWith("com/lycoris/loconautics/"), "Loconautics leaked into JAR: " + name);
            }
        }
    }

    @Test
    @DisplayName("DIST-02: Mod bootstrap, optional compat resolvers, and server/common class purity")
    void dist02BootstrapAndDedicatedServerPurity() throws IOException {
        assertTrue(ModList.get().isLoaded(CreateHorns.MOD_ID));
        assertNotNull(PositionResolvers.get(HornSource.BLOCK));
        assertNotNull(PositionResolvers.get(HornSource.ENTITY));
        assertNotNull(PositionResolvers.get(HornSource.FIXED));
        assertNotNull(PositionResolvers.get(ContraptionHorns.CONTRAPTION));
        assertNotNull(PositionResolvers.get(ContraptionHorns.CARRIAGE));

        ResourceLocation sableKind = CreateHorns.id("sable_block");
        if (ModList.get().isLoaded("sable")) {
            assertNotNull(PositionResolvers.get(sableKind), "Sable resolver must be registered when sable is loaded");
        } else {
            assertNull(PositionResolvers.get(sableKind), "Sable resolver must not be registered without sable");
        }

        List<String> clientLeaks = new ArrayList<>();
        try (JarFile jar = new JarFile(modJarPath().toFile())) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (!name.endsWith(".class") || !name.startsWith("com/radaeli/create_horns/")) continue;
                if (name.startsWith("com/radaeli/create_horns/client/")) continue;
                boolean isNetwork = name.equals("com/radaeli/create_horns/network/HornNetwork.class");
                try (InputStream in = jar.getInputStream(entry)) {
                    ClassReader reader = new ClassReader(in);
                    reader.accept(new ClassVisitor(Opcodes.ASM9) {
                        @Override
                        public void visit(int version, int access, String clsName, String sig, String superName, String[] ifaces) {
                            checkRef(name, superName);
                            if (ifaces != null) for (String i : ifaces) checkRef(name, i);
                        }

                        @Override
                        public FieldVisitor visitField(int access, String fName, String desc, String sig, Object val) {
                            checkRef(name, desc);
                            return null;
                        }

                        @Override
                        public MethodVisitor visitMethod(int access, String mName, String desc, String sig, String[] ex) {
                            checkRef(name, desc);
                            if (isNetwork && (access & Opcodes.ACC_SYNTHETIC) != 0) return null;
                            return new MethodVisitor(Opcodes.ASM9) {
                                @Override
                                public void visitTypeInsn(int opcode, String type) { checkRef(name, type); }
                                @Override
                                public void visitFieldInsn(int opcode, String owner, String fName, String fDesc) {
                                    checkRef(name, owner);
                                    checkRef(name, fDesc);
                                }
                                @Override
                                public void visitMethodInsn(int opcode, String owner, String mName2, String mDesc, boolean itf) {
                                    checkRef(name, owner);
                                    checkRef(name, mDesc);
                                }
                            };
                        }

                        private void checkRef(String ownerClass, String target) {
                            if (target == null) return;
                            if (target.contains("net/minecraft/client/") || target.contains("com/radaeli/create_horns/client/")) {
                                clientLeaks.add(ownerClass + " -> " + target);
                            }
                        }
                    }, 0);
                }
            }
        }
        assertTrue(clientLeaks.isEmpty(), () -> "Server/common classes reference client-only types: " + clientLeaks);
    }

    @Test
    @DisplayName("CAT-01: All 15 horn definitions, blocks, items, block entity, creative tab, and intermediates")
    void cat01CatalogCompletenessAndAccuracy() {
        assertEquals(15, HornRegistry.catalog().size());
        int prototypes = 1;
        assertEquals(15 + prototypes, HornRegistry.all().size());
        assertEquals(15 + prototypes, ModBlocks.all().size());
        assertEquals(15 + prototypes, ModItems.hornItems().size());
        assertNotNull(ModCreativeTabs.MAIN.get());

        // Distinct sequenced-assembly intermediate items
        Item incTruck = BuiltInRegistries.ITEM.get(CreateHorns.id("incomplete_truck_airhorn"));
        Item incSub = BuiltInRegistries.ITEM.get(CreateHorns.id("incomplete_submarine_klaxon"));
        assertNotNull(incTruck);
        assertNotNull(incSub);
        assertNotEquals(BuiltInRegistries.ITEM.getKey(incTruck), BuiltInRegistries.ITEM.getKey(incSub));

        for (ExpectedHorn exp : EXPECTED_CATALOG) {
            ResourceLocation id = CreateHorns.id(exp.id());
            HornDefinition def = HornRegistry.get(id);
            assertNotNull(def, "Missing horn definition: " + id);
            assertEquals(exp.tier(), def.tier(), exp.id());
            assertEquals(exp.maxDistance(), def.maxDistance(), exp.id());
            assertEquals(exp.volume(), def.volume(), 0.0001f, exp.id());
            assertTrue(def.isTunable(), exp.id());
            assertEquals(HornTuning.DEFAULT.encode(), def.defaultNote(), exp.id());
            // CAT-06: a note saved before the tuning becomes the closest one of the scale
            for (int i = 0; i < exp.oldPitches().length; i++) {
                CompoundTag old = new CompoundTag();
                old.putInt("Note", i);
                HornTuning tuning = HornTuning.decode(def.savedNote(old));
                assertEquals(HornTuning.DEFAULT, tuning.with(0, HornTuning.OCTAVE));
                assertEquals(exp.oldPitches()[i], HornTuning.pitch(tuning.note()), 0.01, exp.id() + " note " + i);
            }
            assertEquals(exp.mode(), def.audioMode(), exp.id());
            if (exp.mode() == AudioMode.ONESHOT) {
                assertEquals(exp.t1(), def.oneshotTicks(), exp.id());
                assertEquals(exp.t2(), def.oneshotRepeatTicks(), exp.id());
            } else {
                assertEquals(exp.t1(), def.startTicks(), exp.id());
                assertEquals(exp.t2(), def.minSustainTicks(), exp.id());
                assertEquals(exp.t3(), def.endTicks(), exp.id());
            }
            assertEquals(exp.handheld(), def.handheld(), exp.id());
            assertEquals(exp.multiblock(), def.multiblock(), exp.id());
            assertEquals(exp.muffled(), def.hasMuffledVariant(), exp.id());
            assertFalse(def.silent(), exp.id());
            assertTrue(def.supportsTrainWhistle(), exp.id() + " train whistle support");
            assertFalse(def.soundParts().isEmpty(), exp.id() + " sound parts");

            Block block = BuiltInRegistries.BLOCK.get(id);
            assertSame(block, ModBlocks.all().get(id).get());
            assertNotNull(block);
            if (exp.multiblock() == HornMultiblock.TWO_BLOCK) {
                assertInstanceOf(LargeHornBlock.class, block, exp.id());
            } else {
                assertInstanceOf(HornBlock.class, block, exp.id());
            }
            assertTrue(ModBlockEntities.HORN.get().isValid(block.defaultBlockState()), exp.id() + " BE validity");

            Item item = BuiltInRegistries.ITEM.get(id);
            if (exp.handheld()) {
                assertInstanceOf(HandheldHornItem.class, item, exp.id());
            } else {
                assertInstanceOf(BlockItem.class, item, exp.id());
                assertFalse(item instanceof HandheldHornItem, exp.id());
            }
            assertTrue(ModItems.hornItems().stream().anyMatch(h -> h.get() == item), exp.id() + " in creative tab list");

            for (String part : def.soundParts()) {
                assertNotNull(ModSounds.get(def, part), exp.id() + " missing sound part " + part);
            }
        }
    }

    private static String readString(JarFile jar, JarEntry entry) throws IOException {
        try (InputStream in = jar.getInputStream(entry)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}

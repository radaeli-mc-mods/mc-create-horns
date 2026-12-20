package com.radaeli.create_horns;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipFile;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.registry.ModSounds;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class DistributionTest {
    private static final String ASSETS = "assets/create_horns/";
    private static ZipFile jar;

    @BeforeAll
    static void open() throws IOException {
        jar = new ZipFile(System.getProperty("horns.jar"));
    }

    @AfterAll
    static void close() throws IOException {
        jar.close();
    }

    private static String read(String name) throws IOException {
        var entry = jar.getEntry(name);
        assertNotNull(entry, name);
        try (var stream = jar.getInputStream(entry)) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static JsonObject json(String path) throws IOException {
        return JsonParser.parseString(read(path + ".json")).getAsJsonObject();
    }

    @Test
    void productionArtifact() throws IOException {
        String metadata = read("META-INF/neoforge.mods.toml").replace("\r\n", "\n");
        assertTrue(metadata.contains("version=\"" + System.getProperty("horns.version") + "\""));
        assertTrue(metadata.contains("modId=\"create_horns\""));
        assertTrue(metadata.contains("modId=\"create\"\ntype=\"required\""));
        for (var mod : java.util.List.of("loconautics", "aeronautics_bundled", "sable"))
            assertTrue(metadata.contains("modId=\"" + mod + "\"\ntype=\"optional\""), mod);
        assertFalse(metadata.contains("${"));
        assertFalse(read("pack.mcmeta").contains("${"));
        var pose = json("META-INF/enumextensions").getAsJsonArray("entries").get(0).getAsJsonObject();
        assertNotNull(jar.getEntry(pose.getAsJsonObject("parameters").get("class").getAsString() + ".class"));
        assertNotNull(jar.getEntry("com/radaeli/create_horns/neoforge/CreateHornsMod.class"));
        var mixins = json("create_horns.loconautics.mixins");
        for (var name : mixins.getAsJsonArray("mixins"))
            assertNotNull(jar.getEntry(mixins.get("package").getAsString().replace('.', '/') + "/" + name.getAsString() + ".class"));
        jar.stream().map(e -> e.getName()).forEach(name -> {
            assertFalse(name.endsWith(".jar") || name.contains("/showcase/") || name.endsWith("Test.class")
                    || name.endsWith("HornFixture.class"), name);
            if (name.endsWith(".class")) assertTrue(name.startsWith("com/radaeli/create_horns/"), name);
        });
    }

    @Test
    void registeredClipsDecode() throws IOException {
        var sounds = json(ASSETS + "sounds");
        var en = json(ASSETS + "lang/en_us");
        var pt = json(ASSETS + "lang/pt_br");
        assertEquals(35, sounds.size());
        int checked = 0;
        for (var h : HornRegistry.all()) for (String part : h.soundParts()) {
            String key = "horn." + h.name() + "." + part;
            assertEquals(CreateHorns.id(key), BuiltInRegistries.SOUND_EVENT.getKey(ModSounds.get(h, part)));
            var event = sounds.getAsJsonObject(key);
            assertNotNull(event, key);
            var subtitle = event.get("subtitle").getAsString();
            assertEquals("subtitles.create_horns.horn." + h.name(), subtitle);
            assertTrue(en.has(subtitle) && pt.has(subtitle), subtitle);
            String path = "horns/" + h.name() + "/" + part;
            assertEquals("create_horns:" + path, event.getAsJsonArray("sounds").get(0).getAsJsonObject().get("name").getAsString());
            var entry = jar.getEntry(ASSETS + "sounds/" + path + ".ogg");
            assertNotNull(entry, path);
            try (var input = jar.getInputStream(entry); var audio = new JOrbisAudioStream(input)) {
                assertEquals(1, audio.getFormat().getChannels(), path);
                assertTrue(audio.readAll().remaining() > 0, path);
            }
            checked++;
        }
        assertEquals(35, checked);
    }

    @Test
    void recipesAndLoot() throws IOException {
        for (var h : HornRegistry.all()) {
            var id = h.name();
            String family = switch (id) {
                case "truck_airhorn", "submarine_klaxon" -> "sequenced_assembly";
                case "diesel_train_horn", "steam_chime_whistle", "ship_foghorn", "airship_tyfon" -> "mechanical_crafting";
                default -> "crafting";
            };
            var recipe = json("data/create_horns/recipe/" + family + "/" + id);
            var access = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
            var decoded = net.minecraft.world.item.crafting.Recipe.CODEC.parse(
                    access.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE), recipe).getOrThrow();
            assertSame(BuiltInRegistries.ITEM.get(h.id()), decoded.getResultItem(access).getItem(), id);
            String type = family.equals("crafting") ? "minecraft:crafting_" + (id.equals("bike_bell") ? "shapeless" : "shaped")
                    : "create:" + family;
            assertEquals(type, recipe.get("type").getAsString(), id);
            if (family.equals("sequenced_assembly")) {
                String intermediate = "create_horns:incomplete_" + id;
                assertTrue(BuiltInRegistries.ITEM.containsKey(CreateHorns.id("incomplete_" + id)));
                assertEquals(intermediate, recipe.getAsJsonObject("transitional_item").get("id").getAsString());
                assertEquals(id.equals("truck_airhorn") ? 3 : 1, recipe.get("loops").getAsInt());
                var sequence = recipe.getAsJsonArray("sequence");
                assertEquals(id.equals("truck_airhorn") ? 3 : 5, sequence.size());
                for (int i = 0; i < sequence.size(); i++) {
                    var step = sequence.get(i).getAsJsonObject();
                    assertEquals(i == sequence.size()-1 ? "create:pressing" : "create:deploying", step.get("type").getAsString());
                    assertEquals(intermediate, step.getAsJsonArray("ingredients").get(0).getAsJsonObject().get("item").getAsString());
                    assertEquals(intermediate, step.getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
                }
                assertEquals(h.id().toString(), recipe.getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
            } else {
                assertEquals(h.id().toString(), recipe.getAsJsonObject("result").get("id").getAsString());
                if (id.equals("bike_bell")) assertEquals(5, recipe.getAsJsonArray("ingredients").size());
                else for (var row : recipe.getAsJsonArray("pattern"))
                    for (char c : row.getAsString().toCharArray())
                        if (c != ' ') assertTrue(recipe.getAsJsonObject("key").has(String.valueOf(c)), id);
            }
            var pool = json("data/create_horns/loot_table/blocks/" + id).getAsJsonArray("pools").get(0).getAsJsonObject();
            assertEquals(h.id().toString(), pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
            if (id.equals("ship_foghorn") || id.equals("airship_tyfon"))
                assertTrue(pool.getAsJsonArray("conditions").toString().contains("\"part\":\"back\""));
        }
    }
}

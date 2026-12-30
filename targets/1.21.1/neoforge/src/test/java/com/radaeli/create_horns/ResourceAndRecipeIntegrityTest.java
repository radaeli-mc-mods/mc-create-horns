package com.radaeli.create_horns;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.client.anim.HornAnimator;
import com.radaeli.create_horns.client.anim.HornAnimators;
import com.radaeli.create_horns.registry.ModSounds;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Covers matrix IDs CAT-03, CAT-04, and CAT-05 against the built production JAR resources.
 */
class ResourceAndRecipeIntegrityTest {
    @Test
    @DisplayName("CAT-04: Brass highlights and Tyfon copper survive atlas packing")
    void brassHighlights() throws IOException {
        try (JarFile jar = new JarFile(DistributionAndCatalogTest.modJarPath().toFile())) {
            for (String[] part : new String[][] {
                    {"klaxon_horn", "cone_mouth_east"}, {"bulb_horn", "horn_mouth_east"},
                    {"steam_chime_whistle", "steam_bowl_mid"}, {"submarine_klaxon", "frame_e"},
                    {"truck_airhorn", "right_socket"}}) {
                int peak = peakGreen(jar, part[0], part[1]);
                assertTrue(peak >= 230, part[0] + " " + part[1] + ": " + peak);
            }
            // The streak starts on the flare and reaches the brightest brass stop at the lip.
            int flare = peakGreen(jar, "brass_bugle", "bell_flare");
            assertTrue(flare >= 210, "Bugle flare: " + flare);
            int lip = peakGreen(jar, "brass_bugle", "bell_mouth_east");
            assertTrue(lip >= 230, "Bugle lip: " + lip);
            assertTrue(peakGreen(jar, "bulb_horn", "horn_collar") >= 195, "Gold collar");
            for (String side : List.of("left", "right")) {
                assertTrue(peakGreen(jar, "airship_tyfon", side + "_flare_6") >= 210);
                assertTrue(peakGreen(jar, "airship_tyfon", side + "_rim_east") >= 230);
                // Copper stays darker than any lit brass.
                for (String copper : List.of("_band", "_flare_7")) {
                    int peak = peakGreen(jar, "airship_tyfon", side + copper);
                    assertTrue(peak < 195, side + copper + ": " + peak);
                }
            }
            for (int i = 1; i <= 5; i++) {
                int chime = peakGreen(jar, "diesel_train_horn", "chime_" + i + "_mouth_east");
                assertTrue(chime >= 230, "Chime " + i + " lip: " + chime);
            }
        }
    }

    private static int peakGreen(JarFile jar, String id, String part) throws IOException {
        String root = "assets/create_horns/";
        var model = readJson(jar, root + "models/block/" + id + "/item.json");
        for (var element : model.getAsJsonArray("elements")) {
            var box = element.getAsJsonObject();
            if (!part.equals(box.get("name").getAsString())) continue;
            var face = box.getAsJsonObject("faces").getAsJsonObject("east");
            var uv = face.getAsJsonArray("uv");
            var key = face.get("texture").getAsString().substring(1);
            var atlas = model.getAsJsonObject("textures").get(key).getAsString().split(":")[1];
            try (var input = jar.getInputStream(jar.getJarEntry(root + "textures/" + atlas + ".png"))) {
                var image = javax.imageio.ImageIO.read(input);
                int peak = 0;
                for (int y = Math.round(uv.get(1).getAsFloat() * image.getHeight() / 16);
                     y < Math.round(uv.get(3).getAsFloat() * image.getHeight() / 16); y++) {
                    for (int x = Math.round(uv.get(0).getAsFloat() * image.getWidth() / 16);
                         x < Math.round(uv.get(2).getAsFloat() * image.getWidth() / 16); x++) {
                        peak = Math.max(peak, (image.getRGB(x, y) >> 8) & 255);
                    }
                }
                return peak;
            }
        }
        throw new AssertionError(id + " missing " + part);
    }

    private static final Pattern FORMAT_SPEC = Pattern.compile("%(\\d+\\$)?[a-zA-Z%]");

    private static final Map<String, String> EXPECTED_RECIPES = Map.ofEntries(
            Map.entry("bike_bell", "crafting"),
            Map.entry("bulb_horn", "crafting"),
            Map.entry("scooter_beep", "crafting"),
            Map.entry("klaxon_horn", "crafting"),
            Map.entry("car_dual_horn", "crafting"),
            Map.entry("brass_bugle", "crafting"),
            Map.entry("truck_airhorn", "sequenced_assembly"),
            Map.entry("submarine_klaxon", "sequenced_assembly"),
            Map.entry("diesel_train_horn", "mechanical_crafting"),
            Map.entry("steam_chime_whistle", "mechanical_crafting"),
            Map.entry("ship_foghorn", "mechanical_crafting"),
            Map.entry("airship_tyfon", "mechanical_crafting"),
            Map.entry("jericho_siren", "mechanical_crafting"),
            Map.entry("ocean_liner_whistle", "mechanical_crafting"),
            Map.entry("british_whistle", "mechanical_crafting")
    );

    @Test
    @DisplayName("CAT-03: Every horn has a recipe that resolves valid items, tags, intermediates, and results")
    void cat03RecipesAndSequencedAssembly() throws IOException {
        RegistryAccess access = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        assertEquals(HornRegistry.all().stream().map(HornDefinition::name).collect(java.util.stream.Collectors.toSet()), EXPECTED_RECIPES.keySet());
        try (JarFile jar = new JarFile(DistributionAndCatalogTest.modJarPath().toFile())) {
            Set<String> layouts = new HashSet<>();
            for (var entry : EXPECTED_RECIPES.entrySet()) {
                String horn = entry.getKey();
                String folder = entry.getValue();
                String path = "data/create_horns/recipe/" + folder + "/" + horn + ".json";
                JsonObject json = readJson(jar, path);
                Recipe<?> decoded = Recipe.CODEC.parse(access.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
                assertSame(BuiltInRegistries.ITEM.get(CreateHorns.id(horn)), decoded.getResultItem(access).getItem(), path);
                String type = json.get("type").getAsString();
                switch (folder) {
                    case "crafting" -> assertTrue(
                            type.equals("minecraft:crafting_shaped") || type.equals("minecraft:crafting_shapeless"),
                            path + " unexpected type " + type);
                    case "mechanical_crafting" -> {
                        assertEquals("create:mechanical_crafting", type, path);
                        assertTrue(layouts.add(layout(json)), path + " repeats another horn's recipe");
                    }
                    case "sequenced_assembly" -> assertEquals("create:sequenced_assembly", type, path);
                }

                if ("sequenced_assembly".equals(folder)) {
                    String expectedInter = "create_horns:incomplete_" + horn;
                    assertEquals(expectedInter, json.getAsJsonObject("transitional_item").get("id").getAsString(), path);
                    assertItemExists(expectedInter, path);
                    assertTrue(json.get("loops").getAsInt() >= 1, path + " loops");
                    JsonArray seq = json.getAsJsonArray("sequence");
                    assertFalse(seq.isEmpty(), path + " sequence empty");
                    for (JsonElement stepEl : seq) {
                        JsonObject step = stepEl.getAsJsonObject();
                        assertTrue(step.has("type"), path + " step type");
                        validateIngredientList(step.getAsJsonArray("ingredients"), path);
                    }
                    JsonArray results = json.getAsJsonArray("results");
                    assertEquals("create_horns:" + horn, results.get(0).getAsJsonObject().get("id").getAsString(), path);
                } else {
                    assertEquals("create_horns:" + horn, json.getAsJsonObject("result").get("id").getAsString(), path);
                    if (json.has("key")) {
                        for (var kv : json.getAsJsonObject("key").entrySet()) {
                            validateIngredient(kv.getValue(), path);
                        }
                    }
                    if (json.has("ingredients")) {
                        validateIngredientList(json.getAsJsonArray("ingredients"), path);
                    }
                }
            }
        }
    }

    /** The pattern with the ingredients written out, so that recipes can be compared whatever their key letters are. */
    private static String layout(JsonObject recipe) {
        var out = new StringBuilder();
        for (JsonElement row : recipe.getAsJsonArray("pattern")) {
            for (char c : row.getAsString().toCharArray()) {
                out.append(c == ' ' ? "-" : recipe.getAsJsonObject("key").get(String.valueOf(c))).append(',');
            }
            out.append('/');
        }
        return out.toString();
    }

    @Test
    @DisplayName("CAT-04: Whistles and the truck horn point up in the inventory")
    void uprightIcons() throws IOException {
        try (JarFile jar = new JarFile(DistributionAndCatalogTest.modJarPath().toFile())) {
            for (String model : List.of("block/steam_chime_whistle/item", "block/truck_airhorn/item", "item/incomplete_truck_airhorn",
                    "block/ocean_liner_whistle/item", "block/british_whistle/item", "block/bike_bell/item")) {
                var gui = readJson(jar, "assets/create_horns/models/" + model + ".json").getAsJsonObject("display").getAsJsonObject("gui");
                assertEquals("[120,0,135]", gui.get("rotation").toString(), model);
            }
        }
    }

    @Test
    @DisplayName("CAT-04: Blockstates, models, partials, textures, loot tables, and EN/pt_BR translations")
    void cat04ModelsTexturesLootAndLang() throws IOException {
        try (JarFile jar = new JarFile(DistributionAndCatalogTest.modJarPath().toFile())) {
            Set<String> checkedModels = new HashSet<>();
            for (HornDefinition def : HornRegistry.all()) {
                String id = def.name();

                // Blockstate
                JsonObject bs = readJson(jar, "assets/create_horns/blockstates/" + id + ".json");
                JsonObject variants = bs.getAsJsonObject("variants");
                if (def.multiblock() == HornMultiblock.TWO_BLOCK) {
                    assertEquals(8, variants.size(), id + " should have 4 facings x 2 parts");
                } else {
                    assertEquals(12, variants.size(), id + " should have 4 walls + 4 headings on floor and ceiling");
                }
                for (var v : variants.entrySet()) {
                    String modelRef = v.getValue().getAsJsonObject().get("model").getAsString();
                    validateModelAndTextures(jar, modelRef, checkedModels);
                }

                // Moving partials
                HornAnimator animator = HornAnimators.prototype(def);
                assertNotNull(animator, "Missing animator prototype for " + id);
                for (HornAnimator.Part part : animator.parts()) {
                    validateModelAndTextures(jar, "create_horns:block/" + id + "/" + part.name(), checkedModels);
                }
                if (def.handheld()) {
                    validateModelAndTextures(jar, "create_horns:block/" + id + "/block", checkedModels);
                }

                // Item model
                validateModelAndTextures(jar, "create_horns:item/" + id, checkedModels);

                // Loot table
                JsonObject loot = readJson(jar, "data/create_horns/loot_table/blocks/" + id + ".json");
                JsonArray pools = loot.getAsJsonArray("pools");
                assertFalse(pools.isEmpty(), id + " loot pools");
                JsonObject pool = pools.get(0).getAsJsonObject();
                assertEquals("create_horns:" + id, pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
                if (def.multiblock() == HornMultiblock.TWO_BLOCK) {
                    boolean hasBackCondition = false;
                    for (JsonElement cond : pool.getAsJsonArray("conditions")) {
                        JsonObject c = cond.getAsJsonObject();
                        if ("minecraft:block_state_property".equals(c.get("condition").getAsString())
                                && "back".equals(c.getAsJsonObject("properties").get("part").getAsString())) {
                            hasBackCondition = true;
                        }
                    }
                    assertTrue(hasBackCondition, id + " loot table must require part=back");
                }
            }

            // Extra partials and incomplete items
            validateModelAndTextures(jar, "create_horns:block/bulb_horn/grip", checkedModels);
            validateModelAndTextures(jar, "create_horns:item/incomplete_truck_airhorn", checkedModels);
            validateModelAndTextures(jar, "create_horns:item/incomplete_submarine_klaxon", checkedModels);

            // Languages
            JsonObject en = readJson(jar, "assets/create_horns/lang/en_us.json");
            JsonObject pt = readJson(jar, "assets/create_horns/lang/pt_br.json");
            assertEquals(en.keySet(), pt.keySet(), "en_us and pt_br key sets must match");
            for (String key : en.keySet()) {
                String enVal = en.get(key).getAsString();
                String ptVal = pt.get(key).getAsString();
                assertFalse(enVal.isBlank(), "Blank en_us value for " + key);
                assertFalse(ptVal.isBlank(), "Blank pt_br value for " + key);
                assertEquals(formatTokens(enVal), formatTokens(ptVal), "Format specifiers mismatch for " + key);
            }
            for (HornDefinition def : HornRegistry.all()) {
                assertTrue(en.has("block.create_horns." + def.name()), "Missing block lang key for " + def.name());
                assertEquals(!def.silent(), en.has("subtitles.create_horns.horn." + def.name()), "Subtitle lang key for " + def.name());
            }
            for (String noteKey : List.of("lowest", "low", "mid", "high", "highest")) {
                assertTrue(en.has("create_horns.note." + noteKey), "Missing note lang key " + noteKey);
            }
            assertTrue(en.has("item.create_horns.incomplete_truck_airhorn"));
            assertTrue(en.has("item.create_horns.incomplete_submarine_klaxon"));
            assertTrue(en.has("itemGroup.create_horns"));
            assertTrue(en.has("create_horns.configuration.title"));
            assertTrue(en.has("key.categories.create_horns"));
            assertTrue(en.has("key.create_horns.vehicle_horn"));
        }
    }

    @Test
    @DisplayName("CAT-05: Every horn has a clip for each of its 25 notes, with subtitles, exact-case paths and decodable OGGs")
    void cat05SoundEventsAndOggStreams() throws IOException {
        try (JarFile jar = new JarFile(DistributionAndCatalogTest.modJarPath().toFile())) {
            JsonObject soundsJson = readJson(jar, "assets/create_horns/sounds.json");
            JsonObject en = readJson(jar, "assets/create_horns/lang/en_us.json");
            int clips = 0;
            int untuned = 0;
            for (HornDefinition def : HornRegistry.all()) {
                for (String part : def.soundParts()) {
                    for (int note = 0; note <= HornTuning.MAX_NOTE; note++) {
                        String path = clipOf(soundsJson, en, ModSounds.get(def, note, part).getLocation());
                        assertEquals("assets/create_horns/sounds/horns/" + def.name() + "/" + note + "_" + part + ".ogg", path);
                        JarEntry clip = jar.getJarEntry(path);
                        assertNotNull(clip, "Missing OGG (case-sensitive): " + path);
                        verifyOggVorbis(jar, clip);
                        clips++;
                    }
                    var registered = ModSounds.get(def, part);
                    assertNotNull(registered, def.name() + "." + part);
                    assertTrue(clipOf(soundsJson, en, registered.getLocation()).endsWith("/12_" + part + ".ogg"));
                    untuned++;
                }
            }
            assertEquals(44, untuned, "Clips of one note (incl. 3 muffled)");
            assertEquals(untuned * 25, clips);
            assertEquals(clips + untuned, soundsJson.size(), "sounds.json has nothing else");
            assertEquals(clips, jar.stream().filter(e -> e.getName().endsWith(".ogg")).count(), "The JAR has no other clips");
        }
    }

    /** Path of the only clip of an event. */
    private static String clipOf(JsonObject soundsJson, JsonObject en, ResourceLocation event) {
        assertEquals("create_horns", event.getNamespace());
        JsonObject entry = soundsJson.getAsJsonObject(event.getPath());
        assertNotNull(entry, "sounds.json missing " + event);
        assertTrue(en.has(entry.get("subtitle").getAsString()), "Missing subtitle of " + event);
        JsonArray sounds = entry.getAsJsonArray("sounds");
        assertEquals(1, sounds.size(), event.toString());
        ResourceLocation clip = ResourceLocation.parse(sounds.get(0).getAsString());
        return "assets/" + clip.getNamespace() + "/sounds/" + clip.getPath() + ".ogg";
    }

    private static void validateIngredientList(JsonArray arr, String ctx) {
        for (JsonElement el : arr) validateIngredient(el, ctx);
    }

    private static void validateIngredient(JsonElement el, String ctx) {
        if (el.isJsonArray()) {
            for (JsonElement sub : el.getAsJsonArray()) validateIngredient(sub, ctx);
            return;
        }
        JsonObject obj = el.getAsJsonObject();
        if (obj.has("item")) assertItemExists(obj.get("item").getAsString(), ctx);
        if (obj.has("tag")) assertNotNull(ResourceLocation.tryParse(obj.get("tag").getAsString()), ctx + " invalid tag");
    }

    private static void assertItemExists(String itemId, String ctx) {
        ResourceLocation rl = ResourceLocation.parse(itemId);
        assertNotEquals(Items.AIR, BuiltInRegistries.ITEM.get(rl), () -> ctx + " references unknown item " + itemId);
    }

    private static void validateModelAndTextures(JarFile jar, String modelRef, Set<String> visited) throws IOException {
        if (!visited.add(modelRef)) return;
        ResourceLocation rl = ResourceLocation.parse(modelRef);
        if (!"create_horns".equals(rl.getNamespace())) return;
        String path = "assets/create_horns/models/" + rl.getPath() + ".json";
        JsonObject model = readJson(jar, path);
        if (model.has("parent")) {
            validateModelAndTextures(jar, model.get("parent").getAsString(), visited);
        }
        if (model.has("textures")) {
            for (var tex : model.getAsJsonObject("textures").entrySet()) {
                String val = tex.getValue().getAsString();
                if (val.startsWith("#")) continue;
                ResourceLocation texRl = ResourceLocation.parse(val);
                if ("create_horns".equals(texRl.getNamespace())) {
                    String pngPath = "assets/create_horns/textures/" + texRl.getPath() + ".png";
                    JarEntry png = jar.getJarEntry(pngPath);
                    assertNotNull(png, () -> path + " references missing texture " + pngPath);
                    assertEquals(pngPath, png.getName());
                }
            }
        }
    }

    private static void verifyOggVorbis(JarFile jar, JarEntry entry) throws IOException {
        byte[] bytes;
        try (InputStream in = jar.getInputStream(entry)) {
            bytes = in.readAllBytes();
        }
        assertTrue(bytes.length > 64, entry.getName() + " too small");
        assertEquals('O', bytes[0], entry.getName());
        assertEquals('g', bytes[1], entry.getName());
        assertEquals('g', bytes[2], entry.getName());
        assertEquals('S', bytes[3], entry.getName());
        int segCount = bytes[26] & 0xFF;
        int headerOffset = 27 + segCount;
        assertTrue(bytes.length > headerOffset + 16, entry.getName() + " truncated vorbis header");
        assertEquals(1, bytes[headerOffset], entry.getName() + " missing vorbis ID packet");
        assertEquals("vorbis", new String(bytes, headerOffset + 1, 6, StandardCharsets.US_ASCII), entry.getName());
        int channels = bytes[headerOffset + 11] & 0xFF;
        int sampleRate = ByteBuffer.wrap(bytes, headerOffset + 12, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
        assertTrue(channels >= 1 && channels <= 2, entry.getName() + " unexpected channels " + channels);
        assertTrue(sampleRate >= 8000, entry.getName() + " invalid sample rate " + sampleRate);
        try (InputStream in = jar.getInputStream(entry); JOrbisAudioStream audio = new JOrbisAudioStream(in)) {
            assertEquals(1, audio.getFormat().getChannels(), entry.getName() + " must be mono");
            assertTrue(audio.readAll().remaining() > 0, entry.getName() + " empty PCM stream");
        }
    }

    private static List<String> formatTokens(String s) {
        List<String> out = new ArrayList<>();
        Matcher m = FORMAT_SPEC.matcher(s);
        while (m.find()) out.add(m.group());
        return out;
    }

    private static JsonObject readJson(JarFile jar, String path) throws IOException {
        JarEntry entry = jar.getJarEntry(path);
        assertNotNull(entry, "Missing JAR resource: " + path);
        try (InputStream in = jar.getInputStream(entry)) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}

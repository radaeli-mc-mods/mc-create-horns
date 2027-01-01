package com.radaeli.create_horns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** MULTI-02: the data of 1.21.1 in the format of 1.20.1, with the tags of the loader. */
class SharedResourcesTest {
    private static final Path CANONICAL = Path.of(System.getProperty("create_horns.canonicalData"));
    private static final Path DATA = Path.of(System.getProperty("create_horns.data"));
    private static final boolean FORGE = System.getProperty("create_horns.loader").equals("forge");
    /** Written out by hand, so that a wrong rule does not approve itself. */
    private static final Map<String, String> TAGS = FORGE ? Map.of(
            "c:plates/iron", "forge:plates/iron", "c:plates/copper", "forge:plates/copper", "c:plates/brass", "forge:plates/brass",
            "c:nuggets/iron", "forge:nuggets/iron", "c:nuggets/copper", "forge:nuggets/copper", "c:ingots/zinc", "forge:ingots/zinc",
            "c:storage_blocks/iron", "forge:storage_blocks/iron", "c:storage_blocks/brass", "forge:storage_blocks/brass",
            "#c:tools/wrench", "#forge:tools/wrench") : Map.of(
            "c:plates/iron", "c:iron_plates", "c:plates/copper", "c:copper_plates", "c:plates/brass", "c:brass_plates",
            "c:nuggets/iron", "c:iron_nuggets", "c:nuggets/copper", "c:copper_nuggets", "c:ingots/zinc", "c:zinc_ingots",
            "c:storage_blocks/iron", "c:iron_blocks", "c:storage_blocks/brass", "c:brass_blocks",
            "#c:tools/wrench", "#c:wrenches");

    @Test
    void everyRecipeKeepsWhatItAsksForAndGives() throws IOException {
        Set<String> recipes = files(CANONICAL.resolve("create_horns/recipe"));
        assertEquals(15, recipes.size());
        assertEquals(recipes, files(DATA.resolve("create_horns/recipes")));
        for (String name : recipes) {
            JsonObject now = json(CANONICAL.resolve("create_horns/recipe").resolve(name));
            JsonObject before = json(DATA.resolve("create_horns/recipes").resolve(name));
            assertEquals(expected(now, true), before, name);
        }
    }

    @Test
    void recipesHaveOnlyFieldsOfThisVersion() throws IOException {
        Path folder = DATA.resolve("create_horns/recipes");
        for (String name : files(folder)) {
            JsonObject recipe = json(folder.resolve(name));
            String text = recipe.toString();
            for (String field : List.of("\"id\"", "accept_mirrored", "transitional_item")) assertFalse(text.contains(field), name + " has " + field);
            String horn = "create_horns:" + name.substring(name.indexOf('/') + 1, name.length() - ".json".length());
            JsonObject result = recipe.has("result") ? recipe.getAsJsonObject("result") : recipe.getAsJsonArray("results").get(0).getAsJsonObject();
            assertEquals(horn, result.get("item").getAsString());
            assertEquals(name.startsWith("mechanical_crafting"), recipe.has("acceptMirrored"), name);
            assertEquals(name.startsWith("sequenced_assembly"), recipe.has("transitionalItem"), name);
        }
    }

    @Test
    void lootTablesAndTagsOnlyChangeFolder() throws IOException {
        assertEquals(15, files(DATA.resolve("create_horns/loot_tables/blocks")).size());
        for (Map.Entry<String, String> folder : Map.of("create_horns/loot_table", "create_horns/loot_tables", "create_horns/tags/item", "create_horns/tags/items",
                "create_horns/tags/block", "create_horns/tags/blocks",
                "minecraft/tags/block", "minecraft/tags/blocks").entrySet()) {
            Set<String> names = files(CANONICAL.resolve(folder.getKey()));
            assertFalse(names.isEmpty());
            assertEquals(names, files(DATA.resolve(folder.getValue())));
            for (String name : names) {
                assertEquals(expected(json(CANONICAL.resolve(folder.getKey()).resolve(name)), false), json(DATA.resolve(folder.getValue()).resolve(name)), name);
            }
        }
    }

    @Test
    void nothingIsLeftInAFolderTheGameDoesNotRead() throws IOException {
        for (String name : files(DATA)) {
            assertTrue(name.matches("[a-z_]+/(recipes|loot_tables|tags/(blocks|items))/.+\\.json"), name);
        }
        // data maps only exist on NeoForge
        assertEquals(files(CANONICAL).stream().filter(name -> !name.contains("/data_maps/")).count(), files(DATA).size());
    }

    private static JsonElement expected(JsonElement value, boolean recipe) {
        if (value.isJsonObject()) {
            JsonObject converted = new JsonObject();
            value.getAsJsonObject().entrySet().forEach(entry -> converted.add(!recipe ? entry.getKey() : switch (entry.getKey()) {
                case "id" -> "item";
                case "accept_mirrored" -> "acceptMirrored";
                case "transitional_item" -> "transitionalItem";
                default -> entry.getKey();
            }, expected(entry.getValue(), recipe)));
            return converted;
        }
        if (value.isJsonArray()) {
            var converted = new com.google.gson.JsonArray();
            value.getAsJsonArray().forEach(child -> converted.add(expected(child, recipe)));
            return converted;
        }
        String text = value.getAsJsonPrimitive().isString() ? value.getAsString() : "";
        if (!text.startsWith("c:") && !text.startsWith("#c:")) return value;
        assertTrue(TAGS.containsKey(text), "Tag this test does not know: " + text);
        return new com.google.gson.JsonPrimitive(TAGS.get(text));
    }

    private static Set<String> files(Path folder) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile).map(file -> folder.relativize(file).toString().replace('\\', '/'))
                    .collect(Collectors.toCollection(TreeSet::new));
        }
    }

    private static JsonObject json(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}

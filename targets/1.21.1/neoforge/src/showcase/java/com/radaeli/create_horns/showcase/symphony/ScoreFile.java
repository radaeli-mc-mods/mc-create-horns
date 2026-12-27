package com.radaeli.create_horns.showcase.symphony;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** A file of music. Each list in it has one short array for each note, bar and so on. */
final class ScoreFile {
    private final JsonObject json;

    ScoreFile(String name) {
        String path = "/data/create_horns_showcase/score/" + name + ".json";
        try (InputStream file = ScoreFile.class.getResourceAsStream(path)) {
            if (file == null) throw new IllegalStateException("Missing " + path);
            json = JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    int number(String name) {
        return json.get(name).getAsInt();
    }

    <T> List<T> list(String name, Function<JsonArray, T> reader) {
        List<T> list = new ArrayList<>();
        json.getAsJsonArray(name).forEach(row -> list.add(reader.apply(row.getAsJsonArray())));
        return List.copyOf(list);
    }
}

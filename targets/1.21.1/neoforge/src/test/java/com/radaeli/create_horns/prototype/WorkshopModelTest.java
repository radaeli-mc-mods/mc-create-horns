package com.radaeli.create_horns.prototype;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** VIS-06. The workshop's V1 models are editable documents, independent of the game registry. */
class WorkshopModelTest {
    @ParameterizedTest
    @ValueSource(strings = {"classico", "britanico", "compacto", "transatlantico",
            "flauta_naval", "fabrica", "sirene_civil", "jericho"})
    void v1FitsBlockAndHasCompleteTextureAndGroups(String slug) throws IOException {
        Path root = Path.of(System.getProperty("create_horns.concepts", "docs/concepts"));
        JsonObject model = JsonParser.parseString(Files.readString(root.resolve(slug + "/v01.bbmodel")))
                .getAsJsonObject();
        assertEquals(slug + "_v01", model.get("model_identifier").getAsString());
        String source = model.getAsJsonArray("textures").get(0).getAsJsonObject().get("source").getAsString();
        String prefix = "data:image/png;base64,";
        assertTrue(source.startsWith(prefix));
        var atlas = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(source.substring(prefix.length()))));
        assertNotNull(atlas);

        Set<String> ungrouped = new HashSet<>();
        for (var item : model.getAsJsonArray("elements")) {
            var cube = item.getAsJsonObject();
            String name = cube.get("name").getAsString();
            assertTrue(ungrouped.add(cube.get("uuid").getAsString()), name);
            for (int axis = 0; axis < 3; axis++) {
                double from = cube.getAsJsonArray("from").get(axis).getAsDouble();
                double to = cube.getAsJsonArray("to").get(axis).getAsDouble();
                assertTrue(0 <= from && from < to && to <= 16, name);
            }
            var faces = cube.getAsJsonObject("faces");
            for (String side : Set.of("north", "east", "south", "west", "up", "down")) {
                var face = faces.getAsJsonObject(side);
                assertEquals(0, face.get("texture").getAsInt(), name);
                var uv = face.getAsJsonArray("uv");
                assertEquals(4, uv.size(), name);
                for (var coordinate : uv) {
                    double value = coordinate.getAsDouble();
                    assertTrue(value >= 0 && value <= 16, name);
                }
                assertNotEquals(uv.get(0), uv.get(2), name);
                assertNotEquals(uv.get(1), uv.get(3), name);
            }
        }
        assertFalse(ungrouped.isEmpty());
        for (var group : model.getAsJsonArray("outliner")) {
            for (var child : group.getAsJsonObject().getAsJsonArray("children")) {
                assertTrue(ungrouped.remove(child.getAsString()), child.toString());
            }
        }
        assertTrue(ungrouped.isEmpty(), ungrouped.toString());
    }
}

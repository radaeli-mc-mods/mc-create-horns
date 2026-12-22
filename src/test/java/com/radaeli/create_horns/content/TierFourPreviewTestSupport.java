package com.radaeli.create_horns.content;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.client.anim.EnvelopeProgress;
import com.radaeli.create_horns.client.anim.HornAnimator;

import static org.junit.jupiter.api.Assertions.assertNotNull;

final class TierFourPreviewTestSupport {
    private TierFourPreviewTestSupport() {}

    private static Vec3 point(JsonArray p) {
        return new Vec3(p.get(0).getAsDouble(), p.get(1).getAsDouble(), p.get(2).getAsDouble());
    }

    // The assembled item keeps both halves in common rig coordinates.
    static Map<String, AABB> mesh(String id) throws IOException {
        var result = new HashMap<String, AABB>();
        var file = "/assets/create_horns/models/block/" + id + "/item.json";
        try (var stream = TierFourPreviewTestSupport.class.getResourceAsStream(file)) {
            assertNotNull(stream, file);
            var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var element : json.getAsJsonArray("elements")) {
                var cube = element.getAsJsonObject();
                result.put(cube.get("name").getAsString(),
                        new AABB(point(cube.getAsJsonArray("from")), point(cube.getAsJsonArray("to"))));
            }
        }
        return result;
    }

    static void cycle(HornAnimator animator, int attack, Consumer<Matrix4f[]> check) {
        var frame = new EnvelopeProgress();
        for (int t = -1; t < 110; t++) {
            frame.phase = t < 0 ? HornPhase.IDLE : t < attack ? HornPhase.ATTACK
                    : t < 50 ? HornPhase.SUSTAIN : HornPhase.RELEASE;
            frame.envelope = frame.sounding() ? 1 : 0;
            frame.seconds = t / 20f;
            animator.tick(frame);
            for (int i = 0; i < 4; i++) {
                frame.seconds = (t + i / 4f) / 20f;
                check.accept(animator.pose(frame, i / 4f));
            }
        }
    }
}

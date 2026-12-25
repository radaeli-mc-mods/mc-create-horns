package com.radaeli.create_horns.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.InMemoryCommentedFormat;
import com.electronwill.nightconfig.toml.TomlWriter;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/** Covers matrix ID CFG-03: players keep their settings, so the files may only change on purpose. */
class ConfigFileTest {
    @ParameterizedTest(name = "CFG-03: the {0} file has the recorded paths, comments, ranges and defaults")
    @ValueSource(strings = {"client", "server"})
    void fileDoesNotChange(String side) throws IOException {
        HornConfigSpec spec = side.equals("client") ? HornsClientConfig.SPEC : HornsServerConfig.SPEC;
        CommentedConfig config = CommentedConfig.of(LinkedHashMap::new, InMemoryCommentedFormat.defaultInstance());
        spec.spec().correct(config);
        String recorded;
        try (InputStream in = getClass().getResourceAsStream("/create_horns_golden/create_horns-" + side + ".toml")) {
            recorded = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertEquals(lines(recorded), lines(new TomlWriter().writeToString(config)));
    }

    private static String lines(String text) {
        return text.replace("\r\n", "\n").strip();
    }
}

package com.radaeli.create_horns;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Covers matrix ID MULTI-01: code for every target names nothing that only one of them has. */
class SharedPurityTest {
    private static final Pattern LOADER = Pattern.compile(
            "\\b(net\\.neoforged|net\\.minecraftforge|net\\.fabricmc|fuzs\\.|io\\.github\\.fabricators_of_create|dev\\.ryanhcode|com\\.loconautics)\\b"
                    + "|\\bcompat\\.(sable|loconautics)\\b");
    private static final Pattern MINECRAFT = Pattern.compile("\\b(net\\.minecraft|com\\.mojang|com\\.simibubi)\\b");
    /** Only in the Minecraft of one of the targets, and with a neutral replacement in the mod. */
    private static final Pattern ONE_VERSION = Pattern.compile(
            "\\b(StreamCodec|CustomPacketPayload|ItemInteractionResult|HolderLookup|DataComponents?|fromNamespaceAndPath)\\b");

    @Test
    @DisplayName("MULTI-01: shared names no loader, no mod of a single target and no class of a single Minecraft")
    void sharedIsNeutral() throws IOException {
        assertEquals(List.of(), uses(Path.of("../shared/src/main/java"), LOADER, ONE_VERSION));
    }

    @Test
    @DisplayName("MULTI-01: common names neither Minecraft nor a loader")
    void commonIsPlainJava() throws IOException {
        assertEquals(List.of(), uses(Path.of("src/main/java"), LOADER, MINECRAFT));
    }

    private static List<String> uses(Path root, Pattern... forbidden) throws IOException {
        List<String> found = new ArrayList<>();
        int files = 0;
        try (Stream<Path> sources = Files.walk(root)) {
            for (Path source : sources.filter(path -> path.toString().endsWith(".java")).toList()) {
                files++;
                List<String> lines = Files.readAllLines(source);
                for (int i = 0; i < lines.size(); i++) {
                    for (Pattern pattern : forbidden) {
                        if (pattern.matcher(lines.get(i)).find()) found.add(root.relativize(source) + ":" + (i + 1) + " " + lines.get(i).strip());
                    }
                }
            }
        }
        assertTrue(files > 0, () -> "No sources in " + root.toAbsolutePath());
        return found;
    }
}

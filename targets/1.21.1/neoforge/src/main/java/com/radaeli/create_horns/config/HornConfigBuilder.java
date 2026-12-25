package com.radaeli.create_horns.config;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The part of the game's configuration builder that the mod uses, with the same names. */
final class HornConfigBuilder {
    private final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

    HornConfigBuilder comment(String... comment) {
        builder.comment(comment);
        return this;
    }

    HornConfigBuilder push(String path) {
        builder.push(path);
        return this;
    }

    void pop() {
        builder.pop();
    }

    Supplier<Boolean> define(String path, boolean value) {
        return builder.define(path, value);
    }

    Supplier<Double> defineInRange(String path, double value, double min, double max) {
        return builder.defineInRange(path, value, min, max);
    }

    Supplier<Integer> defineInRange(String path, int value, int min, int max) {
        return builder.defineInRange(path, value, min, max);
    }

    <T> Supplier<List<? extends T>> defineListAllowEmpty(String path, List<? extends T> value, Supplier<T> added, Predicate<Object> valid) {
        return builder.defineListAllowEmpty(path, value, added, valid);
    }

    HornConfigSpec build() {
        return new HornConfigSpec(builder.build());
    }
}

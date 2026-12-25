package com.radaeli.create_horns.config;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraftforge.common.ForgeConfigSpec;

/** The part of the configuration builder that the mod uses, with the names of the newer one. */
final class HornConfigBuilder {
    private final ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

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
        return builder.defineListAllowEmpty(List.of(path), () -> value, valid);
    }

    HornConfigSpec build() {
        return new HornConfigSpec(builder.build());
    }
}

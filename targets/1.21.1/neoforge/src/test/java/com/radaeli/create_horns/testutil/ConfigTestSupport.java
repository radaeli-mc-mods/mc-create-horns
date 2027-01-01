package com.radaeli.create_horns.testutil;

import java.util.function.Consumer;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec;

import com.simibubi.create.infrastructure.config.AllConfigs;

import com.radaeli.create_horns.config.HornConfigSpec;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.config.HornsServerConfig;

/**
 * Loads {@link HornsServerConfig#SPEC} and {@link HornsClientConfig#SPEC} with fresh in-memory NightConfig
 * instances so tests can mutate and reload configs deterministically without touching disk or leaking state.
 */
public final class ConfigTestSupport {
    private static CommentedConfig serverConfig;
    private static CommentedConfig clientConfig;

    private ConfigTestSupport() {}

    public static void loadDefaults() {
        serverConfig = applyDefaults(HornsServerConfig.SPEC);
        clientConfig = applyDefaults(HornsClientConfig.SPEC);
    }

    public static void setServer(String path, Object value) {
        if (serverConfig == null) serverConfig = applyDefaults(HornsServerConfig.SPEC);
        serverConfig.set(path, value);
        accept(HornsServerConfig.SPEC, serverConfig);
    }

    public static void setClient(String path, Object value) {
        if (clientConfig == null) clientConfig = applyDefaults(HornsClientConfig.SPEC);
        clientConfig.set(path, value);
        accept(HornsClientConfig.SPEC, clientConfig);
    }

    public static void reloadServer(Consumer<CommentedConfig> mutator) {
        CommentedConfig next = serverConfig == null ? CommentedConfig.inMemory() : CommentedConfig.copy(serverConfig);
        mutator.accept(next);
        HornsServerConfig.SPEC.spec().correct(next);
        serverConfig = next;
        accept(HornsServerConfig.SPEC, serverConfig);
    }

    public static void reloadClient(Consumer<CommentedConfig> mutator) {
        CommentedConfig next = clientConfig == null ? CommentedConfig.inMemory() : CommentedConfig.copy(clientConfig);
        mutator.accept(next);
        HornsClientConfig.SPEC.spec().correct(next);
        clientConfig = next;
        accept(HornsClientConfig.SPEC, clientConfig);
    }

    public static void resetAll() {
        loadDefaults();
    }

    /** The server config of Create, for what reads it, such as the range of a Redstone Link. */
    public static void loadCreateServerDefaults() {
        ModConfigSpec spec = AllConfigs.server().specification;
        CommentedConfig cfg = CommentedConfig.inMemory();
        spec.correct(cfg);
        spec.acceptConfig(loaded(cfg));
    }

    public static void unloadCreateServer() {
        AllConfigs.server().specification.acceptConfig(null);
    }

    private static CommentedConfig applyDefaults(HornConfigSpec spec) {
        CommentedConfig cfg = CommentedConfig.inMemory();
        spec.spec().correct(cfg);
        accept(spec, cfg);
        return cfg;
    }

    private static void accept(HornConfigSpec spec, CommentedConfig cfg) {
        spec.spec().acceptConfig(loaded(cfg));
    }

    private static IConfigSpec.ILoadedConfig loaded(CommentedConfig cfg) {
        try {
            Class<?> cls = Class.forName("net.neoforged.fml.config.LoadedConfig");
            var ctor = cls.getDeclaredConstructor(CommentedConfig.class, java.nio.file.Path.class,
                    net.neoforged.fml.config.ModConfig.class);
            ctor.setAccessible(true);
            return (IConfigSpec.ILoadedConfig) ctor.newInstance(cfg, null, null);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}

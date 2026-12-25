package com.radaeli.create_horns.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;

/** The scenarios of 1.20.1, the same ones on every loader. Their names start with the ID in docs/matriz-regressao.md. */
public final class HornGameTests {
    static final String STRUCTURE = "create_horns_gametest:empty";
    private final List<TestFunction> tests = new ArrayList<>();

    @GameTestGenerator
    public static List<TestFunction> all() {
        HornGameTests suite = new HornGameTests();
        CatalogScenarios.register(suite);
        BlockScenarios.register(suite);
        SoundScenarios.register(suite);
        VehicleScenarios.register(suite);
        WorldScenarios.register(suite);
        return suite.tests;
    }

    /** Runs next to the others: it may only touch what is in its own place. */
    void add(String name, Consumer<GameTestHelper> scenario) {
        add("shared", name, 200, scenario);
    }

    /** Runs with the others of the same batch, after the batch before ended. */
    void add(String batch, String name, int maxTicks, Consumer<GameTestHelper> scenario) {
        tests.add(new TestFunction("create_horns_" + batch, "create_horns." + name, STRUCTURE, maxTicks, 0, true, scenario));
    }
}

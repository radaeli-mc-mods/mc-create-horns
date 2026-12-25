package com.radaeli.create_horns.gametest.client;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tests that play the game: a real client opens a world, uses the mod, and closes. The scenarios are the same on every
 * loader, run one after the other in one world, and their names start with the ID in docs/matriz-regressao.md.
 *
 * <p>They run in a thread of their own, so a scenario reads from top to bottom and waits for the game; {@link Game} takes
 * each step to the thread it belongs to.
 */
public final class ClientTests {
    static final Logger LOGGER = LoggerFactory.getLogger("horns client tests");
    /** Where the JUnit report goes. The tests only run when it is set. */
    private static final String REPORT = System.getProperty("create_horns.clientTestReport");

    interface Scenario {
        void run(Game game) throws Exception;
    }

    private record Case(String name, double seconds, Throwable problem) {}

    private final Game game = new Game();
    private final LogWatch log = new LogWatch();
    private final List<Case> cases = new ArrayList<>();
    private final File report = new File(REPORT);

    private ClientTests() {}

    /** Called by each loader when the mod is made, before the game reads its models and sounds. */
    public static void start() {
        if (REPORT == null) return;
        ClientTests tests = new ClientTests();
        tests.log.watch();
        Thread thread = new Thread(tests::run, "horns-client-tests");
        thread.setDaemon(true);
        thread.start();
    }

    private void run() {
        try {
            if (test("setup_world", Game::createWorld)) ClientScenarios.register(this::test);
            test("multi_03_log_has_no_problem", g -> log.check());
        } catch (Throwable unexpected) {
            cases.add(new Case("run", 0, unexpected));
        }
        try {
            write();
        } catch (IOException e) {
            LOGGER.error("No report", e);
        }
        game.stop();
    }

    /** @return whether it passed */
    private boolean test(String name, Scenario scenario) {
        LOGGER.info("Running {}", name);
        long began = System.nanoTime();
        Throwable problem = null;
        try {
            scenario.run(game);
        } catch (Throwable failure) {
            problem = failure;
            LOGGER.error("{} failed", name, failure);
            game.screenshot(new File(report.getParentFile(), name + ".png"));
        }
        cases.add(new Case(name, (System.nanoTime() - began) / 1e9, problem));
        try {
            game.reset();
        } catch (Throwable failure) {
            // Only the first one tells what happened
            if (problem == null) cases.add(new Case(name + "_cleanup", 0, failure));
        }
        return problem == null;
    }

    private void write() throws IOException {
        try (PrintWriter out = new PrintWriter(report, StandardCharsets.UTF_8)) {
            out.printf("<testsuite name=\"clientTest\" tests=\"%d\" failures=\"%d\">%n", cases.size(),
                    cases.stream().filter(c -> c.problem != null).count());
            for (Case c : cases) {
                out.printf(Locale.ROOT, "  <testcase classname=\"clientTest\" name=\"create_horns.%s\" time=\"%.2f\">", c.name, c.seconds);
                if (c.problem != null) out.printf("<failure message=\"%s\"/>", escape(c.problem.toString()));
                out.println("</testcase>");
            }
            out.println("</testsuite>");
        }
    }

    private static String escape(String text) {
        StringBuilder out = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c < ' ') out.append(' ');
            else if (c > '~' || "<>&\"".indexOf(c) >= 0) out.append("&#").append((int) c).append(';');
            else out.append(c);
        }
        return out.toString();
    }
}

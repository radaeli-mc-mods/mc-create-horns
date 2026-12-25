package com.radaeli.create_horns.gametest.client;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;

import static com.radaeli.create_horns.gametest.client.Game.that;

/** Collects what the game complains about in the mod: a model or a sound that is missing, or an exception it survived. */
final class LogWatch extends AbstractAppender {
    private final List<String> problems = new CopyOnWriteArrayList<>();

    LogWatch() {
        super("horns client tests", null, null, true); // the only constructor in the Log4j of every loader
    }

    void watch() {
        start();
        ((Logger) LogManager.getRootLogger()).addAppender(this);
    }

    @Override
    public void append(LogEvent event) {
        if (!event.getLevel().isMoreSpecificThan(Level.WARN) || event.getLoggerName().equals("horns client tests")) return;
        String text = event.getMessage().getFormattedMessage();
        if (text.startsWith("Configuration file") && text.endsWith("Correcting")) return; // a new file starts empty
        for (Throwable cause = event.getThrown(); cause != null; cause = cause.getCause()) {
            text += " " + cause;
            for (StackTraceElement at : cause.getStackTrace()) if (at.getClassName().startsWith("com.radaeli.")) text += " at " + at;
        }
        if (text.replace("create_horns_gametest", "").matches("(?s).*(create_horns|com\\.radaeli\\.).*")) problems.add(text);
    }

    void check() {
        that(problems.isEmpty(), problems.size() + " problems in the log: " + problems.stream().distinct().limit(10).toList());
    }
}

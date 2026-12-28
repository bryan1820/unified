package com.universalunifier.debug;

import com.mojang.logging.LogUtils;
import com.universalunifier.unification.UnificationRuntime;
import org.slf4j.Logger;

public final class UnifierLog {
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final String PREFIX = "[UniversalUnifier]";

    private UnifierLog() {}

    public static void info(String message, Object... args) {
        LOGGER.info(PREFIX + " " + message, args);
    }

    public static void warn(String message, Object... args) {
        LOGGER.warn(PREFIX + " WARNING: " + message, args);
    }

    public static void debug(String message, Object... args) {
        if (UnificationRuntime.config().debug()) {
            LOGGER.info(PREFIX + " DEBUG: " + message, args);
        }
    }

    public static void error(String message, Throwable throwable) {
        LOGGER.error(PREFIX + " " + message, throwable);
    }
}

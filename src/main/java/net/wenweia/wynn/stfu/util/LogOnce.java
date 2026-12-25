package net.wenweia.wynn.stfu.util;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** STFU's log. Each problem is reported once per session, however often it happens. */
public final class LogOnce {

    private static final Logger LOGGER = LoggerFactory.getLogger("STFU");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private LogOnce() {}

    /** Logs {@code problem}, unless it was logged before. It also identifies the problem. */
    public static void warn(String problem) {
        warn(problem, null);
    }

    /** As {@link #warn(String)}, with the stack trace of {@code cause}, which may be null. */
    public static void warn(String problem, Throwable cause) {
        if (SEEN.add(problem)) LOGGER.warn(problem, cause);
    }

    /**
     * Runs {@code body}, and logs anything it throws. For event listeners: on Wynntils' bus, a throw
     * stops every listener after it.
     */
    public static void guard(String what, Runnable body) {
        check(
                what,
                () -> {
                    body.run();
                    return true;
                });
    }

    /** As {@link #guard}, for a question. The answer is false if {@code body} throws. */
    public static boolean check(String what, BooleanSupplier body) {
        try {
            return body.getAsBoolean();
        } catch (RuntimeException | LinkageError e) {
            warn(what + " failed", e);
            return false;
        }
    }
}

package net.wenweia.wynn.stfu.util;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.LongSupplier;

/** Something to ask a server once. While there is no answer it asks again, but ever less often. */
public final class Question<T> {

    private static final long MINUTE = TimeUnit.MINUTES.toMillis(1);

    private final Function<String, CompletableFuture<T>> ask;
    private final LongSupplier clock;

    private String subject;
    private CompletableFuture<T> pending;
    private T answer;
    private int failures;
    private long askAgainAt;

    /** {@code ask} may fail or give null, which both count as no answer. */
    public Question(Function<String, CompletableFuture<T>> ask, LongSupplier clock) {
        this.ask = ask;
        this.clock = clock;
    }

    /** The answer about {@code subject}, or null while there is none. Never waits. */
    public T about(String subject) {
        if (!subject.equals(this.subject)) {
            this.subject = subject;
            pending = null;
            answer = null;
            failures = 0;
        }
        long now = clock.getAsLong();
        if (answer == null && pending == null && (failures == 0 || now >= askAgainAt)) {
            pending =
                    CompletableFuture.completedFuture(subject)
                            .thenCompose(ask)
                            .orTimeout(1, TimeUnit.MINUTES)
                            .exceptionally(failure -> null);
        }
        if (pending != null && pending.isDone()) {
            answer = pending.join();
            pending = null;
            failures = answer == null ? failures + 1 : 0;
            askAgainAt = now + failures * MINUTE;
        }
        return answer;
    }

    /** Whether the last subject got no answer so far, although it was asked. */
    public boolean failed() {
        return failures > 0;
    }
}

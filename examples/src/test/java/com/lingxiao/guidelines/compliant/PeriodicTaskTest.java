package com.lingxiao.guidelines.compliant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.UncheckedIOException;
import java.net.SocketTimeoutException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class PeriodicTaskTest {

    @Test
    void shouldRunAgainAfterReadTimeoutAndExposeTheOriginalError() {
        AtomicInteger calls = new AtomicInteger();
        AssertionError fatal = new AssertionError("Invalid snapshot");
        PeriodicTask task = new PeriodicTask(() -> {
            if (calls.incrementAndGet() == 1) {
                throw new UncheckedIOException(new SocketTimeoutException("Read timed out"));
            }
            throw fatal;
        });
        try (var scheduler = newScheduler()) {
            ScheduledFuture<?> series = scheduler.scheduleWithFixedDelay(task, 0, 1, TimeUnit.MILLISECONDS);
            assertExceptionalCompletion(series, fatal);
            assertThat(calls.get()).isEqualTo(2);
        }
    }

    @Test
    void shouldStopOnUnexpectedRuntimeException() {
        IllegalStateException unexpected = new IllegalStateException("Invalid polling state");
        PeriodicTask task = new PeriodicTask(() -> {
            throw unexpected;
        });
        try (var scheduler = newScheduler()) {
            ScheduledFuture<?> series = scheduler.scheduleAtFixedRate(task, 0, 1, TimeUnit.MILLISECONDS);
            assertExceptionalCompletion(series, unexpected);
        }
    }

    private static void assertExceptionalCompletion(ScheduledFuture<?> series, Throwable expected) {
        ExecutionException failure = assertThrows(ExecutionException.class, () -> series.get(5, TimeUnit.SECONDS));
        assertThat(failure.getCause()).isSameAs(expected);
        assertThat(series.isDone()).isTrue();
        assertThat(series.isCancelled()).isFalse();
    }

    // Each test registers exactly one series and closes its own scheduler.
    private static ScheduledThreadPoolExecutor newScheduler() {
        return new ScheduledThreadPoolExecutor(
                1, Thread.ofPlatform().name("poll-test-", 0).factory(), new ThreadPoolExecutor.AbortPolicy());
    }
}

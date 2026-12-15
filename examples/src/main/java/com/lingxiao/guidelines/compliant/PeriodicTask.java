package com.lingxiao.guidelines.compliant;

import java.io.UncheckedIOException;
import java.net.SocketTimeoutException;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** [CON-10] 只读轮询边界。仅当本次读取超时可安全跳过时，才允许下一周期继续。 */
public final class PeriodicTask implements Runnable {
    private static final Logger LOG = LoggerFactory.getLogger(PeriodicTask.class);
    private final Runnable poll;

    public PeriodicTask(Runnable poll) {
        this.poll = Objects.requireNonNull(poll);
    }

    @Override
    public void run() {
        try {
            poll.run();
        } catch (RuntimeException failure) {
            if (failure instanceof UncheckedIOException io && io.getCause() instanceof SocketTimeoutException) {
                LOG.warn("Polling timed out, skipping this cycle", failure);
                return;
            }
            LOG.error("Polling stopped after unexpected failure", failure);
            throw failure;
        } catch (Error error) {
            LOG.error("Polling stopped after fatal error", error);
            throw error;
        }
    }
}

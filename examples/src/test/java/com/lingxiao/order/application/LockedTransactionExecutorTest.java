package com.lingxiao.order.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

class LockedTransactionExecutorTest {

    @Test
    void shouldRejectWaitDurationsThatCannotBeRepresentedAsPositiveMilliseconds() {
        TransactionTemplate template = new TransactionTemplate(new RecordingTransactionManager(new ArrayList<>()));

        assertThatThrownBy(() -> new LockedTransactionExecutor(template, Duration.ofNanos(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("lockWait must be positive");
        assertThatThrownBy(() -> new LockedTransactionExecutor(template, Duration.ofSeconds(Long.MAX_VALUE)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("lockWait exceeds the supported millisecond range");
    }

    @Test
    void shouldUnlockAfterCommit() {
        List<String> events = new ArrayList<>();
        RecordingTransactionManager transactionManager = new RecordingTransactionManager(events);
        RecordingLock lock = new RecordingLock(events);
        LockedTransactionExecutor executor = new LockedTransactionExecutor(new TransactionTemplate(transactionManager));

        String result = executor.execute(lock, () -> {
            events.add("work");
            return "committed";
        });

        assertThat(result).isEqualTo("committed");
        assertThat(events).containsExactly("lock.acquire", "tx.begin", "work", "tx.commit", "lock.release");
    }

    @Test
    void shouldRollbackBeforeUnlockWhenWorkFails() {
        List<String> events = new ArrayList<>();
        RecordingTransactionManager transactionManager = new RecordingTransactionManager(events);
        RecordingLock lock = new RecordingLock(events);
        LockedTransactionExecutor executor = new LockedTransactionExecutor(new TransactionTemplate(transactionManager));

        assertThatThrownBy(() -> executor.execute(lock, () -> {
                    events.add("work");
                    throw new IllegalStateException("business failure");
                }))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("business failure");

        assertThat(events).containsExactly("lock.acquire", "tx.begin", "work", "tx.rollback", "lock.release");
    }

    @Test
    void shouldNotEnterTransactionOrUnlockWhenLockIsBusy() {
        List<String> events = new ArrayList<>();
        RecordingTransactionManager transactionManager = new RecordingTransactionManager(events);
        RecordingLock lock = new RecordingLock(events);
        lock.acquired = false;
        LockedTransactionExecutor executor = new LockedTransactionExecutor(new TransactionTemplate(transactionManager));

        assertThatThrownBy(() -> executor.execute(lock, () -> {
                    events.add("work");
                    return "unreachable";
                }))
                .isInstanceOf(LockedTransactionExecutor.LockBusyException.class);

        assertThat(events).containsExactly("lock.acquire");
    }

    @Test
    void shouldRejectAnActiveOuterTransactionBeforeLocking() {
        List<String> events = new ArrayList<>();
        RecordingTransactionManager transactionManager = new RecordingTransactionManager(events);
        RecordingLock lock = new RecordingLock(events);
        LockedTransactionExecutor executor = new LockedTransactionExecutor(new TransactionTemplate(transactionManager));
        org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            assertThatThrownBy(() -> executor.execute(lock, () -> "unreachable"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("outer transaction");
        } finally {
            org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(false);
        }

        assertThat(events).isEmpty();
    }

    @Test
    void shouldRestoreInterruptFlagAndAvoidUnlockWhenWaitingIsInterrupted() {
        List<String> events = new ArrayList<>();
        RecordingTransactionManager transactionManager = new RecordingTransactionManager(events);
        RecordingLock lock = new RecordingLock(events);
        lock.interrupted = true;
        LockedTransactionExecutor executor = new LockedTransactionExecutor(new TransactionTemplate(transactionManager));

        try {
            assertThatThrownBy(() -> executor.execute(lock, () -> "unreachable"))
                    .isInstanceOf(LockedTransactionExecutor.LockWaitInterruptedException.class);
            assertThat(Thread.interrupted()).isTrue();
        } finally {
            Thread.interrupted();
        }

        assertThat(events).containsExactly("lock.acquire");
    }

    @Test
    void shouldKeepCommittedResultWhenUnlockFails() {
        List<String> events = new ArrayList<>();
        RecordingTransactionManager transactionManager = new RecordingTransactionManager(events);
        RecordingLock lock = new RecordingLock(events);
        lock.unlockFailure = new IllegalStateException("lease expired");
        LockedTransactionExecutor executor = new LockedTransactionExecutor(new TransactionTemplate(transactionManager));

        assertThatCode(() ->
                        assertThat(executor.execute(lock, () -> "committed")).isEqualTo("committed"))
                .doesNotThrowAnyException();
        assertThat(events).containsExactly("lock.acquire", "tx.begin", "tx.commit", "lock.release");
        assertThat(executor.unlockFailureCount()).isOne();
    }

    @Test
    void shouldFailBeforeDatabaseWorkWhenTemplateDoesNotStartActualTransaction() {
        List<String> events = new ArrayList<>();
        RecordingTransactionManager transactionManager = new RecordingTransactionManager(events, false);
        RecordingLock lock = new RecordingLock(events);
        LockedTransactionExecutor executor = new LockedTransactionExecutor(new TransactionTemplate(transactionManager));

        assertThatThrownBy(() -> executor.execute(lock, () -> {
                    events.add("work");
                    return "unreachable";
                }))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("TransactionTemplate must start an actual transaction");

        assertThat(events).containsExactly("lock.acquire", "tx.begin", "tx.rollback", "lock.release");
    }

    private static final class RecordingLock implements LockedTransactionExecutor.OwnedLock {

        private final List<String> events;
        private boolean acquired = true;
        private boolean interrupted;
        private @Nullable RuntimeException unlockFailure;

        private RecordingLock(List<String> events) {
            this.events = events;
        }

        @Override
        public boolean tryLock(long waitTime, TimeUnit unit) throws InterruptedException {
            events.add("lock.acquire");
            if (interrupted) {
                throw new InterruptedException("test interrupt");
            }
            return acquired;
        }

        @Override
        public void unlockIfOwned() {
            events.add("lock.release");
            if (unlockFailure != null) {
                throw unlockFailure;
            }
        }
    }

    private static final class RecordingTransactionManager implements PlatformTransactionManager {

        private final List<String> events;
        private final boolean markActualTransaction;

        private RecordingTransactionManager(List<String> events) {
            this(events, true);
        }

        private RecordingTransactionManager(List<String> events, boolean markActualTransaction) {
            this.events = events;
            this.markActualTransaction = markActualTransaction;
        }

        @Override
        public TransactionStatus getTransaction(@Nullable TransactionDefinition definition)
                throws TransactionException {
            events.add("tx.begin");
            if (markActualTransaction) {
                org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(
                        true);
            }
            return new DefaultTransactionStatus("recording", new Object(), true, true, false, false, false, null);
        }

        @Override
        public void commit(TransactionStatus status) throws TransactionException {
            events.add("tx.commit");
            org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(false);
        }

        @Override
        public void rollback(TransactionStatus status) throws TransactionException {
            events.add("tx.rollback");
            org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(false);
        }
    }
}

package com.lingxiao.order.application;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * [CON-08] 的默认顺序样例。锁只负责削峰，数据库事务负责业务原子性。
 */
public final class LockedTransactionExecutor {

    private static final Logger log = LoggerFactory.getLogger(LockedTransactionExecutor.class);
    private static final Duration DEFAULT_WAIT = Duration.ofMillis(200);

    private final TransactionTemplate transactionTemplate;
    private final Duration lockWait;
    private final LongAdder unlockFailureCount = new LongAdder();

    public LockedTransactionExecutor(TransactionTemplate transactionTemplate) {
        this(transactionTemplate, DEFAULT_WAIT);
    }

    public LockedTransactionExecutor(TransactionTemplate transactionTemplate, Duration lockWait) {
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate, "transactionTemplate");
        this.lockWait = Objects.requireNonNull(lockWait, "lockWait");
        final long lockWaitMillis;
        try {
            lockWaitMillis = lockWait.toMillis();
        } catch (ArithmeticException overflow) {
            throw new IllegalArgumentException("lockWait exceeds the supported millisecond range", overflow);
        }
        if (lockWaitMillis <= 0) {
            throw new IllegalArgumentException("lockWait must be positive");
        }
    }

    /**
     * 在事务外获取锁，提交或回滚完成后再释放锁。
     *
     * @param lock 带持有者校验的锁
     * @param databaseWork 只包含本地数据库操作的事务体
     * @param <T> 业务结果类型
     * @return 事务体结果
     */
    public <T> T execute(OwnedLock lock, Supplier<T> databaseWork) {
        Objects.requireNonNull(lock, "lock");
        Objects.requireNonNull(databaseWork, "databaseWork");
        assertNoActiveTransaction();

        final boolean acquired;
        try {
            acquired = lock.tryLock(lockWait.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new LockWaitInterruptedException(interrupted);
        }
        if (!acquired) {
            throw new LockBusyException();
        }

        try {
            return transactionTemplate.execute(status -> {
                assertActualTransactionActive();
                return databaseWork.get();
            });
        } finally {
            try {
                lock.unlockIfOwned();
            } catch (RuntimeException unlockFailure) {
                unlockFailureCount.increment();
                log.warn("Failed to release owned lock after transaction completion", unlockFailure);
                // Keep the business exception or committed result authoritative. The lease is the fallback.
            }
        }
    }

    public long unlockFailureCount() {
        return unlockFailureCount.sum();
    }

    private static void assertActualTransactionActive() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("TransactionTemplate must start an actual transaction");
        }
    }

    private static void assertNoActiveTransaction() {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Locked transaction entry must not join an outer transaction");
        }
    }

    public interface OwnedLock {

        boolean tryLock(long waitTime, TimeUnit unit) throws InterruptedException;

        void unlockIfOwned();
    }

    public static final class LockBusyException extends RuntimeException {

        public LockBusyException() {
            super("Could not acquire lock within the wait time");
        }
    }

    public static final class LockWaitInterruptedException extends RuntimeException {

        public LockWaitInterruptedException(InterruptedException cause) {
            super("Interrupted while waiting for lock", cause);
        }
    }
}

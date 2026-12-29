package com.lingxiao.order.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** [CON-11][TXN-06][TXN-07][TST-07] 可控时钟和独立提交的存储替身，每例独占数据库。 */
class RecoveryProtocolIntegrationTest {
    private final DataSource source = OrderCouponIntegrationFixture.createDataSource();
    private final JdbcClient db = JdbcClient.create(source);
    private final TransactionTemplate tx = new TransactionTemplate(new DataSourceTransactionManager(source));

    @Test
    void shouldRejectOldGenerationWhileSameWorkerIsRunningAgain() throws Exception {
        seedTask();
        CountDownLatch claimed = new CountDownLatch(1);
        CountDownLatch resume = new CountDownLatch(1);
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var delayed = workers.submit(() -> resumeOldWorker(claimed, resume));
            try {
                assertThat(claimed.await(10, TimeUnit.SECONDS)).isTrue();
                assertThat(readTask()).isEqualTo(new Task(2, "RUNNING", 0, 0));
                advanceToExpiry();
                assertThat(claimExpiredTask()).isOne();
                assertThat(publish(3, 2)).isOne();
                assertThat(readTask()).isEqualTo(new Task(3, "RUNNING", 2, 2));
            } finally {
                resume.countDown();
            }
            assertThat(delayed.get(10, TimeUnit.SECONDS)).isZero();
            assertThat(readTask()).isEqualTo(new Task(3, "RUNNING", 2, 2));
            assertThat(finish(2)).isZero();
            assertThat(finish(3)).isOne();
            assertThat(publish(3, 9)).isZero();
            assertThat(readTask()).isEqualTo(new Task(3, "DONE", 2, 2));
        }
    }

    private int resumeOldWorker(CountDownLatch claimed, CountDownLatch resume) throws InterruptedException {
        assertThat(claimExpiredTask()).isOne();
        claimed.countDown();
        assertThat(resume.await(10, TimeUnit.SECONDS)).isTrue();
        return publish(2, 1);
    }

    @Test
    void shouldRejectExpiredWorkEvenBeforeTheNextRecoveryScan() {
        seedTask();
        assertThat(claimExpiredTask()).isOne();
        assertThat(claimExpiredTask()).as("restart before expiry").isZero();
        advanceToExpiry();
        assertThat(publish(2, 1)).isZero();
        assertThat(finish(2)).isZero();
        assertThat(readTask()).isEqualTo(new Task(2, "RUNNING", 0, 0));
        assertThat(claimExpiredTask()).as("later periodic scan").isOne();
        assertThat(publish(3, 2)).isOne();
        assertThat(finish(3)).isOne();
        assertThat(readTask()).isEqualTo(new Task(3, "DONE", 2, 2));
    }

    @Test
    void shouldRollBackCheckpointWhenReportIsMissing() {
        seedTask();
        assertThat(claimExpiredTask()).isOne();
        assertThat(db.sql("DELETE FROM report WHERE task_id = 7").update()).isOne();
        assertThatThrownBy(() -> publish(2, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("missing report");
        assertThat(db.sql("SELECT cursor_id FROM task WHERE id = 7 AND generation = 2")
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    private void seedTask() {
        db.sql("CREATE TABLE test_clock (id INT PRIMARY KEY, tick INT NOT NULL)")
                .update();
        db.sql("CREATE TABLE task (id INT PRIMARY KEY, worker VARCHAR(20), generation INT, "
                        + "state_code VARCHAR(20), lease_end INT, cursor_id INT)")
                .update();
        db.sql("CREATE TABLE report (task_id INT PRIMARY KEY, repaired INT)").update();
        assertThat(db.sql("INSERT INTO test_clock (id, tick) VALUES (1, 10)").update())
                .isOne();
        assertThat(db.sql("INSERT INTO task (id, worker, generation, state_code, lease_end, cursor_id) "
                                + "VALUES (7, 'node', 1, 'RUNNING', 10, 0)")
                        .update())
                .isOne();
        assertThat(db.sql("INSERT INTO report (task_id, repaired) VALUES (7, 0)")
                        .update())
                .isOne();
    }

    private void advanceToExpiry() {
        assertThat(db.sql("UPDATE test_clock SET tick = 20 WHERE id = 1 AND tick = 10")
                        .update())
                .isOne();
    }

    private int claimExpiredTask() {
        return db.sql("""
                UPDATE task SET generation = generation + 1, worker = 'node',
                  lease_end = (SELECT tick FROM test_clock WHERE id = 1) + 10
                WHERE id = 7 AND state_code = 'RUNNING'
                  AND lease_end <= (SELECT tick FROM test_clock WHERE id = 1)
                """).update();
    }

    private int publish(int generation, int count) {
        // 反例：业务写单独提交，最后才检查执行权。这里先裁决并持锁至两表一起提交。
        return tx.execute(status -> publishIfCurrent(generation, count));
    }

    private int publishIfCurrent(int generation, int count) {
        int changed = db.sql("""
                UPDATE task SET cursor_id = :count
                WHERE id = 7 AND worker = 'node' AND generation = :generation AND state_code = 'RUNNING'
                  AND lease_end > (SELECT tick FROM test_clock WHERE id = 1)
                """)
                .param("generation", generation)
                .param("count", count)
                .update();
        if (changed == 0) {
            return 0;
        }
        if (changed != 1) {
            throw new IllegalStateException("unexpected task count");
        }
        int reported = db.sql("UPDATE report SET repaired = :count WHERE task_id = 7")
                .param("count", count)
                .update();
        if (reported != 1) {
            throw new IllegalStateException("missing report");
        }
        return changed;
    }

    private int finish(int generation) {
        return db.sql("""
                UPDATE task SET state_code = 'DONE'
                WHERE id = 7 AND worker = 'node' AND generation = :generation AND state_code = 'RUNNING'
                  AND lease_end > (SELECT tick FROM test_clock WHERE id = 1)
                """).param("generation", generation).update();
    }

    private Task readTask() {
        return db.sql("""
                SELECT t.generation, t.state_code, t.cursor_id, r.repaired
                FROM task t JOIN report r ON r.task_id = t.id WHERE t.id = 7
                """)
                .query((rs, row) -> new Task(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4)))
                .single();
    }

    private record Task(int generation, String state, int cursor, int repaired) {}

    @Test
    void shouldReconcileAnInterruptedWriteByItsOriginalIdentity() {
        JdbcClient store = JdbcClient.create(OrderCouponIntegrationFixture.createDataSource());
        seedIntent(store);
        assertThatThrownBy(() -> writeAndInterrupt(store))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("after write, before registration");
        assertThat(intentState()).isEqualTo("PENDING");
        assertThat(store.sql("SELECT contents FROM objects WHERE op_id = 8")
                        .query(String.class)
                        .single())
                .isEqualTo("portrait");
        assertThat(reconcilePending(store)).isOne();
        assertThat(reconcilePending(store)).isZero();
        assertThat(intentState()).isEqualTo("REGISTERED");
        assertThat(store.sql("SELECT contents FROM objects WHERE op_id = 8 ORDER BY write_id LIMIT 2")
                        .query(String.class)
                        .list())
                .containsExactly("portrait");
    }

    @Test
    void shouldRetainUnresolvedIntentWithoutDeletingAnotherObject() {
        JdbcClient store = JdbcClient.create(OrderCouponIntegrationFixture.createDataSource());
        seedIntent(store);
        assertThat(store.sql("INSERT INTO objects (op_id, contents) VALUES (9, 'portrait')")
                        .update())
                .isOne();
        assertThat(reconcilePending(store)).isZero();
        assertThat(intentState()).isEqualTo("PENDING");
        // 同一操作 ID 下仅大小写不同的内容也不能当成原对象。
        assertThat(store.sql("INSERT INTO objects (op_id, contents) VALUES (8, 'Portrait')")
                        .update())
                .isOne();
        assertThat(reconcilePending(store)).isZero();
        assertThat(intentState()).isEqualTo("PENDING");
        assertThat(store.sql("SELECT contents FROM objects ORDER BY op_id LIMIT 2")
                        .query(String.class)
                        .list())
                .containsExactly("Portrait", "portrait");
    }

    @Test
    void shouldKeepIntentPendingWhenMultipleObjectsMatchTheSameIdentity() {
        JdbcClient store = JdbcClient.create(OrderCouponIntegrationFixture.createDataSource());
        seedIntent(store);
        assertThat(store.sql("INSERT INTO objects (op_id, contents) VALUES (8, 'portrait'), (8, 'portrait')")
                        .update())
                .isEqualTo(2);

        assertThatThrownBy(() -> reconcilePending(store))
                .isInstanceOf(org.springframework.dao.IncorrectResultSizeDataAccessException.class);
        assertThat(intentState()).isEqualTo("PENDING");
        assertThat(store.sql("SELECT contents FROM objects WHERE op_id = 8 ORDER BY write_id")
                        .query(String.class)
                        .list())
                .containsExactly("portrait", "portrait");
    }

    private void seedIntent(JdbcClient store) {
        store.sql("CREATE TABLE objects (write_id INT AUTO_INCREMENT PRIMARY KEY, op_id INT, contents VARCHAR(20))")
                .update();
        db.sql("CREATE TABLE intent (op_id INT PRIMARY KEY, expected_body VARBINARY(80), state_code VARCHAR(20))")
                .update();
        assertThat(db.sql("INSERT INTO intent (op_id, expected_body, state_code) VALUES (8, :body, 'PENDING')")
                        .param("body", "portrait".getBytes(StandardCharsets.UTF_8))
                        .update())
                .isOne();
    }

    private void writeAndInterrupt(JdbcClient store) {
        assertThat(store.sql("INSERT INTO objects (op_id, contents) VALUES (8, 'portrait')")
                        .update())
                .isOne();
        throw new IllegalStateException("after write, before registration");
    }

    private String intentState() {
        return db.sql("SELECT state_code FROM intent WHERE op_id = 8")
                .query(String.class)
                .single();
    }

    private int reconcilePending(JdbcClient store) {
        var pending = db.sql("SELECT op_id FROM intent WHERE state_code = 'PENDING' ORDER BY op_id LIMIT 1")
                .query(Integer.class)
                .optional();
        if (pending.isEmpty()) {
            return 0;
        }
        int id = pending.orElseThrow();
        var actual = store.sql("SELECT contents FROM objects WHERE op_id = :id ORDER BY write_id LIMIT 2")
                .param("id", id)
                .query(String.class)
                .optional();
        if (actual.isEmpty()) {
            return 0;
        }
        return db.sql("""
                UPDATE intent SET state_code = 'REGISTERED'
                WHERE op_id = :id AND state_code = 'PENDING' AND expected_body = :body
                """)
                .param("id", id)
                .param("body", actual.orElseThrow().getBytes(StandardCharsets.UTF_8))
                .update();
    }

    @Test
    void shouldKeepAGapUntilDurableHandoffAndRecoverItOnce() {
        db.sql("CREATE TABLE work_item (id INT PRIMARY KEY, state_code VARCHAR(20) NOT NULL)")
                .update();
        db.sql("CREATE TABLE scan_progress (id INT PRIMARY KEY, cursor_id INT)").update();
        assertThat(db.sql("INSERT INTO scan_progress (id, cursor_id) VALUES (1, 0)")
                        .update())
                .isOne();
        assertThat(db.sql("INSERT INTO work_item (id, state_code) VALUES (1, 'NEW'), (501, 'NEW')")
                        .update())
                .isEqualTo(2);
        var page = db.sql("SELECT id FROM work_item WHERE id > 0 ORDER BY id LIMIT 2")
                .query((rs, row) -> rs.getInt(1))
                .list();
        assertThat(page).containsExactly(1, 501);
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> failFirstItem()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("item 1 rolled back");
        assertThat(db.sql("UPDATE work_item SET state_code = 'DONE' WHERE id = 501 AND state_code = 'NEW'")
                        .update())
                .isOne();
        assertThat(advanceCursor(page.getLast())).isZero();
        assertThat(cursor()).isZero();
        assertThat(doneIds()).containsExactly(501);
        assertThat(db.sql("UPDATE work_item SET state_code = 'RETRY' WHERE id = 1 AND state_code = 'NEW'")
                        .update())
                .isOne();
        assertThat(advanceCursor(page.getLast())).isOne();
        assertThat(cursor()).isEqualTo(501);
        assertThat(doneIds()).containsExactly(501);
        assertThat(retryPending()).isOne();
        assertThat(retryPending()).isZero();
        assertThat(doneIds()).containsExactly(1, 501);
    }

    private void failFirstItem() {
        assertThat(db.sql("UPDATE work_item SET state_code = 'DONE' WHERE id = 1 AND state_code = 'NEW'")
                        .update())
                .isOne();
        throw new IllegalStateException("item 1 rolled back");
    }

    private int advanceCursor(int lastRead) {
        // 固定候选集，只有 DONE 和可独立重试的 RETRY 允许越过。反例是仅按最大已读 ID 推进。
        return db.sql("""
                UPDATE scan_progress SET cursor_id = :lastRead WHERE id = 1 AND cursor_id < :lastRead
                  AND NOT EXISTS (SELECT 1 FROM work_item WHERE id <= :lastRead
                    AND state_code NOT IN ('DONE', 'RETRY'))
                """).param("lastRead", lastRead).update();
    }

    private int cursor() {
        return db.sql("SELECT cursor_id FROM scan_progress WHERE id = 1")
                .query(Integer.class)
                .single();
    }

    private int retryPending() {
        return db.sql("UPDATE work_item SET state_code = 'DONE' WHERE state_code = 'RETRY' AND id BETWEEN 1 AND 501")
                .update();
    }

    private List<Integer> doneIds() {
        return db.sql("SELECT id FROM work_item WHERE state_code = 'DONE' ORDER BY id LIMIT 2")
                .query((rs, row) -> rs.getInt(1))
                .list();
    }
}

package com.lingxiao.order.application;

import com.lingxiao.order.adapter.OrderCouponEndpoint;
import com.lingxiao.order.domain.AuthenticatedBuyer;
import com.lingxiao.order.domain.BuyerAuthContext;
import com.lingxiao.order.domain.CouponQuote;
import com.lingxiao.order.domain.CouponQuoteGateway;
import com.lingxiao.order.infrastructure.JdbcCouponQuoteGateway;
import com.lingxiao.order.infrastructure.JdbcIdempotencyRepository;
import com.lingxiao.order.infrastructure.JdbcOrderRepository;
import com.lingxiao.order.infrastructure.JdbcUserCouponRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
import org.h2.jdbcx.JdbcDataSource;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/** 两种数据库共用真实的样板入口、事务管理器和仓储。 */
abstract class OrderCouponIntegrationFixture {

    static final Long TENANT_ID = 10L;
    static final Long BUYER_ID = 2001L;
    static final ZoneId BIZ_ZONE = ZoneId.of("Asia/Shanghai");

    JdbcClient jdbcClient;
    DataSource dataSource;
    TransactionTemplate transactionTemplate;
    LocalDateTime dbBaselineNow;
    OrderCouponDbSupport db;
    AtomicInteger quoteInvocationCount;
    AtomicReference<@Nullable Runnable> afterCouponRedeemHook;
    CouponQuoteGateway quoteGateway;
    private JdbcUserCouponRepository delegateCouponRepository;
    JdbcOrderRepository orderRepository;
    OrderCouponApplicationService applicationService;
    OrderCouponEndpoint endpoint;

    @BeforeEach
    void setUp() throws IOException {
        this.dataSource = createDataSource();
        this.jdbcClient = JdbcClient.create(dataSource);
        OrderCouponDbSupport.executeSchemaScript(this.jdbcClient, "/schema-order-coupon.sql");

        DataSourceTransactionManager txManager = new DataSourceTransactionManager(dataSource);
        this.transactionTemplate = new TransactionTemplate(txManager);
        this.dbBaselineNow = this.jdbcClient
                .sql("SELECT CURRENT_TIMESTAMP(3)")
                .query(LocalDateTime.class)
                .single();
        this.db = new OrderCouponDbSupport(dataSource, this.jdbcClient, TENANT_ID, BUYER_ID, this.dbBaselineNow);
        this.quoteInvocationCount = new AtomicInteger(0);
        this.afterCouponRedeemHook = new AtomicReference<>(null);

        BuyerAuthContext authContext = () -> new AuthenticatedBuyer(TENANT_ID, BUYER_ID);
        Clock alignedClock = Clock.fixed(this.dbBaselineNow.atZone(BIZ_ZONE).toInstant(), BIZ_ZONE);
        JdbcCouponQuoteGateway delegateQuoteGateway = new JdbcCouponQuoteGateway(this.jdbcClient, alignedClock);
        CouponQuoteGateway countingQuoteGateway = (tenantId, buyerId, couponCode) -> {
            quoteInvocationCount.incrementAndGet();
            return delegateQuoteGateway.queryUsableQuote(tenantId, buyerId, couponCode);
        };

        this.delegateCouponRepository = new JdbcUserCouponRepository(this.jdbcClient);
        this.orderRepository = new JdbcOrderRepository(this.jdbcClient);
        this.quoteGateway = countingQuoteGateway;
        this.applicationService = new OrderCouponApplicationService(
                authContext,
                countingQuoteGateway,
                new JdbcIdempotencyRepository(this.jdbcClient),
                this::redeemAndRunHook,
                this.orderRepository,
                this.transactionTemplate);
        this.endpoint = new OrderCouponEndpoint(this.applicationService);
    }

    static DataSource createDataSource() {
        String name = "order_coupon_" + UUID.randomUUID().toString().replace("-", "");
        if (Boolean.getBoolean("lingxiao.test.mysql")) {
            return createMySqlDatabase(name);
        }
        JdbcDataSource h2 = new JdbcDataSource();
        h2.setURL("jdbc:h2:mem:" + name
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
                + ";LOCK_TIMEOUT=5000;INIT=SET TIME ZONE 'Asia/Shanghai'");
        h2.setUser("sa");
        h2.setPassword("");
        return h2;
    }

    /** 仅连接 verify-mysql.ps1 创建的本机临时容器，每例独占一个空库。 */
    private static DataSource createMySqlDatabase(String name) {
        String password = System.getenv("LINGXIAO_IT_PASSWORD");
        String port = System.getenv("LINGXIAO_IT_PORT");
        if (password == null || password.isBlank() || port == null || !port.matches("[0-9]{1,5}")) {
            throw new IllegalStateException("Run scripts/verify-mysql.ps1 to provision the isolated MySQL fixture");
        }
        String base = "jdbc:mysql://127.0.0.1:" + port + "/";
        String options = "?connectionTimeZone=%2B08:00&forceConnectionTimeZoneToSession=true"
                + "&connectTimeout=5000&socketTimeout=10000&characterEncoding=UTF-8";
        DriverManagerDataSource source = new DriverManagerDataSource(base + options, "root", password);
        JdbcClient.create(source).sql("CREATE DATABASE " + name).update();
        source.setUrl(base + name + options);
        return source;
    }

    OrderCouponEndpoint buildEndpointWithGateway(CouponQuoteGateway quoteGateway) {
        return new OrderCouponEndpoint(new OrderCouponApplicationService(
                () -> new AuthenticatedBuyer(TENANT_ID, BUYER_ID),
                quoteGateway,
                new JdbcIdempotencyRepository(this.jdbcClient),
                this.delegateCouponRepository,
                this.orderRepository,
                this.transactionTemplate));
    }

    OrderCouponEndpoint buildEndpointWithTransactionTemplate(TransactionTemplate template) {
        return new OrderCouponEndpoint(new OrderCouponApplicationService(
                () -> new AuthenticatedBuyer(TENANT_ID, BUYER_ID),
                this.quoteGateway,
                new JdbcIdempotencyRepository(this.jdbcClient),
                new JdbcUserCouponRepository(this.jdbcClient),
                this.orderRepository,
                template));
    }

    int redeemAndRunHook(Long tenantId, Long buyerId, String couponCode, Long orderId, CouponQuote quote) {
        int rows = delegateCouponRepository.redeemIfUnusedAndUnexpired(tenantId, buyerId, couponCode, orderId, quote);
        Runnable hook = afterCouponRedeemHook.getAndSet(null);
        if (hook != null) {
            hook.run();
        }
        return rows;
    }
}

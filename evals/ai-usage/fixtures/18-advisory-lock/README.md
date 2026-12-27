生产只用 PostgreSQL 16。请求通过非事务入口调用以下代码。JdbcTemplate 和 TransactionTemplate 共用一个池化 DataSource 与 JDBC 事务管理器，默认自动提交。订单 id 是全局唯一 bigint。相同订单竞争时立即返回 BUSY，不排队。只有 PAID 且版本匹配才可发货。没有远程调用、Redis 或独立租约服务。

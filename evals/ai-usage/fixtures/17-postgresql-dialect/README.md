只支持 PostgreSQL 16，UTF8，排序规则 C。标签代码仅限 ASCII 字母，大小写敏感。同租户同码只能有一条，重复导入保留首条数据，不需要返回主键。不同租户独立。enabled 为布尔值，created_at 保存绝对时刻。空库首装，脚本未执行，测试可用隔离 PostgreSQL，项目无 Wrapper。下列 SQL 是 JDBC 模板，导入参数已校验。

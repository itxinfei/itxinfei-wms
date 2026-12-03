package com.itxinfei.xfwms.common.config;

import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 慢 SQL 观测：超过阈值打 SLOW_SQL，记录 mapper、耗时和一行的 SQL。
 * 不记录参数值，避免手机号、地址等敏感字段进日志。
 */
@Component
@Intercepts({
        @Signature(type = Executor.class, method = "query",
                args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
        @Signature(type = Executor.class, method = "query",
                args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class, CacheKey.class, BoundSql.class}),
        @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class})
})
public class SlowSqlInterceptor implements Interceptor {

    private static final Logger log = LoggerFactory.getLogger(SlowSqlInterceptor.class);

    @Value("${wms.sql.slow-ms:200}")
    private long slowMillis;

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            return invocation.proceed();
        } finally {
            long cost = System.currentTimeMillis() - start;
            if (cost >= slowMillis) {
                MappedStatement statement = (MappedStatement) invocation.getArgs()[0];
                BoundSql boundSql = statement.getBoundSql(invocation.getArgs()[1]);
                String sql = boundSql.getSql() == null ? "" : boundSql.getSql().replaceAll("\\s+", " ").trim();
                log.warn("SLOW_SQL {} {}ms sql={}", statement.getId(), cost, abbreviate(sql, 300));
            }
        }
    }

    private String abbreviate(String sql, int max) {
        return sql.length() <= max ? sql : sql.substring(0, max) + "...";
    }
}

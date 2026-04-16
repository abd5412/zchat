package com.abd.imserver.config;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.reflect.Array;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Aspect
@Component
public class JdbcTemplateSqlLogAspect {

    private static final Logger log = LoggerFactory.getLogger(JdbcTemplateSqlLogAspect.class);

    @Around("execution(* org.springframework.jdbc.core.JdbcOperations.*(..))")
    public Object logSqlAndCost(ProceedingJoinPoint joinPoint) throws Throwable {
        Object[] args = joinPoint.getArgs();
        String sql = extractSql(args);
        List<Object> params = extractParams(args);
        String fullSql = fillSql(sql, params);

        long start = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            long costMs = (System.nanoTime() - start) / 1_000_000;
            log.info("jdbc execute success, costMs={}, sql={}", costMs, fullSql);
            return result;
        } catch (Throwable ex) {
            long costMs = (System.nanoTime() - start) / 1_000_000;
            log.error("jdbc execute failed, costMs={}, sql={}", costMs, fullSql, ex);
            throw ex;
        }
    }

    private String extractSql(Object[] args) {
        if (args == null || args.length == 0 || !(args[0] instanceof String)) {
            return "<unknown-sql>";
        }
        return (String) args[0];
    }

    private List<Object> extractParams(Object[] args) {
        List<Object> params = new ArrayList<Object>();
        if (args == null || args.length <= 1) {
            return params;
        }

        for (int i = 1; i < args.length; i++) {
            Object arg = args[i];
            if (arg == null) {
                params.add(null);
                continue;
            }

            if (isJdbcCallbackType(arg)) {
                continue;
            }

            if (arg instanceof Object[]) {
                Object[] objects = (Object[]) arg;
                for (Object object : objects) {
                    params.add(object);
                }
                continue;
            }

            if (arg.getClass().isArray()) {
                int length = Array.getLength(arg);
                for (int j = 0; j < length; j++) {
                    params.add(Array.get(arg, j));
                }
                continue;
            }

            if (arg instanceof Collection<?>) {
                Collection<?> collection = (Collection<?>) arg;
                params.addAll(collection);
                continue;
            }

            params.add(arg);
        }
        return params;
    }

    private boolean isJdbcCallbackType(Object arg) {
        return arg instanceof org.springframework.jdbc.core.RowMapper<?>
                || arg instanceof org.springframework.jdbc.core.ResultSetExtractor<?>
                || arg instanceof org.springframework.jdbc.core.RowCallbackHandler
                || arg instanceof org.springframework.jdbc.core.PreparedStatementSetter
                || arg instanceof org.springframework.jdbc.core.PreparedStatementCreator
                || arg instanceof org.springframework.jdbc.support.KeyHolder
                || arg instanceof Class<?>;
    }

    private String fillSql(String sql, List<Object> params) {
        if (sql == null || sql.isEmpty() || params.isEmpty()) {
            return sql;
        }

        StringBuilder sb = new StringBuilder(sql.length() + params.size() * 8);
        int paramIndex = 0;
        for (int i = 0; i < sql.length(); i++) {
            char ch = sql.charAt(i);
            if (ch == '?' && paramIndex < params.size()) {
                sb.append(formatValue(params.get(paramIndex++)));
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    private String formatValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof TemporalAccessor) {
            return "'" + value + "'";
        }
        String str = String.valueOf(value).replace("'", "''");
        return "'" + str + "'";
    }
}

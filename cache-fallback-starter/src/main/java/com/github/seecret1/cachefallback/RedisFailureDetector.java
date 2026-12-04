package com.github.seecret1.cachefallback;

import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;

final class RedisFailureDetector {

    private RedisFailureDetector() {
    }

    static boolean isRedisUnavailable(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof RedisConnectionFailureException
                    || current instanceof QueryTimeoutException) {
                return true;
            }

            String className = current.getClass().getName();
            if (className.startsWith("io.lettuce.core.")
                    && (className.contains("Connection") || className.contains("Timeout"))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}

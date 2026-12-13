package com.github.seecret1.cachefallback;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.cache.CacheAutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@AutoConfiguration(
        before = CacheAutoConfiguration.class,
        after = RedisAutoConfiguration.class
)
@EnableCaching
@ConditionalOnClass({RedisCacheManager.class, Caffeine.class, CircuitBreaker.class})
@ConditionalOnProperty(
        prefix = "app.cache.fallback",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
@EnableConfigurationProperties(CacheFallbackProperties.class)
public class CacheFallbackAutoConfiguration {

    @Bean
    CircuitBreakerRegistry redisCacheCircuitBreakerRegistry(CacheFallbackProperties properties) {
        var settings = properties.getFallback().getCircuitBreaker();
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowSize(settings.getSlidingWindowSize())
                .minimumNumberOfCalls(settings.getMinimumNumberOfCalls())
                .failureRateThreshold(settings.getFailureRateThreshold())
                .waitDurationInOpenState(settings.getWaitDurationInOpenState())
                .permittedNumberOfCallsInHalfOpenState(settings.getPermittedCallsInHalfOpenState())
                .recordException(RedisFailureDetector::isRedisUnavailable)
                .build();
        return CircuitBreakerRegistry.of(config);
    }

    @Bean
    CircuitBreaker redisCacheCircuitBreaker(CircuitBreakerRegistry registry) {
        CircuitBreaker circuitBreaker = registry.circuitBreaker("redis-cache");
        circuitBreaker.getEventPublisher().onStateTransition(event ->
                log.warn("Redis cache circuit breaker: {}", event.getStateTransition()));
        return circuitBreaker;
    }

    @Bean("fallbackRedisCacheManager")
    RedisCacheManager fallbackRedisCacheManager(
            RedisConnectionFactory connectionFactory,
            CacheFallbackProperties properties,
            ObjectMapper objectMapper
    ) {
        RedisSerializer<Object> serializer = redisValueSerializer(objectMapper);
        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(properties.getFallback().getRedisDefaultTtl())
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));

        Map<String, RedisCacheConfiguration> configurations = new HashMap<>();
        properties.getCacheNames().forEach(cacheName ->
                configurations.put(cacheName, defaults.entryTtl(properties.redisTtl(cacheName))));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaults)
                .withInitialCacheConfigurations(configurations)
                .build();
    }

    static RedisSerializer<Object> redisValueSerializer(ObjectMapper objectMapper) {
        ObjectMapper redisObjectMapper = objectMapper.copy();
        redisObjectMapper.registerModule(new JavaTimeModule());
        redisObjectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        redisObjectMapper.activateDefaultTyping(
                BasicPolymorphicTypeValidator.builder()
                        .allowIfSubType("com.github.seecret1")
                        .allowIfSubType("java.util")
                        .allowIfSubType("java.time")
                        .allowIfSubType("java.math")
                        .allowIfSubType(Number.class)
                        .allowIfSubType(Boolean.class)
                        .allowIfSubType(Character.class)
                        .allowIfSubType(String.class)
                        .build(),
                ObjectMapper.DefaultTyping.EVERYTHING,
                JsonTypeInfo.As.PROPERTY
        );
        return new GenericJackson2JsonRedisSerializer(redisObjectMapper);
    }

    @Bean("fallbackLocalCacheManager")
    CaffeineCacheManager fallbackLocalCacheManager(CacheFallbackProperties properties) {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        manager.setAllowNullValues(false);
        manager.setCaffeine(defaultCaffeine(properties));

        properties.getCacheNames().forEach(cacheName -> {
            Caffeine<Object, Object> builder = Caffeine.newBuilder()
                    .maximumSize(properties.maximumSize(cacheName))
                    .expireAfterWrite(properties.localTtl(cacheName));
            if (properties.getFallback().isRecordStats()) {
                builder.recordStats();
            }
            manager.registerCustomCache(cacheName, builder.build());
        });
        return manager;
    }

    private Caffeine<Object, Object> defaultCaffeine(CacheFallbackProperties properties) {
        Caffeine<Object, Object> builder = Caffeine.newBuilder()
                .maximumSize(properties.getFallback().getMaximumSize())
                .expireAfterWrite(properties.getFallback().getLocalDefaultTtl());
        if (properties.getFallback().isRecordStats()) {
            builder.recordStats();
        }
        return builder;
    }

    @Bean
    CacheRecoveryCoordinator cacheRecoveryCoordinator(
            @Qualifier("fallbackRedisCacheManager") CacheManager redis,
            @Qualifier("fallbackLocalCacheManager") CacheManager local,
            CacheFallbackProperties properties
    ) {
        return new CacheRecoveryCoordinator(
                redis, local, properties.getFallback().isClearOnRecovery());
    }

    @Bean
    RedisCircuitExecutor redisCircuitExecutor(
            CircuitBreaker redisCacheCircuitBreaker,
            CacheRecoveryCoordinator recoveryCoordinator
    ) {
        return new RedisCircuitExecutor(redisCacheCircuitBreaker, recoveryCoordinator);
    }

    @Bean
    @Primary
    CacheManager cacheManager(
            @Qualifier("fallbackRedisCacheManager") CacheManager redis,
            @Qualifier("fallbackLocalCacheManager") CacheManager local,
            RedisCircuitExecutor circuitExecutor,
            CacheFallbackProperties properties
    ) {
        return new FallbackCacheManager(
                redis, local, circuitExecutor, properties.getCacheNames());
    }
}

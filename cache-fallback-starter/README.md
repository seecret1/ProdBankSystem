# Cache fallback starter

Spring Boot starter that keeps Redis as the primary cache and uses an in-memory
Caffeine cache while Redis is unavailable. Redis calls are protected by a
Resilience4j circuit breaker.

## Behaviour

- successful Redis reads warm the local cache;
- Redis connection and timeout failures fall back to Caffeine;
- non-connectivity errors, such as serialization failures, are not hidden;
- after Redis becomes available, Redis and local cache regions are cleared and
  populated again lazily by application reads;
- local entries are deliberately not copied to Redis because they can be stale
  after missed invalidations during an outage.

## Use

```kotlin
implementation("com.github.seecret1:cache-fallback-starter:1.0.0-SNAPSHOT")
```

```yaml
app:
  cache:
    cache-names: users, cards
    caches:
      users:
        expiry: 10m
        local-expiry: 30s
        maximum-size: 10000
    fallback:
      enabled: true
      redis-default-ttl: 10m
      local-default-ttl: 30s
      maximum-size: 10000
      clear-on-recovery: true
      circuit-breaker:
        sliding-window-size: 3
        minimum-number-of-calls: 3
        failure-rate-threshold: 100
        wait-duration-in-open-state: 15s
        permitted-calls-in-half-open-state: 1
```

For local development, run `publishToMavenLocal`. Set `NEXUS_URL`,
`NEXUS_USERNAME`, and `NEXUS_PASSWORD` to publish the starter to the internal
repository used by CI and container builds.

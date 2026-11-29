# notification-rabbit-client

RabbitMQ adapter for publishing notification requests.

Add both artifacts to a producer service:

```kotlin
implementation("com.github.seecret1:notification-common:1.0.0-SNAPSHOT")
implementation("com.github.seecret1:notification-rabbit-client:1.0.0-SNAPSHOT")
```

Configure the destination:

```yaml
notification:
  client:
    exchange: bank.notifications.x
    routing-key: notification.requested.v1
```

Inject `NotificationPublisher` into application code. Spring Boot auto-configuration
supplies the RabbitMQ implementation. To move to another broker, replace this module
with another adapter implementing the same interface.

For operations that change business data and publish an event, use a transactional
outbox in the producer service so that the database update and event creation are
committed atomically.

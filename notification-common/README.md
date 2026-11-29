# notification-common

Transport-neutral notification contract shared by producers and `notification-service`.

The module contains:

- `NotificationRequestedEvent` and its enums;
- `NotificationPublisher`, which business services use without depending on RabbitMQ.

Transport implementations belong in separate modules, for example
`notification-rabbit-client`. A future Kafka implementation can provide the same
interface without changing business code.

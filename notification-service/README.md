# notification-service

Сервис принимает команды уведомлений из RabbitMQ, сохраняет их в PostgreSQL,
отдаёт пользователю через REST/WebSocket и асинхронно отправляет email.

Поддерживаются два канала доставки: уведомления на фронтенде (`IN_APP`)
и отправка писем (`EMAIL`).

## RabbitMQ topology

- exchange: `bank.notifications.x`
- routing key: `notification.requested.v1`
- input queue: `notification-service.commands.q`
- input DLQ: `notification-service.commands.dlq`
- email exchange: `notification.delivery.x`
- email queue: `notification-service.email.q`
- email DLQ: `notification-service.email.dlq`

## Локальная настройка RabbitMQ

Пользователь `guest` не может подключаться из другого Docker-контейнера. Один раз
создайте отдельный vhost и прикладного пользователя:

```powershell
docker exec rabbitmq rabbitmqctl add_vhost /bank
docker exec rabbitmq rabbitmqctl add_user notification-service notification-local-password
docker exec rabbitmq rabbitmqctl set_permissions -p /bank notification-service ".*" ".*" ".*"
```

Права `.*` ограничены отдельным vhost `/bank`. Для production пароль должен
поступать из secret storage, а не из `.env`.

Producer-сервисы должны подключаться к тому же vhost и публиковать persistent JSON:

```java
rabbitTemplate.convertAndSend(
    "bank.notifications.x",
    "notification.requested.v1",
    event
);
```

Пример события:

```json
{
  "eventId": "614e624c-9422-49a8-a186-4ec32cb28ba2",
  "userId": "user-id",
  "email": "user@example.com",
  "type": "PAYMENT_COMPLETED",
  "title": "Перевод выполнен",
  "body": "Перевод успешно выполнен",
  "data": {"url": "/payments/123"},
  "channels": ["IN_APP", "EMAIL"],
  "occurredAt": "2026-11-22T19:30:00Z"
}
```

## API

- `GET /api/v1/public/notifications`
- `GET /api/v1/public/notifications/unread-count`
- `PATCH /api/v1/public/notifications/{id}/read`
- `POST /api/v1/public/notifications/read-all`
- WebSocket/STOMP endpoint: `/ws/notifications`
- Персональная подписка: `/user/queue/notifications`

REST endpoints получают `userId` из JWT. Для WebSocket JWT передаётся в заголовке
`Authorization` STOMP-команды `CONNECT`. WebSocket используется только для доставки
новых уведомлений в реальном времени; источником истины остаётся PostgreSQL.

## Проверка

```powershell
.\gradlew.bat test
```

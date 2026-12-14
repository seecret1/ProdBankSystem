package com.github.seecret1.notification_service.messaging;

import com.github.seecret1.notification_service.config.RabbitNotificationProperties;
import com.github.seecret1.notification_service.dto.EmailSendCommand;
import com.github.seecret1.notification_service.entity.DeliveryOutbox;
import com.github.seecret1.notification_service.entity.EmailDelivery;
import com.github.seecret1.notification_service.entity.enums.OutboxStatus;
import com.github.seecret1.notification_service.repository.DeliveryOutboxRepository;
import com.github.seecret1.notification_service.repository.EmailDeliveryRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class NotificationPublisherService {

    private final EmailDeliveryRepository emailDeliveryRepository;

    private final DeliveryOutboxRepository outboxRepository;

    private final RabbitTemplate rabbitTemplate;

    private final RabbitNotificationProperties rabbitProperties;

    public void publishPending() {
        outboxRepository
                .findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING, PageRequest.of(0, 100))
                .forEach(this::publishOne);
    }

    private void publishOne(DeliveryOutbox outbox) {
        try {
            EmailDelivery delivery = findEmailDeliveryById(outbox.getDeliveryId());
            EmailSendCommand command = new EmailSendCommand(
                    delivery.getId(),
                    delivery.getNotificationId(),
                    delivery.getRecipient(),
                    delivery.getSubject(),
                    delivery.getBody()
            );
            CorrelationData correlation = new CorrelationData(outbox.getId());
            rabbitTemplate.convertAndSend(
                    rabbitProperties.delivery().exchange(),
                    rabbitProperties.delivery().emailRoutingKey(),
                    command,
                    correlation
            );
            CorrelationData.Confirm confirm = correlation.getFuture().get(10, TimeUnit.SECONDS);
            if (!confirm.isAck()) {
                throw new IllegalStateException(
                        "RabbitMQ rejected email command: " + confirm.getReason());
            }
            if (correlation.getReturned() != null) {
                throw new IllegalStateException("Email command was returned as unroutable");
            }
            outbox.markPublished(Instant.now());
            delivery.markPublished();
        } catch (Exception exception) {
            log.warn("Cannot publish email delivery {}", outbox.getDeliveryId(), exception);
        }
    }

    private EmailDelivery findEmailDeliveryById(String deliveryId) {
        return emailDeliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Email delivery not found: " + deliveryId
                ));
    }
}

package com.github.seecret1.notification_service.messaging.consumer;

import com.github.seecret1.notification_service.config.NotificationMailProperties;
import com.github.seecret1.notification_service.entity.enums.MessageDeliveryStatus;
import com.github.seecret1.notification_service.dto.EmailSendCommand;
import com.github.seecret1.notification_service.entity.EmailDelivery;
import com.github.seecret1.notification_service.repository.EmailDeliveryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class EmailConsumer {

    private final EmailDeliveryRepository deliveryRepository;

    private final JavaMailSender mailSender;

    private final NotificationMailProperties mailProperties;

    @Transactional
    @RabbitListener(queues = "#{emailQueue.name}")
    public void consume(EmailSendCommand command) {
        EmailDelivery delivery = deliveryRepository.findById(command.deliveryId()).orElseThrow();
        if (delivery.getStatus() == MessageDeliveryStatus.SENT) {
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailProperties.from());
        message.setTo(command.recipient());
        message.setSubject(command.subject());
        message.setText(command.body());
        mailSender.send(message);
        delivery.markSent(Instant.now());
    }
}

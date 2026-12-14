package com.github.seecret1.payment_service.service.processing;

import com.github.seecret1.payment_service.dto.message.TransactionMessage;
import com.github.seecret1.payment_service.service.PaymentNotificationService;
import com.github.seecret1.payment_service.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentProcessingServiceImpl implements PaymentProcessingService {

    private final PaymentService paymentService;

    private final PaymentNotificationService paymentNotificationService;

    @Override
    public void processMessages(List<TransactionMessage> messages) {
        paymentService.updateBatch(messages);
        messages.forEach(paymentNotificationService::sendStatusNotification);
    }
}

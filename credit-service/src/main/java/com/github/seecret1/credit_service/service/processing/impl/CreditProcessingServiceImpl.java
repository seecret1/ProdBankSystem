package com.github.seecret1.credit_service.service.processing.impl;

import com.github.seecret1.credit_service.dto.order.BaseMessage;
import com.github.seecret1.credit_service.entity.enums.CreditStatus;
import com.github.seecret1.credit_service.entity.enums.OrderStatus;
import com.github.seecret1.credit_service.service.CreditService;
import com.github.seecret1.credit_service.service.processing.CreditProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CreditProcessingServiceImpl implements CreditProcessingService {

    private final CreditService creditService;

    @Override
    public void processOrderResponse(BaseMessage message) {
        log.debug("Processing message: {}", message);
        creditService.updateStatus(getCreditStatusByOrderStatus(message.getStatus()), message.getProductId());
        log.debug("Successfully processing message by traceId: {}", message.getTraceId());
    }

    private CreditStatus getCreditStatusByOrderStatus(OrderStatus status) {
        switch (status) {
            case PENDING -> {
                return CreditStatus.PENDING; //TODO: выполнить ретрай
            }
            case SUCCESS -> {
                return CreditStatus.ACTIVE;
            }
            case REJECTED -> {
                return CreditStatus.REJECTED;
            }
            case ERROR -> {
                return CreditStatus.ERROR;  //TODO: выполнить ретрай
            }
            default -> {
                throw new IllegalArgumentException("Не найден статус");
            }
        }
    }
}

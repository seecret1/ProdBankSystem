package com.github.seecret1.credit_service.service.processing.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

    private final ObjectMapper objectMapper;

    @Override
    public void processOrderResponse(BaseMessage message) {
        log.debug("Processing message: {}", message);
        CreditStatus status = getCreditStatusByOrderStatus(message.getStatus());
        String invoiceId = status == CreditStatus.ACTIVE ? extractInvoiceId(message.getData()) : null;
        creditService.processOrderResponse(status, message.getProductId(), message.getUserId(), invoiceId);
        log.debug("Successfully processing message by traceId: {}", message.getTraceId());
    }

    private String extractInvoiceId(Object data) {
        JsonNode node = objectMapper.valueToTree(data);
        JsonNode invoiceId = node == null ? null : node.get("invoiceId");
        if (invoiceId == null || invoiceId.isNull() || invoiceId.asText().isBlank()) {
            throw new IllegalArgumentException("Successful credit order response has no invoiceId");
        }
        return invoiceId.asText();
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

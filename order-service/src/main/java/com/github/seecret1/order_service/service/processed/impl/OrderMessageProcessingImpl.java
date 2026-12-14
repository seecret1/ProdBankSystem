package com.github.seecret1.order_service.service.processed.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.invoice.InvoiceResponse;
import com.github.seecret1.order_service.service.OrderBaseMessageService;
import com.github.seecret1.order_service.service.processed.OrderMessageProcessing;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderMessageProcessingImpl implements OrderMessageProcessing {

    private final OrderBaseMessageService orderBaseMessageService;

    private final ObjectMapper objectMapper;

    @Override
    @CacheEvict(value = {"orderCardById", "orderCreditById"}, allEntries = true)
    public void processMessage(BaseMessage message) {
        List<InvoiceResponse> invoiceResponses = extractInvoices(message.getData());
        log.info("Invoice responses List: {}", invoiceResponses.size());
        orderBaseMessageService.processingInvoice(message, invoiceResponses);
    }

    @Override
    @CacheEvict(value = {"orderCardById", "orderCreditById"}, allEntries = true)
    public void processMessageOnInvoiceService(BaseMessage message) {
        orderBaseMessageService.processingResponseInService(message);
    }

    private List<InvoiceResponse> extractInvoices(Object data) {
        if (data == null) {
            return Collections.emptyList();
        }

        try {
            if (data instanceof List) {
                List<?> list = (List<?>) data;
                if (list.isEmpty()) {
                    return Collections.emptyList();
                }

                Object first = list.get(0);
                if (first instanceof InvoiceResponse) {
                    return (List<InvoiceResponse>) list;
                }

                return objectMapper.convertValue(data,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, InvoiceResponse.class));
            }
            InvoiceResponse single = objectMapper.convertValue(data, InvoiceResponse.class);
            return List.of(single);

        } catch (Exception ex) {
            log.error("Failed to parse invoice data: {}", data, ex);
            return Collections.emptyList();
        }
    }
}

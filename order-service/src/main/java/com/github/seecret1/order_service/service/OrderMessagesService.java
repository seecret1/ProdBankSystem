package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.dto.OrderDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;

public interface OrderMessagesService<T extends OrderDto> {

    OrderInvoiceDto saveOrder(T message);

    void processingError(T message, Exception ex);
}

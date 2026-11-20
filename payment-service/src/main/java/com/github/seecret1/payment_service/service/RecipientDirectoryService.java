package com.github.seecret1.payment_service.service;

import com.github.seecret1.payment_service.dto.recipient.RecipientCardEvent;
import com.github.seecret1.payment_service.dto.recipient.RecipientInvoiceEvent;
import com.github.seecret1.payment_service.dto.recipient.RecipientUserEvent;

public interface RecipientDirectoryService {

    String resolveInvoiceId(String phoneNumber, String currency);

    String resolveInvoiceIdByCard(String cardNumber);

    void apply(RecipientUserEvent event);

    void apply(RecipientInvoiceEvent event);

    void apply(RecipientCardEvent event);
}

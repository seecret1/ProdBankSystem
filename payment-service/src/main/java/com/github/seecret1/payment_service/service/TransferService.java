package com.github.seecret1.payment_service.service;

import com.github.seecret1.payment_service.dto.payment.PaymentResponse;
import com.github.seecret1.payment_service.dto.transfer.CardTransferRequest;
import com.github.seecret1.payment_service.dto.transfer.InvoiceTransferRequest;
import com.github.seecret1.payment_service.dto.transfer.PhoneTransferRequest;

public interface TransferService {

    PaymentResponse createByInvoice(String userId, InvoiceTransferRequest request);

    PaymentResponse createByCard(String userId, CardTransferRequest request);

    PaymentResponse createByPhone(String userId, PhoneTransferRequest request);
}

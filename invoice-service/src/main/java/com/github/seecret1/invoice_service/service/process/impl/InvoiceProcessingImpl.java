package com.github.seecret1.invoice_service.service.process.impl;

import com.github.seecret1.invoice_service.config.CardLimitsConfig;
import com.github.seecret1.invoice_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.invoice_service.dto.message.BaseMessage;
import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.dto.request.CreditInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.request.CardInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.enums.CreditType;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.entity.enums.MessageAuthor;
import com.github.seecret1.invoice_service.entity.enums.OrderStatus;
import com.github.seecret1.invoice_service.entity.enums.OrderType;
import com.github.seecret1.invoice_service.exception.NonRetryableException;
import com.github.seecret1.invoice_service.exception.RetryableException;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceNotFoundException;
import com.github.seecret1.invoice_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.invoice_service.mapper.CardInvoiceMapper;
import com.github.seecret1.invoice_service.mapper.InvoiceMapper;
import com.github.seecret1.invoice_service.service.CardInvoiceService;
import com.github.seecret1.invoice_service.service.CreditInvoiceService;
import com.github.seecret1.invoice_service.service.process.InvoiceProcessing;
import com.github.seecret1.invoice_service.utils.DocumentType;
import com.github.seecret1.invoice_service.utils.InvoiceNumberGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceProcessingImpl implements InvoiceProcessing {

    private final OrderMessageKafkaProducerService orderMessageKafkaProducerService;

    private final CardLimitsConfig cardLimitsConfig;

    private final CardInvoiceService cardInvoiceService;

    private final CreditInvoiceService creditInvoiceService;

    private final KafkaProperties kafkaProperties;

    private final CardInvoiceMapper cardInvoiceMapper;

    private final InvoiceMapper invoiceMapper;

    @Override
    public void processOrder(OrderInvoiceDto request) {
        MessageAuthor author;
        List<InvoiceResponse> invoice;
        BaseMessage message = new BaseMessage();
        try {
            request.validate();
            if (request.getInvoiceType() == InvoiceType.CREDIT) {
                invoice = invoiceMapper.toCreditInvoiceResponseList(creditInvoiceService.findByUserId(request.getUserId()));
                author = MessageAuthor.CREDIT;
            } else {
                invoice = invoiceMapper.toDebitInvoiceResponseList(cardInvoiceService.findByUserId(request.getUserId()));
                author = MessageAuthor.DEBIT;
            }

            if (invoice == null) {
                throw new InvoiceNotFoundException("Invoice not found by card ID: " + request.getProductId());
            }
            message = cardInvoiceMapper.toMessageList(request, author, invoice, OrderStatus.SUCCESS, "Successfully founded invoice");
        } catch (NonRetryableException ex) {
            processRejected(ex, message);
        } catch (RetryableException ex) {
            log.error("Retryable processing error", ex);
            throw ex;
        } catch (Exception ex) {
            log.error("Unexpected processing error", ex);
            throw ex;
        }
        orderMessageKafkaProducerService.sendWithWait(kafkaProperties.getResponseOrdersTopic(), message);
    }

    @Override
    public void createInvoice(OrderInvoiceDto request) {
        if (request.getAction() != null) {
            throw new IllegalArgumentException("Card actions must use the invoice actions topic");
        }
        BaseMessage message = new BaseMessage();
        try {
            request.validate();

            if (request.getInvoiceType() == InvoiceType.CREDIT) {
                InvoiceType invoiceType = InvoiceType.CREDIT;
                var invoice = creditInvoiceService.create(
                        new CreditInvoiceCreateRequest( //TODO: вынести в маппер
                                request.getProductId(),
                                request.getOrderType() == OrderType.CARD
                                        ? CreditType.CARD
                                        : CreditType.valueOf(request.getProductType()),
                                request.getUserId(),
                                InvoiceNumberGenerator.generateWithPrefix(getDocumentTypeWithCardType(invoiceType).name()),
                                request.getCurrency() != null ? request.getCurrency() : "RUB", //TODO: вынести в утилиту на время (пока не задана сущность валюты)
                                request.getOrderType() == OrderType.CREDIT
                                        ? request.getCreditLimit()
                                        : cardLimitsConfig.getMaxLimitForType(invoiceType)
                        )
                );
                message = cardInvoiceMapper.toMessage(
                        request,
                        invoiceMapper.toCreditInvoiceResponse(invoice),
                        OrderStatus.SUCCESS,
                        "Successfully created invoice"
                );
            }
            else {
                InvoiceType invoiceType = request.getInvoiceType();
                var invoice = cardInvoiceService.createForOrder(
                        new CardInvoiceCreateRequest( //TODO: вынести в маппер
                                request.getProductId(),
                                invoiceType,
                                request.getUserId(),
                                InvoiceNumberGenerator.generateWithPrefix(getDocumentTypeWithCardType(invoiceType).name()),
                                request.getCurrency() != null ? request.getCurrency() : "RUB", //TODO: вынести в утилиту на время (пока не задана сущность валюты)
                                request.getBalance(),
                                cardLimitsConfig.getMaxLimitForType(invoiceType),
                                cardLimitsConfig.getCommissionLimitForType(invoiceType)
                        )
                );
                message = cardInvoiceMapper.toMessage(
                        request,
                        invoiceMapper.toDebitInvoiceResponse(invoice),
                        OrderStatus.SUCCESS,
                        "Successfully created invoice"
                );
            }
        } catch (NonRetryableException ex) {
            processRejected(ex, message);
        } catch (RetryableException ex) {
            log.error("Retryable processing error", ex);
            throw ex;
        } catch (Exception ex) {
            log.error("Unexpected processing error", ex);
            throw ex;
        }
        orderMessageKafkaProducerService.sendWithWait(kafkaProperties.getTranslateTopic(), message);
    }

    private DocumentType getDocumentTypeWithCardType(InvoiceType invoiceType) {
        switch (invoiceType) {
            case CREDIT:
                return DocumentType.CRC;
            case DEBIT_PERSONAL:
                return DocumentType.DBC;
            case DEBIT:
                return DocumentType.DBC;
        }
        return null;
    }

    private static void processRejected(NonRetryableException ex, BaseMessage message) {
        log.warn("Rejected request", ex);
        message.setMessage("Message: " + ex.getMessage());
        message.setStatus(OrderStatus.REJECTED);
    }
}

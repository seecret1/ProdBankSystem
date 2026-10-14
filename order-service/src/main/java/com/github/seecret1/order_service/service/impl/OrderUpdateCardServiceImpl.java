package com.github.seecret1.order_service.service.impl;

import com.github.seecret1.order_service.dto.invoice.InvoiceResponse;
import com.github.seecret1.order_service.dto.card.OrderUpdateCardDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.entity.OrderCardAction;
import com.github.seecret1.order_service.entity.enums.*;
import com.github.seecret1.order_service.mapper.OrderCardActionManualMapper;
import com.github.seecret1.order_service.repository.*;
import com.github.seecret1.order_service.service.OrderMessagesService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class OrderUpdateCardServiceImpl implements OrderMessagesService<OrderUpdateCardDto> {

    private final OrderCardRepository orderCardRepository;

    private final OrderCardActionRepository actionRepository;

    private final OrderCardActionManualMapper actionMapper;

    private final ObjectMapper objectMapper;

    @Override
    public OrderInvoiceDto saveOrder(OrderUpdateCardDto request) {
        request.validate();
        var order = orderCardRepository.findByCardIdForUpdate(request.getCardId())
                .orElseThrow(() -> new IllegalArgumentException("Card creation order not found"));
        if (Boolean.TRUE.equals(order.getDeleted()) || order.getStatus() != OrderStatus.SUCCESS
                || !Objects.equals(order.getUserId(), request.getUserId())
                || !Objects.equals(order.getInvoiceId(), request.getInvoiceId())
                || order.getCardType() != request.getCardType()) {
            throw new IllegalArgumentException("Card action does not match completed creation order");
        }
        var existing = actionRepository.findById(request.getTraceId());

        if (existing.isPresent()) {
            var action = existing.get();
            if (!action.getCardId().equals(request.getCardId()) || action.getAction() != request.getAction()
                    || !Objects.equals(action.getDateExpiry(), request.getDateExpiry())) {
                throw new IllegalArgumentException("Trace ID already used for another action");
            }
            if (action.getStatus() == CardActionStatus.ERROR) {
                action.setStatus(CardActionStatus.PENDING);
                action.setMessage(null);
                actionRepository.save(action);
            }
            return actionMapper.toInvoice(action);
        }
        var saved = actionRepository.save(actionMapper.toOrderCardAction(order, request));
        return actionMapper.toInvoice(saved);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processingError(OrderUpdateCardDto request, Exception ex) {
        if (request.getTraceId() == null) return;
        actionRepository.findLockedById(request.getTraceId()).ifPresent(action -> {
            if (!Objects.equals(action.getCardId(), request.getCardId())
                    || !Objects.equals(action.getUserId(), request.getUserId())
                    || !Objects.equals(action.getInvoiceId(), request.getInvoiceId())
                    || action.getAction() != request.getAction()
                    || !Objects.equals(action.getDateExpiry(), request.getDateExpiry())) return;

            if (action.getStage() != CardActionStage.CHECKING
                    && action.getStage() != CardActionStage.INVOICE_PENDING) return;
            action.setStatus(CardActionStatus.ERROR);
            String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            action.setMessage(message.substring(0, Math.min(message.length(), 255)));
            actionRepository.save(action);
        });
    }

    @Transactional(readOnly = true)
    public OrderCardAction findAction(String id) {
        return actionRepository.findById(id).orElseThrow();
    }

    public void checked(BaseMessage response) {
        var action = correlated(response);
        if (action.getStage() != CardActionStage.CHECKING) return;
        if (response.getStatus() != OrderStatus.SUCCESS || !(response.getData() instanceof List<?>)) {
            reject(action, "Could not validate user invoices");
            return;
        }
        List<InvoiceResponse> invoices = objectMapper.convertValue(response.getData(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, InvoiceResponse.class));
        boolean eligible = invoices.stream().allMatch(i -> Boolean.FALSE.equals(i.deleted())
                && i.status() == InvoiceStatus.ACTIVE && i.balance() != null && i.balance().signum() >= 0);
        if (!eligible) reject(action, "User has a deleted, inactive or negative-balance invoice");
        else {
            action.setStage(CardActionStage.INVOICE_PENDING);
            action.setStatus(CardActionStatus.PENDING);
            action.setMessage(null);
        }
        actionRepository.save(action);
    }

    public void invoiceCompleted(BaseMessage response) {
        var action = correlated(response);
        if (action.getStage() != CardActionStage.INVOICE_PENDING) return;
        if (response.getStatus() != OrderStatus.SUCCESS && response.getStatus() != OrderStatus.REJECTED)
            throw new IllegalArgumentException("Unexpected invoice action result");
        action.setStatus(CardActionStatus.valueOf(response.getStatus().name()));
        action.setMessage(response.getMessage());
        action.setStage(CardActionStage.CARD_PENDING);
        actionRepository.save(action);
    }

    public void cardCompleted(OrderUpdateCardDto response) {
        var action = actionRepository.findLockedById(response.getTraceId()).orElseThrow();
        if (!action.getCardId().equals(response.getCardId()) || !action.getInvoiceId().equals(response.getInvoiceId())
                || action.getAction() != response.getAction() || !action.getUserId().equals(response.getUserId())
                || !Objects.equals(action.getDateExpiry(), response.getDateExpiry())) {
            throw new IllegalArgumentException("Card acknowledgement does not match action");
        }
        if (action.getStage() == CardActionStage.DONE) return;
        if (action.getStage() != CardActionStage.CARD_PENDING || action.getStatus() != response.getStatus())
            throw new IllegalArgumentException("Unexpected action acknowledgement");
        action.setStage(CardActionStage.DONE);
        actionRepository.save(action);
    }

    private OrderCardAction correlated(BaseMessage response) {
        var action = actionRepository.findLockedById(response.getOrderId()).orElseThrow();
        if (!action.getId().equals(response.getTraceId()) || !action.getUserId().equals(response.getUserId())
                || !action.getCardId().equals(response.getProductId())) {
            throw new IllegalArgumentException("Invoice response does not match action");
        }
        return action;
    }

    private void reject(OrderCardAction action, String message) {
        action.setStage(CardActionStage.CARD_PENDING);
        action.setStatus(CardActionStatus.REJECTED);
        action.setMessage(message);
        actionRepository.save(action);
    }
}

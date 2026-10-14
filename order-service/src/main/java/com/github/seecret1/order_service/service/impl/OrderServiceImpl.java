package com.github.seecret1.order_service.service.impl;

import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.OrderCredit;
import com.github.seecret1.order_service.repository.OrderCardRepository;
import com.github.seecret1.order_service.repository.OrderCreditRepository;
import com.github.seecret1.order_service.service.OrderService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderCardRepository orderCardRepository;

    private final OrderCreditRepository orderCreditRepository;

    @Override
    public OrderCard findCardById(String id) {
        return orderCardRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Order card not found by ID: " + id
                ));
    }

    @Override
    public OrderCredit findCreditById(String id) {
        return orderCreditRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Order credit not found by ID: " + id
                ));
    }
}

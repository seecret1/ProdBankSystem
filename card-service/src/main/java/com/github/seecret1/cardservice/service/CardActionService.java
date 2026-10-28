package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.entity.enums.CardAction;

public interface CardActionService {

    OrderUpdateCardDto findById(String id);

    OrderUpdateCardDto request(String cardId, CardAction action, String requestId);

    OrderUpdateCardDto complete(OrderUpdateCardDto result);
}

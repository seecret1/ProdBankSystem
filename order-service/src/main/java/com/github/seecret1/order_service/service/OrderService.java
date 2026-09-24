package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.OrderCredit;

public interface OrderService {

    OrderCard findCardById(String id);

    OrderCredit findCreditById(String id);

}

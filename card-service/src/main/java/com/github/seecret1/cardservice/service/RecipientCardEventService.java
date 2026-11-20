package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.entity.Card;

public interface RecipientCardEventService {

    void enqueue(Card card);

    void enqueue(Card card, boolean active);
}

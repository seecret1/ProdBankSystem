package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.dto.recipient.CardRecipientResponse;

public interface CardRecipientService {

    CardRecipientResponse resolve(String cardNumber);
}

package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.dto.security.CardAuthorizationRequest;

public interface CardOperationPinVerifier {

    void verify(String cardId, String userId, CardAuthorizationRequest request);
}

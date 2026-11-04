package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.dto.security.*;

public interface CardSecurityService {

    CardSecuritySettingsResponse getSettings(String cardId, String userId);

    CardSecuritySettingsResponse setPin(String cardId, String userId, String pin);

    CardSecuritySettingsResponse updateSettings(String cardId, String userId, CardSecuritySettingsRequest request);

    CardSecuritySettingsResponse removePin(String cardId, String userId);

    CardAuthorizationResponse authorize(String cardId, String userId, CardAuthorizationRequest request);

    ConsumedCardAuthorizationResponse consume(String apiKey, ConsumeCardAuthorizationRequest request);
}

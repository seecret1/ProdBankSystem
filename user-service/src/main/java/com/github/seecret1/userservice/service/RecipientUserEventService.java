package com.github.seecret1.userservice.service;

import com.github.seecret1.userservice.entity.User;

public interface RecipientUserEventService {

    void enqueue(User user, String encryptedPhoneNumber);

    void enqueueInactive(String userId);
}

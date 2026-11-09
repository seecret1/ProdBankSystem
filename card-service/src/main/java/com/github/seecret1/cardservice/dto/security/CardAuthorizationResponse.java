package com.github.seecret1.cardservice.dto.security;

import java.time.Instant;

public record CardAuthorizationResponse(String token, Instant expiresAt) {
}

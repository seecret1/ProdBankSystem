package com.github.seecret1.delivery_service.dto.user;

import com.github.seecret1.common.entity.UserStatus;
import com.github.seecret1.common.entity.RoleType;

import java.time.Instant;
import java.time.LocalDate;

public record UserResponse(

    String id,

    String username,

    UserStatus status,

    String email,

    String firstName,

    String lastName,

    String middleName,

    LocalDate birthDate,

    RoleType role,

    Instant createdAt,

    Instant updatedAt,

    boolean deleted,

    Instant deletedAt,

    String deletedBy

) { }

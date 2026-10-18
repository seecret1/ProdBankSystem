package com.github.seecret1.userservice.dto.response;

public record IndividualProfileResponse(
        String id,
        String firstName,
        String lastName,
        String middleName,
        String email,
        String passportNumber,
        String phoneNumber,
        AddressBaseResponse address
) {
}

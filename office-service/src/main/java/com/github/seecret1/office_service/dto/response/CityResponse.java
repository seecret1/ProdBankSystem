package com.github.seecret1.office_service.dto.response;

import java.io.Serializable;

public record CityResponse(
        Long id,
        String name,
        String countryCode
) implements Serializable {
}

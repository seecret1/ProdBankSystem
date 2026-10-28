package com.github.seecret1.office_service.service;

import com.github.seecret1.office_service.dto.response.CityResponse;

import java.util.List;

public interface CityService {

    List<CityResponse> search(String countryCode, String query);
}

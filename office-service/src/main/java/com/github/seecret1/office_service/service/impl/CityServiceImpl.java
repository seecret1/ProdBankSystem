package com.github.seecret1.office_service.service.impl;

import com.github.seecret1.office_service.dto.response.CityResponse;
import com.github.seecret1.office_service.repository.CityRepository;
import com.github.seecret1.office_service.service.CityService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CityServiceImpl implements CityService {

    private final CityRepository cityRepository;
    private final MeterRegistry meterRegistry;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "citySearch", key = "#countryCode + ':' + #query")
    public List<CityResponse> search(String countryCode, String query) {
        Counter.builder("office.city.search.cache.misses")
                .description("Number of city searches executed against PostgreSQL")
                .register(meterRegistry)
                .increment();

        return cityRepository.search(countryCode, query).stream()
                .map(city -> new CityResponse(
                        city.getId(),
                        city.getName(),
                        city.getCountry().getCode()
                ))
                .toList();
    }
}

package com.github.seecret1.office_service.service;

import com.github.seecret1.office_service.entity.City;
import com.github.seecret1.office_service.entity.Country;
import com.github.seecret1.office_service.repository.CityRepository;
import com.github.seecret1.office_service.service.impl.CityServiceImpl;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CityServiceImplTest {

    @Test
    void searchMapsCitiesAndRecordsDatabaseRequest() {
        CityRepository repository = mock(CityRepository.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        CityServiceImpl service = new CityServiceImpl(repository, meterRegistry);

        Country country = new Country();
        country.setCode("RUS");
        City city = new City();
        city.setId(1L);
        city.setName("Moscow");
        city.setCountry(country);
        when(repository.search("RUS", "mos")).thenReturn(List.of(city));

        var result = service.search("RUS", "mos");

        assertThat(result).singleElement().satisfies(response -> {
            assertThat(response.id()).isEqualTo(1L);
            assertThat(response.name()).isEqualTo("Moscow");
            assertThat(response.countryCode()).isEqualTo("RUS");
        });
        assertThat(meterRegistry.counter("office.city.search.cache.misses").count()).isEqualTo(1);
        verify(repository).search("RUS", "mos");
    }
}

package com.github.seecret1.office_service.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.office_service.dto.request.AddressRequest;
import com.github.seecret1.office_service.dto.request.OfficeCreateRequest;
import com.github.seecret1.office_service.dto.request.ScheduleRequest;
import com.github.seecret1.office_service.entity.Address;
import com.github.seecret1.office_service.utils.DateTimeUtil;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OfficeMapperTest {

    @Test
    void newOfficeIsNonMainAndCanBePersistedIntoNotNullColumn() {
        AddressMapper addressMapper = mock(AddressMapper.class);
        Address address = new Address();
        var addressRequest = new AddressRequest("Kirova 3", "0955", "Ulianovsk", "RUS");
        when(addressMapper.toAddress(addressRequest)).thenReturn(address);

        OfficeMapperImpl mapper = new OfficeMapperImpl(addressMapper);
        mapper.setObjectMapper(new ObjectMapper().findAndRegisterModules());
        Instant now = Instant.parse("2026-09-23T18:00:00Z");
        mapper.setDateTimeUtil(new DateTimeUtil(Clock.fixed(now, ZoneOffset.UTC)));

        var request = new OfficeCreateRequest(
                "Pasha_Bank",
                "+79919761875",
                List.of(new ScheduleRequest("Monday", LocalTime.of(9, 0), LocalTime.of(18, 0))),
                addressRequest
        );

        var office = mapper.toEntity(request);

        assertThat(office.getMain()).isFalse();
        assertThat(office.getActive()).isTrue();
        assertThat(office.getDeleted()).isFalse();
        assertThat(office.getAddress()).isSameAs(address);
        assertThat(office.getScheduleJson()).contains("Monday");
        assertThat(office.getCreatedAt()).isEqualTo(now);
    }
}

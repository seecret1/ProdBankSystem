package com.github.seecret1.office_service.service;

import com.github.seecret1.office_service.dto.request.AddressRequest;
import com.github.seecret1.office_service.dto.request.OfficeCreateRequest;
import com.github.seecret1.office_service.dto.response.OfficeFullResponse;
import com.github.seecret1.office_service.entity.Office;
import com.github.seecret1.office_service.feign.UserServiceFeignClient;
import com.github.seecret1.office_service.mapper.OfficeMapper;
import com.github.seecret1.office_service.repository.OfficeRepository;
import com.github.seecret1.office_service.service.impl.OfficeServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class OfficeServiceImplTest {

    @Test
    void createAssignsOwnerFlushesAndMapsPersistedOffice() {
        OfficeRepository repository = mock(OfficeRepository.class);
        OfficeMapper mapper = mock(OfficeMapper.class);
        OfficeServiceImpl service = new OfficeServiceImpl(
                mock(UserServiceFeignClient.class), repository, mapper);
        var request = new OfficeCreateRequest("Office", "+79999999999", List.of(),
                new AddressRequest("Street 1", "123456", "Moscow", "RUS"));
        Office entity = new Office();
        entity.setMain(false);
        Office persisted = new Office();
        persisted.setId("office-id");
        persisted.setMain(false);
        OfficeFullResponse response = new OfficeFullResponse(
                "office-id", "Office", "+7 (999) 999-99-99", "[]", true, null);

        when(mapper.toEntity(request)).thenReturn(entity);
        when(repository.saveAndFlush(entity)).thenReturn(persisted);
        when(mapper.toFullDto(persisted)).thenReturn(response);

        assertThat(service.create("owner-id", request)).isEqualTo(response);
        assertThat(entity.getOwnerId()).isEqualTo("owner-id");
        verify(repository).saveAndFlush(entity);
        verify(mapper).toFullDto(persisted);
    }
}

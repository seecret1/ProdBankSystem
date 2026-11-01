package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.mapper.DeliveryMapper;
import com.github.seecret1.delivery_service.model.DeliveryAdminFilter;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryAdminServiceImplTest {

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private DeliveryMapper deliveryMapper;

    @InjectMocks
    private DeliveryAdminServiceImpl service;

    @Test
    void shouldReturnFilteredDeliveryPage() {
        CardDelivery delivery = DeliveryTestDataFactory.defaultCardDelivery(
                DeliveryTestDataFactory.defaultRecipient()
        );
        DeliveryResponse response = DeliveryResponse.builder()
                .deliveryId(delivery.getId())
                .status(DeliveryStatus.ASSIGNED)
                .build();
        DeliveryAdminFilter filter = DeliveryAdminFilter.builder()
                .userId(" user-1 ")
                .status(DeliveryStatus.ASSIGNED)
                .page(new PageModel(0, 20))
                .build();
        when(deliveryRepository.findForAdmin(
                org.mockito.ArgumentMatchers.eq("user-1"),
                org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.eq(DeliveryStatus.ASSIGNED),
                any()
        )).thenReturn(new PageImpl<>(List.of(delivery)));
        when(deliveryMapper.toResponse(delivery)).thenReturn(response);

        var result = service.findAll(filter);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getData()).containsExactly(response);
    }

    @Test
    void shouldReturnDeliveryByUserId() {
        CardDelivery delivery = DeliveryTestDataFactory.defaultCardDelivery(
                DeliveryTestDataFactory.defaultRecipient()
        );
        DeliveryResponse response = DeliveryResponse.builder().deliveryId(delivery.getId()).build();
        when(deliveryRepository.findFirstByRecipientUserIdAndDeletedFalseOrderByCreatedAtDescIdDesc("user-1"))
                .thenReturn(Optional.of(delivery));
        when(deliveryMapper.toResponse(delivery)).thenReturn(response);

        assertThat(service.findByUserId("user-1")).isSameAs(response);
        verify(deliveryRepository)
                .findFirstByRecipientUserIdAndDeletedFalseOrderByCreatedAtDescIdDesc("user-1");
    }

    @Test
    void shouldThrowWhenDeliveryDoesNotExist() {
        when(deliveryRepository.findByIdAndDeletedFalse("missing"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById("missing"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("missing");
    }
}

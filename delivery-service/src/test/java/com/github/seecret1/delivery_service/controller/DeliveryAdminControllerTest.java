package com.github.seecret1.delivery_service.controller;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.delivery_service.controller.privates.DeliveryPrivateController;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.model.DeliveryAdminFilter;
import com.github.seecret1.delivery_service.service.DeliveryAdminService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DeliveryPrivateController.class)
@AutoConfigureMockMvc(addFilters = false)
class DeliveryAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeliveryAdminService deliveryAdminService;

    @Test
    void shouldReturnFilteredDeliveries() throws Exception {
        DeliveryResponse delivery = DeliveryResponse.builder()
                .deliveryId("delivery-1")
                .orderId("order-1")
                .status(DeliveryStatus.IN_TRANSIT)
                .build();
        when(deliveryAdminService.findAll(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageResponse<>(1L, 1, List.of(delivery)));

        mockMvc.perform(get("/api/v1/private/deliveries/admin")
                        .param("userId", "user-1")
                        .param("status", "IN_TRANSIT")
                        .param("page.number", "0")
                        .param("page.size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.data[0].deliveryId").value("delivery-1"))
                .andExpect(jsonPath("$.data[0].status").value("IN_TRANSIT"));

        ArgumentCaptor<DeliveryAdminFilter> captor = ArgumentCaptor.forClass(DeliveryAdminFilter.class);
        verify(deliveryAdminService).findAll(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo("user-1");
        assertThat(captor.getValue().getStatus()).isEqualTo(DeliveryStatus.IN_TRANSIT);
        assertThat(captor.getValue().getPage().getSize()).isEqualTo(20);
    }

    @Test
    void shouldReturnDeliveryForUser() throws Exception {
        DeliveryResponse delivery = DeliveryResponse.builder()
                .deliveryId("delivery-1")
                .build();
        when(deliveryAdminService.findByUserId("user-1")).thenReturn(delivery);

        mockMvc.perform(get("/api/v1/private/deliveries/admin/users/{userId}", "user-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryId").value("delivery-1"));
    }
}

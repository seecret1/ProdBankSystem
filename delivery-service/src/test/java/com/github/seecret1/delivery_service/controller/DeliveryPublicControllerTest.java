package com.github.seecret1.delivery_service.controller;

import com.github.seecret1.delivery_service.controller.publics.DeliveryPublicController;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.service.DeliveryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DeliveryPublicController.class)
@AutoConfigureMockMvc(addFilters = false)
class DeliveryPublicControllerTest {

    private static final String ORDER_ID = "order-1";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeliveryService deliveryService;

    @Test
    void returnsTrackingInformation() throws Exception {
        DeliveryResponse response = DeliveryResponse.builder()
                .deliveryId("delivery-1")
                .orderId(ORDER_ID)
                .status(DeliveryStatus.IN_TRANSIT)
                .build();
        when(deliveryService.track(ORDER_ID)).thenReturn(response);

        mockMvc.perform(get("/api/v1/private/deliveries/orders/{orderId}/tracking", ORDER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryId").value("delivery-1"))
                .andExpect(jsonPath("$.orderId").value(ORDER_ID))
                .andExpect(jsonPath("$.status").value("IN_TRANSIT"));

        verify(deliveryService).track(ORDER_ID);
    }
}

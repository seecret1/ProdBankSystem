package com.github.seecret1.delivery_service.controller;

import com.github.seecret1.delivery_service.client.UserServiceClient;
import com.github.seecret1.delivery_service.controller.privates.CourierPrivateController;
import com.github.seecret1.delivery_service.exception.handler.GlobalExceptionHandler;
import com.github.seecret1.delivery_service.mapper.CourierMapper;
import com.github.seecret1.delivery_service.repository.CourierRepository;
import com.github.seecret1.delivery_service.service.impl.CourierServiceImpl;
import com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CourierAvailabilityHttpTest {
    private final CourierRepository repository = mock(CourierRepository.class);
    private final CourierMapper mapper = mock(CourierMapper.class);
    private final UserServiceClient userServiceClient = mock(UserServiceClient.class);
    private final CourierPrivateController controller = new CourierPrivateController(
            new CourierServiceImpl(repository, mapper, userServiceClient)
    );

    @Test
    void noFreeCourierReturns503WithRetryExplanation() throws Exception {
        when(repository.findFirstByBusyFalseAndDeletedFalseOrderByLastAssignedAtAsc()).thenReturn(Optional.empty());
        MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build()
                .perform(get("/api/v1/private/couriers/available"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("Сервис доставки сейчас испытывает высокую нагрузку: нет свободных курьеров. Пожалуйста, попробуйте позже."));
    }

    @Test
    void availableCourierReturns200() throws Exception {
        var courier = DeliveryTestDataFactory.defaultCourier();
        when(repository.findFirstByBusyFalseAndDeletedFalseOrderByLastAssignedAtAsc()).thenReturn(Optional.of(courier));
        when(mapper.toDto(courier)).thenReturn(DeliveryTestDataFactory.defaultCourierDto());
        MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build()
                .perform(get("/api/v1/private/couriers/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(courier.getUserId()));
    }
}

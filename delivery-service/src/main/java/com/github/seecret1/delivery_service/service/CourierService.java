package com.github.seecret1.delivery_service.service;

import com.github.seecret1.delivery_service.dto.CourierDto;
import com.github.seecret1.delivery_service.entity.Courier;
import org.springframework.lang.Nullable;

import java.util.List;

public interface CourierService {

    CourierDto create(CourierDto dto);

    CourierDto register(CourierDto dto);

    List<CourierDto> findAll();

    CourierDto findAvailable();

    /** Returns null when all couriers are busy or no couriers are registered. */
    @Nullable
    Courier assignFirstAvailable();

    CourierDto setBusy(String courierId, boolean busy);

    void release(Courier courier);

    void delete(String courierId);
}

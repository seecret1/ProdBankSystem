package com.github.seecret1.delivery_service.service;

import com.github.seecret1.delivery_service.dto.CourierDto;
import com.github.seecret1.delivery_service.entity.Courier;

import java.util.List;

public interface CourierService {

    CourierDto create(CourierDto dto);

    //TODO: добавить метод register, будет рассмотрение заявки на регистрацию и взаимодействие с мс аналитики

    List<CourierDto> findAll();

    CourierDto findById(String courierId);

    CourierDto update(String courierId, CourierDto dto);

    CourierDto findAvailable();

    Courier assignFirstAvailable();

    CourierDto setBusy(String courierId, boolean busy);

    void setBusy(Courier courier);

    void release(Courier courier);

    void delete(String courierId, String username);
}

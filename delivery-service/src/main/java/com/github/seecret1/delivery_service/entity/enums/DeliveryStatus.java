package com.github.seecret1.delivery_service.entity.enums;

public enum DeliveryStatus {

    CREATED,

    ASSIGNED, /// курьер назначен

    PICKING_UP, /// курьер едет к отправителю

    PICKED_UP, /// заказ получен курьером

    IN_TRANSIT, /// заказ с курьером едет к получателю

    DELIVERED, /// заказ успешно доставлен

    FAILED,

    CANCELLED,

    NOT_COURIER /// нет свободных курьеров
}

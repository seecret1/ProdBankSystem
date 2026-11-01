package com.github.seecret1.delivery_service.utils;

import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import lombok.experimental.UtilityClass;

import java.util.Set;

@UtilityClass
public class DeliveryStatusUtils {

    public static final Set<DeliveryStatus> TERMINAL_STATUSES = Set.of(
            DeliveryStatus.DELIVERED,
            DeliveryStatus.FAILED,
            DeliveryStatus.CANCELLED,
            DeliveryStatus.NOT_COURIER
    );
}

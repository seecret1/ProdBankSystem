package com.github.seecret1.order_service.utils;

import com.github.seecret1.order_service.dto.OrderDto;
import com.github.seecret1.order_service.dto.user.PersonInfo;
import com.github.seecret1.order_service.exception.OrderValidException;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UtilityClass
public class OrderValidateUtils {

    public <T extends OrderDto> boolean validateCard(PersonInfo personInfo, T event) {
        if (personInfo.userId() == null || personInfo.userId().isBlank()) {

            log.error("PersonInfo: userId={}, address={}", personInfo.userId(), personInfo.address());
            throw new OrderValidException("Order user ID: %s by traceId: %s not validate",
                    event.getUserId(), event.getTraceId()
            );
        }
        return true;
    }
}

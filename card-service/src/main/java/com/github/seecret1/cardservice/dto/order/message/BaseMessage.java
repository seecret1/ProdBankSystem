package com.github.seecret1.cardservice.dto.order.message;

import com.github.seecret1.cardservice.dto.order.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BaseMessage {

    private String traceId;

    private String author;

    private String orderType;

    private String orderId;

    private String userId;

    private String productId;

    private OrderStatus status;

    private Object data;

    private String message;

    private Instant timestamp;
}

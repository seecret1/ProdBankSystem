package com.github.seecret1.invoice_service.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.github.seecret1.invoice_service.entity.enums.OperationType;
import com.github.seecret1.invoice_service.entity.enums.OperationDirection;

import java.math.BigDecimal;
import java.time.Instant;

public record OperationResponse(

        String id,

        OperationType operationType,

        OperationDirection direction,

        BigDecimal amount,

        BigDecimal fullAmount,

        BigDecimal commissionPercent,

        BigDecimal commissionAmount,

        Boolean isActive,

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
        Instant createdAt,

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
        Instant updatedAt
) {
}

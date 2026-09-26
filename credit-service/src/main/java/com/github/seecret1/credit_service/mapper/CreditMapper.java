package com.github.seecret1.credit_service.mapper;

import com.github.seecret1.credit_service.dto.order.OrderCreditDto;
import com.github.seecret1.credit_service.dto.request.CreditCreateRequest;
import com.github.seecret1.credit_service.dto.response.CreditResponse;
import com.github.seecret1.credit_service.entity.Credit;
import com.github.seecret1.credit_service.entity.enums.CreditStatus;
import com.github.seecret1.credit_service.entity.enums.OrderType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class CreditMapper {

    public Credit toEntity(CreditCreateRequest request, String userId) {
        return Credit.builder()
                .userId(userId)
                .status(CreditStatus.PENDING)
                .creditType(request.creditType())
                .currency(request.currency())
                .creditLimit(request.creditLimit())
                .availableCredit(request.creditLimit())
                .usedAmount(BigDecimal.ZERO)
                .deleted(false)
                .build();
    }

    public CreditResponse toResponse(Credit credit) {
        return new CreditResponse(
                credit.getId(),
                credit.getStatus(),
                credit.getCreditType(),
                credit.getCurrency(),
                credit.getCreditLimit(),
                credit.getAvailableCredit(),
                credit.getUsedAmount()
        );
    }

    public OrderCreditDto toOrderCreditDto(
            Credit credit,
            String userId,
            String comment
    ) {
        return OrderCreditDto.builder()
                .traceId(UUID.randomUUID().toString())
                .userId(userId)
                .creditId(credit.getId())
                .creditType(credit.getCreditType())
                .creditLimit(credit.getCreditLimit())
                .currency(credit.getCurrency())
                .balance(credit.getAvailableCredit())
                .orderType(OrderType.CREDIT)
                .createdAt(credit.getCreatedAt())
                .comment(comment)
                .build();
    }
}

package com.github.seecret1.order_service.dto.credit;

import com.github.seecret1.order_service.dto.OrderDto;
import com.github.seecret1.order_service.entity.enums.CreditType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.apache.kafka.common.security.oauthbearer.internals.secured.ValidateException;

import java.math.BigDecimal;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class OrderCreditDto extends OrderDto {

    private String creditId;

    private CreditType creditType;

    private BigDecimal creditLimit;

    private String currency;

    private BigDecimal balance;

    @Override
    public void validate() {
        if (userId == null || creditId == null || traceId == null) {
            throw new ValidateException("Ids must not be null");
        }
        if (userId.isBlank() || creditId.isBlank() || traceId.isBlank()) {
            throw new ValidateException("Ids must not be blank");
        }
        if (creditType == null || orderType == null) {
            throw new ValidateException("Must not be null fields");
        }
        if (creditLimit == null || creditLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidateException("Credit limit must be positive!");
        }
        if (balance == null || balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidateException("Balance must not be negative!");
        }
    }
}

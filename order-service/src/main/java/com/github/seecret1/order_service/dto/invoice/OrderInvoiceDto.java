package com.github.seecret1.order_service.dto.invoice;

import com.github.seecret1.order_service.dto.OrderDto;
import com.github.seecret1.order_service.entity.enums.CardType;
import com.github.seecret1.order_service.entity.enums.InvoiceType;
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
public class OrderInvoiceDto extends OrderDto {

    private InvoiceType invoiceType;

    private String productId;

    private String orderId;

    private String productType;

    private String currency;

    private BigDecimal balance;

    private BigDecimal creditLimit;

    @Override
    public void validate() {
        if (invoiceType == null) {
            throw new ValidateException("Invoice type must not be null!");
        }
        if (userId == null || productId == null || traceId == null) {
            throw new ValidateException("Ids must not be null");
        }
        if (userId.isBlank() || productId.isBlank() || traceId.isBlank()) {
            throw new ValidateException("Ids must not be blank");
        }
        if (productType == null || orderType == null) {
            throw new ValidateException("Must not be null fields");
        }
        if (balance == null || balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidateException("Balance is null or must not be negative!");
        }
        if (orderType == com.github.seecret1.order_service.entity.enums.OrderType.CREDIT
                && (creditLimit == null || creditLimit.compareTo(BigDecimal.ZERO) <= 0)) {
            throw new ValidateException("Credit limit must be positive for credit order!");
        }
    }
}

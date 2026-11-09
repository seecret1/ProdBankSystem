package com.github.seecret1.invoice_service.config;

import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.exception.retryable.InvoiceException;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "app.invoices")
public class CardLimitsConfig {

    private Map<InvoiceType, CardLimit> limits;

    public BigDecimal getMaxLimitForType(InvoiceType invoiceType) {
        CardLimit limit = limits.get(invoiceType);
        if (limit == null) {
            throw new InvoiceException("Spending limit is null!");
        }
        return limit.getMaxSpendingLimit();
    }

    public BigDecimal getCommissionLimitForType(InvoiceType invoiceType) {
        CardLimit limit = limits.get(invoiceType);
        if (limit == null) {
            throw new InvoiceException("Spending limit is null!");
        }
        return limit.getCommissionSpendingLimit();
    }


    @Data
    public static class CardLimit { //TODO: переименовать в InvoiceLimit
        private BigDecimal maxSpendingLimit;
        private BigDecimal commissionSpendingLimit;
        private String description;
    }
}
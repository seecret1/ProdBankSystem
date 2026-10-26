package com.github.seecret1.invoice_service.dto;

import java.math.BigDecimal;

public record DebitPlan(

        BigDecimal amount,

        BigDecimal commission,

        BigDecimal percent

) {

    public BigDecimal total() {
        return amount.add(commission);
    }
}

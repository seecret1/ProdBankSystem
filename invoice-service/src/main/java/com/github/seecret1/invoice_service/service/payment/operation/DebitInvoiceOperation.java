package com.github.seecret1.invoice_service.service.payment.operation;

import com.github.seecret1.invoice_service.dto.DebitPlan;
import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.enums.OperationType;
import com.github.seecret1.invoice_service.utils.PercentUtils;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component("debitInvoiceOperation")
public class DebitInvoiceOperation implements InvoiceOperation {

    @Override
    public DebitPlan prepareDebit(
            Invoice invoice,
            BigDecimal amount,
            OperationType operationType
    ) {
        var cardInvoice = getCardInvoice(invoice);
        var commission = BigDecimal.ZERO;
        var percent = BigDecimal.ZERO;

        if (operationType == OperationType.TRANSFER) {
            validateTransferLimits(cardInvoice, amount);

            if (amount.compareTo(cardInvoice.getFreeLimit()) > 0) {
                var taxableAmount = amount.subtract(cardInvoice.getFreeLimit());
                commission = PercentUtils.getAdditionalAmount(cardInvoice, taxableAmount);
                percent = PercentUtils.getPercent(cardInvoice, taxableAmount);
            }
        }

        var plan = new DebitPlan(amount, commission, percent);
        if (cardInvoice.getBalance().compareTo(plan.total()) < 0) {
            throw new IllegalArgumentException("Insufficient debit invoice balance");
        }

        return plan;
    }

    @Override
    public void validateCredit(Invoice invoice) {
        getCardInvoice(invoice);
    }

    @Override
    public void debit(Invoice invoice, DebitPlan plan, OperationType operationType) {
        var cardInvoice = (CardInvoice) invoice;
        cardInvoice.setBalance(cardInvoice.getBalance().subtract(plan.total()));

        if (operationType == OperationType.TRANSFER) {
            cardInvoice.setSpendingLimit(cardInvoice.getSpendingLimit().subtract(plan.amount()));
            cardInvoice.setFreeLimit(
                    cardInvoice.getFreeLimit()
                            .subtract(plan.amount())
                            .max(BigDecimal.ZERO)
            );
        }
    }

    @Override
    public void credit(Invoice invoice, BigDecimal amount) {
        invoice.setBalance(invoice.getBalance().add(amount));
    }

    private CardInvoice getCardInvoice(Invoice invoice) {
        if (!(invoice instanceof CardInvoice cardInvoice)) {
            throw new IllegalArgumentException("Expected debit invoice");
        }
        if (cardInvoice.getBalance() == null || cardInvoice.getBalance().signum() < 0) {
            throw new IllegalArgumentException("Invalid debit invoice balance");
        }
        return cardInvoice;
    }

    private void validateTransferLimits(CardInvoice invoice, BigDecimal amount) {
        if (invoice.getSpendingLimit() == null ||
                invoice.getFreeLimit() == null ||
                invoice.getFreeLimit().signum() < 0 ||
                invoice.getSpendingLimit().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Transfer exceeds spending limit");
        }
    }
}

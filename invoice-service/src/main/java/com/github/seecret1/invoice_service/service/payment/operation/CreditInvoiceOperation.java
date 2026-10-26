package com.github.seecret1.invoice_service.service.payment.operation;

import com.github.seecret1.invoice_service.dto.DebitPlan;
import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.enums.CreditType;
import com.github.seecret1.invoice_service.entity.enums.OperationType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component("creditInvoiceOperation")
public class CreditInvoiceOperation implements InvoiceOperation {

    @Override
    public DebitPlan prepareDebit(
            Invoice invoice,
            BigDecimal amount,
            OperationType operationType
    ) {
        var creditInvoice = getCreditInvoice(invoice);
        var availableAmount = creditInvoice.getBalance().add(creditInvoice.getAvailableCredit());

        if (availableAmount.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient available credit and own funds");
        }

        return new DebitPlan(amount, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    @Override
    public void validateCredit(Invoice invoice) {
        getCreditInvoice(invoice);
    }

    @Override
    public void debit(Invoice invoice, DebitPlan plan, OperationType operationType) {
        var creditInvoice = (CreditInvoice) invoice;
        var ownFunds = creditInvoice.getBalance().min(plan.total());
        var borrowedFunds = plan.total().subtract(ownFunds);

        creditInvoice.setBalance(creditInvoice.getBalance().subtract(ownFunds));
        creditInvoice.setAvailableCredit(creditInvoice.getAvailableCredit().subtract(borrowedFunds));
        creditInvoice.setUsedAmount(creditInvoice.getUsedAmount().add(borrowedFunds));
    }

    @Override
    public void credit(Invoice invoice, BigDecimal amount) {
        var creditInvoice = (CreditInvoice) invoice;
        var repaymentAmount = amount.min(creditInvoice.getUsedAmount());

        creditInvoice.setUsedAmount(creditInvoice.getUsedAmount().subtract(repaymentAmount));
        creditInvoice.setAvailableCredit(creditInvoice.getAvailableCredit().add(repaymentAmount));
        creditInvoice.setBalance(creditInvoice.getBalance().add(amount.subtract(repaymentAmount)));
    }

    private CreditInvoice getCreditInvoice(Invoice invoice) {
        if (!(invoice instanceof CreditInvoice creditInvoice) ||
                creditInvoice.getCreditType() != CreditType.CARD) {
            throw new IllegalArgumentException("Expected credit card invoice");
        }

        validateCreditLimits(creditInvoice);
        return creditInvoice;
    }

    private void validateCreditLimits(CreditInvoice invoice) {
        if (invoice.getBalance() == null ||
                invoice.getBalance().signum() < 0 ||
                invoice.getCreditLimit() == null ||
                invoice.getCreditLimit().signum() < 0 ||
                invoice.getUsedAmount() == null ||
                invoice.getUsedAmount().signum() < 0 ||
                invoice.getAvailableCredit() == null ||
                invoice.getAvailableCredit().signum() < 0 ||
                invoice.getUsedAmount()
                        .add(invoice.getAvailableCredit())
                        .compareTo(invoice.getCreditLimit()) != 0) {
            throw new IllegalArgumentException("Inconsistent credit invoice limits");
        }
    }
}

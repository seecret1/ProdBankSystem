package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.response.*;
import com.github.seecret1.invoice_service.entity.*;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.mapper.*;
import com.github.seecret1.invoice_service.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InvoiceViewService {
    private final CardInvoiceRepository cards;
    private final CreditInvoiceRepository credits;
    private final InvoiceMapper mapper;
    private final OperationMapper operations;
    private final InvoiceActionRepository actions;
    private final InvoiceCardActionRepository cardActions;
    private final OperationRepository operationRepository;

    private BaseInvoiceEntity owned(String id, InvoiceType type, String userId) {
        BaseInvoiceEntity invoice = type == InvoiceType.CREDIT
                ? credits.findByIdNotDeleted(id).orElseThrow(() -> missing())
                : cards.findByIdNotDeleted(id).orElseThrow(() -> missing());
        if (!java.util.Objects.equals(invoice.getUserId(), userId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        if (invoice instanceof CardInvoice c && c.getInvoiceType() != type) throw missing();
        return invoice;
    }
    private ResponseStatusException missing() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"); }

    public InvoiceResponse get(String id, InvoiceType type, String userId) {
        var invoice = owned(id, type, userId);
        return invoice instanceof CardInvoice c ? mapper.toInvoiceResponse(c) : mapper.toInvoiceResponse((CreditInvoice) invoice);
    }

    public History history(String id, InvoiceType type, String userId, int page) {
        owned(id, type, userId);
        var operationPage = operationRepository.findInvoiceHistory(id, type == InvoiceType.CREDIT, PageRequest.of(page, 20));
        var events = actions.findByInvoiceIdAndUserId(id, userId, PageRequest.of(page, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        var requests = cardActions.findByInvoiceIdAndUserId(id, userId, PageRequest.of(page, 20, Sort.by("id")));
        return new History(operationPage.getContent().stream().map(operations::toResponse).toList(),
                events.getContent(), requests.getContent(), operationPage.hasNext() || events.hasNext() || requests.hasNext());
    }
    public record History(List<OperationResponse> operations, List<InvoiceAction> invoiceActions,
                          List<InvoiceCardAction> cardActions, boolean hasNext) {}
}

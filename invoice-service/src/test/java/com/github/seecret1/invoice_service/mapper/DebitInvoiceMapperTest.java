package com.github.seecret1.invoice_service.mapper;

import com.github.seecret1.invoice_service.dto.message.BaseMessage;
import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.entity.enums.CardType;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import com.github.seecret1.invoice_service.entity.enums.OrderStatus;
import com.github.seecret1.invoice_service.entity.enums.OrderType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DebitInvoiceMapper Unit Tests")
class DebitInvoiceMapperTest {

    private final DebitInvoiceMapper mapper = new DebitInvoiceMapper();

    @Test @DisplayName("toResponse: should map entity correctly")
    void shouldMapToResponse() {
        DebitInvoice e = DebitInvoice.builder().id("id1").cardId("card1").invoiceNumber("INV-1").currency("RUB").status(InvoiceStatus.ACTIVE).balance(new BigDecimal("1000.00")).spendingLimit(new BigDecimal("200000")).freeLimit(new BigDecimal("100000")).deleted(false).createdAt(Instant.now()).updatedAt(Instant.now()).build();
        DebitInvoiceResponse r = mapper.toResponse(e);
        assertThat(r.id()).isEqualTo("id1");
        assertThat(r.cardId()).isEqualTo("card1");
        assertThat(r.balance()).isEqualByComparingTo("1000.00");
        assertThat(r.deleted()).isFalse();
    }

    @Test @DisplayName("toResponseList: should map list")
    void shouldMapList() {
        DebitInvoice e1 = DebitInvoice.builder().id("1").cardId("c1").invoiceNumber("INV1").currency("RUB").status(InvoiceStatus.ACTIVE).balance(BigDecimal.TEN).spendingLimit(BigDecimal.TEN).freeLimit(BigDecimal.TEN).deleted(false).build();
        DebitInvoice e2 = DebitInvoice.builder().id("2").cardId("c2").invoiceNumber("INV2").currency("USD").status(InvoiceStatus.BLOCKED).balance(BigDecimal.ONE).spendingLimit(BigDecimal.ONE).freeLimit(BigDecimal.ONE).deleted(false).build();
        List<DebitInvoiceResponse> list = mapper.toResponseList(List.of(e1, e2));
        assertThat(list).hasSize(2);
        assertThat(list.get(1).status()).isEqualTo(InvoiceStatus.BLOCKED);
    }

    @Test @DisplayName("toEntity: should map request to ACTIVE invoice")
    void shouldMapToEntity() {
        var req = new DebitInvoiceCreateRequest("cardX", CardType.DEBIT, "user1", "INV-X", "RUB", new BigDecimal("500.00"), new BigDecimal("200000"), new BigDecimal("100000"));
        DebitInvoice e = mapper.toEntity(req);
        assertThat(e.getCardId()).isEqualTo("cardX");
        assertThat(e.getStatus()).isEqualTo(InvoiceStatus.ACTIVE);
        assertThat(e.getDeleted()).isFalse();
        assertThat(e.getBalance()).isEqualByComparingTo("500.00");
    }

    @Test @DisplayName("toMessage: should build BaseMessage with invoice data")
    void shouldBuildMessage() {
        OrderInvoiceDto dto = OrderInvoiceDto.builder().traceId("t1").userId("u1").productId("c1").orderId("o1").productType("DEBIT").orderType(OrderType.CARD).build();
        DebitInvoiceResponse inv = new DebitInvoiceResponse("id1", "c1", CardType.DEBIT, "INV1", "RUB", InvoiceStatus.ACTIVE, BigDecimal.TEN, false, Instant.now(), null, null, null, new BigDecimal("200000"), new BigDecimal("100000"));
        var response = new InvoiceMapper().toDebitInvoiceResponse(inv);
        BaseMessage msg = mapper.toMessage(dto, response, OrderStatus.SUCCESS, "ok");
        assertThat(msg.getTraceId()).isEqualTo("t1");
        assertThat(msg.getProductId()).isEqualTo("id1");
        assertThat(msg.getStatus()).isEqualTo(OrderStatus.SUCCESS);
        assertThat(msg.getData()).isEqualTo(response);
    }

    @Test @DisplayName("toMessageList: should build message with list data")
    void shouldBuildListMessage() {
        OrderInvoiceDto dto = OrderInvoiceDto.builder().traceId("t1").userId("u1").productId("c1").orderId("o1").productType("CREDIT").orderType(OrderType.CARD).build();
        var r1 = new com.github.seecret1.invoice_service.dto.response.InvoiceResponse(
                "id1", "c1", CardType.DEBIT, "INV1", "RUB", InvoiceStatus.ACTIVE, BigDecimal.TEN, false);
        BaseMessage msg = mapper.toMessageList(dto, List.of(r1), OrderStatus.SUCCESS, "found");
        assertThat(msg.getData()).isEqualTo(List.of(r1));
        assertThat(msg.getProductId()).isEqualTo("c1");
    }
}

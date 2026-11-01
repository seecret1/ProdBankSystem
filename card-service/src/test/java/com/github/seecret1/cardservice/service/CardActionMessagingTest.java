package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.entity.enums.CardAction;
import com.github.seecret1.cardservice.entity.enums.CardActionStatus;
import com.github.seecret1.cardservice.kafka.CardActionMessaging;
import com.github.seecret1.cardservice.service.impl.CardActionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.concurrent.CompletableFuture;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CardActionMessagingTest {
    private final CardActionServiceImpl service = mock(CardActionServiceImpl.class);
    private final KafkaTemplate<String, OrderUpdateCardDto> kafka = mock(KafkaTemplate.class);
    private final CardActionMessaging messaging = new CardActionMessaging(service, kafka);
    private final OrderUpdateCardDto request = new OrderUpdateCardDto();

    @BeforeEach void setup() {
        ReflectionTestUtils.setField(messaging, "requestsTopic", "orders-update-card");
        ReflectionTestUtils.setField(messaging, "completedTopic", "card-action-completed");
        request.setTraceId("operation");
        request.setCardId("card");
        request.setStatus(CardActionStatus.PENDING);
        when(service.request("card", CardAction.EXTENDING, "owner", false, "operation")).thenReturn(request);
    }

    @Test void httpRequestPublishesAfterPersistenceAndRetriesSameOperation() {
        when(kafka.send("orders-update-card", "card", request))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker unavailable")))
                .thenReturn(CompletableFuture.completedFuture(null));
        assertThatThrownBy(() -> messaging.request("card", CardAction.EXTENDING, "owner", false, "operation"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(messaging.request("card", CardAction.EXTENDING, "owner", false, "operation")).isSameAs(request);
        var ordered = inOrder(service, kafka);
        ordered.verify(service).request("card", CardAction.EXTENDING, "owner", false, "operation");
        ordered.verify(kafka).send("orders-update-card", "card", request);
        ordered.verify(service).request("card", CardAction.EXTENDING, "owner", false, "operation");
        ordered.verify(kafka).send("orders-update-card", "card", request);
    }

    @Test void completedHttpRequestDoesNotPublishAgain() {
        request.setStatus(CardActionStatus.SUCCESS);
        messaging.request("card", CardAction.EXTENDING, "owner", false, "operation");
        verifyNoInteractions(kafka);
    }

    @Test void resultIsCommittedBeforeAcknowledgementAndSendFailurePropagates() {
        request.setStatus(CardActionStatus.SUCCESS);
        when(service.complete(request)).thenReturn(request);
        when(kafka.send("card-action-completed", "card", request))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker unavailable")));
        assertThatThrownBy(() -> messaging.complete(request)).isInstanceOf(IllegalStateException.class);
        var ordered = inOrder(service, kafka);
        ordered.verify(service).complete(request);
        ordered.verify(kafka).send("card-action-completed", "card", request);
    }
}

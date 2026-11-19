package com.github.seecet1.outbox_service.repository;

import com.github.seecet1.outbox_service.dto.OutboxRetry;
import com.github.seecet1.outbox_service.entity.BaseOutboxEntity;

import java.time.Instant;
import java.util.List;

public interface OutboxDeliveryRepository<T extends BaseOutboxEntity> {

    List<T> claimBatch(int limit, Instant claimedAt, Instant leaseExpiredAt);

    void markProcessedBatch(List<T> events, Instant processedAt);

    void releaseForRetryBatch(List<OutboxRetry> retries);
}

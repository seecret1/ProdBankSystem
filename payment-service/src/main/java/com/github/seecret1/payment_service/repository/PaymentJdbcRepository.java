package com.github.seecret1.payment_service.repository;

import com.github.seecret1.payment_service.entity.enums.PaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class PaymentJdbcRepository {

    private final JdbcTemplate jdbcTemplate;

    public void updateStatuses(List<PaymentStatusUpdate> updates) {
        if (updates == null || updates.isEmpty()) {
            return;
        }

        String values = updates.stream()
                .map(update -> "(?, ?)")
                .collect(Collectors.joining(", "));
        String sql = """
                UPDATE payment_bank.payments AS payment
                SET status = updates.status
                FROM (VALUES %s) AS updates(id, status)
                WHERE payment.id = updates.id
                RETURNING payment.id
                """.formatted(values);

        Object[] parameters = updates.stream()
                .flatMap(update -> java.util.stream.Stream.of(update.paymentId(), update.status().name()))
                .toArray();
        Set<String> updatedIds = new HashSet<>(jdbcTemplate.queryForList(sql, String.class, parameters));
        Set<String> missingIds = updates.stream()
                .map(PaymentStatusUpdate::paymentId)
                .collect(Collectors.toSet());
        missingIds.removeAll(updatedIds);
        if (!missingIds.isEmpty()) {
            throw new IllegalStateException("Payments not found: " + missingIds);
        }
    }

    public record PaymentStatusUpdate(String paymentId, PaymentStatus status) {
    }
}

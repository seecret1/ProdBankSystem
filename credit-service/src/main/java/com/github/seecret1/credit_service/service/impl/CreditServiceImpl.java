package com.github.seecret1.credit_service.service.impl;

import com.github.seecret1.credit_service.dto.request.CreditCreateRequest;
import com.github.seecret1.credit_service.dto.response.CreditResponse;
import com.github.seecret1.credit_service.entity.enums.CreditStatus;
import com.github.seecret1.credit_service.kafka.producer.CreditMessageKafkaProducerService;
import com.github.seecret1.credit_service.mapper.CreditMapper;
import com.github.seecret1.credit_service.repository.CreditRepository;
import com.github.seecret1.credit_service.service.CreditService;
import com.github.seecret1.credit_service.service.CreditNotificationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class CreditServiceImpl implements CreditService {

    private final CreditMessageKafkaProducerService creditMessageKafkaProducerService;

    private final CreditRepository creditRepository;

    private final CreditMapper mapper;

    private final CreditNotificationService creditNotificationService;

    @Override
    public CreditResponse create(CreditCreateRequest request, String userId) {
        log.info("Create credit: {}", request);
        var entity = mapper.toEntity(request, userId);
        creditRepository.saveAndFlush(entity);
        log.debug("Successfully created credit: ID={}", entity.getId());
        creditMessageKafkaProducerService.sendWithWait(mapper.toOrderCreditDto(entity, userId, request.comment()));
        return mapper.toResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CreditResponse> findAllByUserId(String userId) {
        return creditRepository.findAllByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CreditResponse findById(String creditId, String userId) {
        return creditRepository.findByIdAndUserIdAndDeletedFalse(creditId, userId)
                .map(mapper::toResponse)
                .orElseThrow(() -> new EntityNotFoundException("Credit not found: " + creditId));
    }

    @Override
    public CreditResponse processOrderResponse(CreditStatus status, String creditId, String userId, String invoiceId) {
        log.info("Process order response for credit ID: {}", creditId);
        var credit = creditRepository.findById(creditId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Not found credit by ID: " + creditId
                ));
        if (!Objects.equals(credit.getUserId(), userId)) {
            throw new IllegalArgumentException("Order response user does not own credit: " + creditId);
        }
        if (status == CreditStatus.ACTIVE && (invoiceId == null || invoiceId.isBlank())) {
            throw new IllegalArgumentException("Successful credit order response has no invoiceId");
        }
        if (status == credit.getStatus() && Objects.equals(invoiceId, credit.getInvoiceId())) {
            return mapper.toResponse(credit);
        }

        credit.setStatus(status);
        if (status == CreditStatus.ACTIVE) {
            credit.setInvoiceId(invoiceId);
        }
        creditRepository.save(credit);
        creditNotificationService.sendStatusNotification(credit);
        return mapper.toResponse(credit);
    }
}

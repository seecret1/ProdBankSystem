package com.github.seecret1.credit_service.service.impl;

import com.github.seecret1.credit_service.dto.request.CreditCreateRequest;
import com.github.seecret1.credit_service.dto.response.CreditResponse;
import com.github.seecret1.credit_service.kafka.producer.CreditMessageKafkaProducerService;
import com.github.seecret1.credit_service.mapper.CreditMapper;
import com.github.seecret1.credit_service.repository.CreditRepository;
import com.github.seecret1.credit_service.service.CreditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CreditServiceImpl implements CreditService {

    private final CreditMessageKafkaProducerService creditMessageKafkaProducerService;

    private final CreditRepository creditRepository;

    private final CreditMapper mapper;

    @Override
    public CreditResponse create(CreditCreateRequest request, String userId) {
        log.info("Create credit: {}", request);
        var entity = mapper.toEntity(request);
        creditRepository.save(entity);
        log.debug("Successfully created credit: ID={}", entity.getId());
        creditMessageKafkaProducerService.sendWithWait(mapper.toOrderCreditDto(entity, userId, request.comment()));
        return mapper.toResponse(entity);
    }
}

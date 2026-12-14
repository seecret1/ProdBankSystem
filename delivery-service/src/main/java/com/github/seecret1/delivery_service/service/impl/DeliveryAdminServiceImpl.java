package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.mapper.DeliveryMapper;
import com.github.seecret1.delivery_service.model.DeliveryAdminFilter;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.delivery_service.service.DeliveryAdminService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeliveryAdminServiceImpl implements DeliveryAdminService {

    private final DeliveryRepository deliveryRepository;

    private final DeliveryMapper deliveryMapper;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "deliveryAdminList", key = "#filter.toString()")
    public PageResponse<DeliveryResponse> findAll(DeliveryAdminFilter filter) {
        var pageable = filter.getPage().toPageRequest();
        var page = deliveryRepository.findForAdmin(
                normalize(filter.getUserId()),
                normalize(filter.getOrderId()),
                filter.getStatus(),
                pageable
        );

        return new PageResponse<>(
                page.getTotalElements(),
                page.getTotalPages(),
                page.getContent().stream().map(deliveryMapper::toResponse).toList()
        );
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "deliveryById", key = "#deliveryId")
    public DeliveryResponse findById(String deliveryId) {
        CardDelivery delivery = deliveryRepository.findByIdAndDeletedFalse(deliveryId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Delivery not found by ID: " + deliveryId
                ));
        return deliveryMapper.toResponse(delivery);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "deliveryByUser", key = "#userId")
    public DeliveryResponse findByUserId(String userId) {
        CardDelivery delivery = deliveryRepository
                .findFirstByRecipientUserIdAndDeletedFalseOrderByCreatedAtDescIdDesc(userId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Delivery not found for userId: " + userId
                ));
        return deliveryMapper.toResponse(delivery);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

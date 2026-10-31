package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.delivery_service.dto.CourierDto;
import com.github.seecret1.delivery_service.entity.Courier;
import com.github.seecret1.delivery_service.entity.FullName;
import com.github.seecret1.delivery_service.exception.DeliveryException;
import com.github.seecret1.delivery_service.exception.NotActiveCouriers;
import com.github.seecret1.delivery_service.mapper.CourierMapper;
import com.github.seecret1.delivery_service.repository.CourierRepository;
import com.github.seecret1.delivery_service.service.CourierService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourierServiceImpl implements CourierService {

    private final CourierRepository courierRepository;

    private final CourierMapper courierMapper;

    @Override
    @Transactional
    public CourierDto create(CourierDto dto) {
        existsByUserId(dto.userId());
        Courier courier = courierMapper.toEntity(dto);
        courierRepository.save(courier);
        log.info("Courier created: id={}, userId={}", courier.getId(), courier.getUserId());
        return courierMapper.toDto(courier);
    }

    @Override
    @Transactional
    public CourierDto register(CourierDto dto) {
        return create(dto); //TODO: временная обработка, далее нужно добавить:
                            // рассмотрение заявки на регистрацию
                            // взаимодействие с мс аналитики
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourierDto> findAll() {
        return courierRepository.findAllByDeletedFalseOrderByCreatedAtAsc().stream()
                .map(courierMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CourierDto findById(String courierId) {
        return courierMapper.toDto(findActive(courierId));
    }

    @Override
    @Transactional
    public CourierDto update(String courierId, CourierDto dto) {
        Courier courier = findActive(courierId);
        if (!courier.getUserId().equals(dto.userId())) {
            existsByUserId(dto.userId());
        }
        courier.setUserId(dto.userId());
        courier.setFullName(FullName.builder()
                .firstName(dto.fullName().getFirstName())
                .lastName(dto.fullName().getLastName())
                .middleName(dto.fullName().getMiddleName())
                .build());
        courier.setContactPhone(dto.contactPhone());
        if (dto.busy() != null) {
            courier.setBusy(dto.busy());
        }
        log.info("Courier {} updated", courierId);
        courierRepository.save(courier);
        return courierMapper.toDto(courier);
    }

    @Override
    @Transactional(readOnly = true)
    public CourierDto findAvailable() {
        return courierRepository.findFirst()
                .map(courierMapper::toDto)
                .orElseThrow(NotActiveCouriers::new);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = NotActiveCouriers.class)
    public Courier assignFirstAvailable() {
        var courier = courierRepository.findFirst()
                .orElseThrow(NotActiveCouriers::new);
        courier.setBusy(true);
        courier.setLastAssignedAt(Instant.now());
        courierRepository.save(courier);
        return courier;
    }

    @Override
    @Transactional //TODO: написать реализацию принятия заказа
    public CourierDto setBusy(String courierId, boolean busy) {
        Courier courier = findActive(courierId);
        courier.setBusy(busy);
        if (busy) courier.setLastAssignedAt(Instant.now());
        courierRepository.save(courier);
        log.info("Courier {} marked busy={}", courierId, busy);
        return courierMapper.toDto(courier);
    }

    @Override
    @Transactional
    public void setBusy(Courier courier) {
        courier.setBusy(false);
        courier.setLastAssignedAt(Instant.now());
        courierRepository.save(courier);
        log.info("Courier {} marked busy=false", courier.getId());
    }

    @Override
    @Transactional
    public void release(Courier courier) {
        courier.setBusy(false);
        log.info("Courier {} released", courier.getId());
        courierRepository.save(courier);
    }

    @Override
    @Transactional
    public void delete(String courierId, String username) {
        Courier courier = findActive(courierId);
        courier.softDelete(username);
        log.info("Courier {} soft deleted", courierId);
    }

    private Courier findActive(String courierId) {
        return courierRepository.findByIdAndDeletedFalse(courierId)
                .orElseThrow(() -> new DeliveryException("Courier %s not found", courierId));
    }

    private void existsByUserId(String userId) {
        if (courierRepository.existsByUserId(userId)) {
            throw new DeliveryException("Courier with userId: %s already exists", userId);
        }
    }
}

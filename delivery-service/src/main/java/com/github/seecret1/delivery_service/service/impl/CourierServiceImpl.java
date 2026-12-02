package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.common.entity.UserStatus;
import com.github.seecret1.delivery_service.client.UserServiceClient;
import com.github.seecret1.delivery_service.dto.CourierDto;
import com.github.seecret1.delivery_service.entity.Courier;
import com.github.seecret1.delivery_service.entity.FullName;
import com.github.seecret1.delivery_service.exception.DeliveryException;
import com.github.seecret1.delivery_service.exception.InvalidCourierCandidateException;
import com.github.seecret1.delivery_service.exception.NotActiveCouriers;
import com.github.seecret1.delivery_service.exception.UserServiceUnavailableException;
import com.github.seecret1.delivery_service.mapper.CourierMapper;
import com.github.seecret1.delivery_service.repository.CourierRepository;
import com.github.seecret1.delivery_service.service.CourierService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourierServiceImpl implements CourierService {

    private final CourierRepository courierRepository;

    private final CourierMapper courierMapper;

    private final UserServiceClient userServiceClient;

    @Override
    @Transactional
    @CacheEvict(value = {"courierAll", "courierById", "deliveryAdminList", "deliveryById", "deliveryByUser"},
            allEntries = true)
    public CourierDto create(CourierDto dto) {
        existsByUserId(dto.userId());
        verifyCourierCandidate(dto.userId());
        Courier courier = courierMapper.toEntity(dto);
        courierRepository.save(courier);
        log.info("Courier created: id={}, userId={}", courier.getId(), courier.getUserId());
        return courierMapper.toDto(courier);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "courierAll", key = "'all'")
    public List<CourierDto> findAll() {
        return courierRepository.findAllByDeletedFalseOrderByCreatedAtAsc().stream()
                .map(courierMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "courierById", key = "#courierId")
    public CourierDto findById(String courierId) {
        return courierMapper.toDto(findActive(courierId));
    }

    @Override
    @Transactional
    @CacheEvict(value = {"courierAll", "courierById", "deliveryAdminList", "deliveryById", "deliveryByUser"},
            allEntries = true)
    public CourierDto update(String courierId, CourierDto dto) {
        Courier courier = findActive(courierId);
        if (!courier.getUserId().equals(dto.userId())) {
            existsByUserId(dto.userId());
            verifyCourierCandidate(dto.userId());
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
        return courierRepository.findFirstByBusyFalseAndDeletedFalseOrderByLastAssignedAtAsc()
                .map(courierMapper::toDto)
                .orElseThrow(NotActiveCouriers::new);
    }

    @Override
    @Transactional(noRollbackFor = NotActiveCouriers.class)
    @CacheEvict(value = {"courierAll", "courierById"}, allEntries = true)
    public Courier assignFirstAvailable() {
        var courier = courierRepository.findFirstByBusyFalseAndDeletedFalseOrderByLastAssignedAtAsc()
                .orElseThrow(NotActiveCouriers::new);
        courier.setBusy(true);
        courier.setLastAssignedAt(Instant.now());
        courierRepository.save(courier);
        return courier;
    }

    @Override
    @Transactional //TODO: написать реализацию принятия заказа
    @CacheEvict(value = {"courierAll", "courierById"}, allEntries = true)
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
    @CacheEvict(value = {"courierAll", "courierById"}, allEntries = true)
    public void setBusy(Courier courier) {
        courier.setBusy(false);
        courier.setLastAssignedAt(Instant.now());
        courierRepository.save(courier);
        log.info("Courier {} marked busy=false", courier.getId());
    }

    @Override
    @Transactional
    @CacheEvict(value = {"courierAll", "courierById"}, allEntries = true)
    public void release(Courier courier) {
        courier.setBusy(false);
        log.info("Courier {} released", courier.getId());
        courierRepository.save(courier);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"courierAll", "courierById", "deliveryAdminList", "deliveryById", "deliveryByUser"},
            allEntries = true)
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

    private void verifyCourierCandidate(String userId) {
        try {
            var user = userServiceClient.findUserById(userId);
            if (user == null || user.deleted() || !UserStatus.ACTIVE.equals(user.status())) {
                throw new InvalidCourierCandidateException(userId);
            }
        } catch (FeignException.BadRequest | FeignException.NotFound ex) {
            throw new InvalidCourierCandidateException(userId);
        } catch (FeignException ex) {
            throw new UserServiceUnavailableException(ex);
        }
    }
}

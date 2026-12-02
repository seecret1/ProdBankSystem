package com.github.seecret1.office_service.service.impl;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.office_service.config.OfficePageableProperty;
import com.github.seecret1.office_service.dto.request.OfficeCreateRequest;
import com.github.seecret1.office_service.dto.request.OfficeUpdateRequest;
import com.github.seecret1.office_service.dto.response.OfficeFullResponse;
import com.github.seecret1.office_service.dto.response.OfficeMainResponse;
import com.github.seecret1.office_service.dto.response.OfficeResponse;
import com.github.seecret1.office_service.entity.Office;
import com.github.seecret1.office_service.feign.UserServiceFeignClient;
import com.github.seecret1.office_service.mapper.OfficeMapper;
import com.github.seecret1.office_service.repository.OfficeRepository;
import com.github.seecret1.office_service.service.OfficeService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OfficeServiceImpl implements OfficeService {

    private final OfficePageableProperty officePageableProperty;

    private final UserServiceFeignClient userServiceFeignClient;

    private final OfficeRepository officeRepository;

    private final OfficeMapper officeMapper;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "officeAll", key = "#pageModel.toString()")
    public PageResponse<OfficeFullResponse> findAll(PageModel pageModel) {
        log.info("Use findAll office: {}", pageModel);
        var page = officeRepository.findAll(pageModel.toPageRequest());
        log.debug("Page offices: totalElements: {}, totalPages: {}",
                page.getTotalElements(), page.getTotalPages());
        return new PageResponse<>(
                page.getTotalElements(),
                page.getTotalPages(),
                officeMapper.toFullDto(page.getContent())
        );
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "officeById", key = "#id")
    public OfficeResponse findById(String id) {
        log.info("Find office by id: {}", id);
        var office = findOfficeEntityById(id);
        log.debug("Find office: {}", office);
        return officeMapper.toDto(office);
    }

    @Override
    @Cacheable(value = "officeByCity", key = "#city")
    public List<OfficeResponse> findOfficesByCity(String city) {
        return officeMapper.toDto(officeRepository.findOfficeByCity(city));
    }

    @Override
    @Cacheable(value = "officeMain", key = "'main'")
    public OfficeMainResponse findMainOfficeNearestByCity() {
        return officeMapper.toMainResponse(officeRepository.findMainOffice());
    }

    @Override
    @Cacheable(value = "officeByCityPage",
            key = "{#city, #pageModel.number, #pageModel.size}")
    public PageResponse<OfficeResponse> findOfficesByCity(
            String city,
            PageModel pageModel
    ) {
        return findByCity(city, pageModel);
    }

    @Override
    @Cacheable(value = "officeByCityPage", key = "{#city, #number}")
    public PageResponse<OfficeResponse> findOfficesByCity(String city, int number) {
        PageModel pageModel = PageModel.builder()
                .number(number)
                .size(officePageableProperty.getDefaultPageSize())
                .build();
        return findByCity(city, pageModel);
    }

    // TODO: заменить на работу с Kafka и работой с order-service
    //  также работать с *_OWNER (владельцем)
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, propagation = Propagation.REQUIRES_NEW)
    @CacheEvict(value = {
            "officeAll", "officeById", "officeByCity", "officeMain", "officeByCityPage"
    }, allEntries = true)
    public OfficeFullResponse create(String userId, OfficeCreateRequest request) {
        log.info("Create office by request: {}", request);

        var office = officeMapper.toEntity(request);
        office.setOwnerId(userId);
        var savedOffice = officeRepository.saveAndFlush(office);
        log.debug("Office successfully created: ID={}", savedOffice.getId());
        return officeMapper.toFullDto(savedOffice);
    }

    // TODO: заменить на работу с Kafka и работой с order-service
    //  также работать с *_OWNER (владельцем)
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, propagation = Propagation.REQUIRES_NEW)
    @CacheEvict(value = {
            "officeAll", "officeById", "officeByCity", "officeMain", "officeByCityPage"
    }, allEntries = true)
    public OfficeResponse updateOffice(String id, OfficeUpdateRequest request) {
        log.info("Update office by request: {}", request);

        var office = findOfficeEntityById(id);
        var savedOffice = officeMapper.toEntity(office, request);

        officeRepository.save(savedOffice);
        log.debug("Office successfully updated: {}", savedOffice);
        return officeMapper.toDto(savedOffice);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, propagation = Propagation.REQUIRES_NEW)
    @CacheEvict(value = {
            "officeAll", "officeById", "officeByCity", "officeMain", "officeByCityPage"
    }, allEntries = true)
    public void blocked(String id) {
        log.info("Blocked/deactivate office by id: {}", id);

        var office = findOfficeEntityById(id);
        office.setActive(false);
        officeRepository.save(office);

        log.debug("Office successfully blocked/deactivated: {}", office);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, propagation = Propagation.REQUIRES_NEW)
    @CacheEvict(value = {
            "officeAll", "officeById", "officeByCity", "officeMain", "officeByCityPage"
    }, allEntries = true)
    public void delete(String userId, String id) {
        log.info("Find user by id: {}", userId);
        var user = userServiceFeignClient.findUserById(userId);

        String username = user.username();
        log.debug("Find user {} from the server", username);

        log.info("Delete office by id: {}", id);
        var office = findOfficeEntityById(id);
        office.softDelete(username);

        officeRepository.save(office);
        log.debug("Office successfully deleted: ID={}, deletedBy={}",
                office.getId(), office.getDeletedBy());
    }

    private PageResponse<OfficeResponse> findByCity(
            String city,
            PageModel pageModel
    ) {
        log.info("Find offices by city name: {}", city);
        var page = officeRepository.findOfficeByCity(city, pageModel.toPageRequest());
        log.debug("Page offices by city: totalElements: {}, totalPages: {}",
                page.getTotalElements(), page.getTotalPages());
        return new PageResponse<>(
                page.getTotalElements(),
                page.getTotalPages(),
                officeMapper.toDto(page.getContent())
        );
    }

    private Office findOfficeEntityById(String id) {
        return officeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Office not found by id: " + id
                ));
    }
}

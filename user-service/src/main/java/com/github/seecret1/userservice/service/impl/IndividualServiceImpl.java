package com.github.seecret1.userservice.service.impl;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.userservice.dto.request.IndividualRequest;
import com.github.seecret1.userservice.dto.response.IndividualResponse;
import com.github.seecret1.userservice.dto.response.IndividualProfileResponse;
import com.github.seecret1.userservice.entity.Individual;
import com.github.seecret1.userservice.entity.User;
import com.github.seecret1.userservice.entity.enums.UserStatus;
import com.github.seecret1.userservice.exception.PersonException;
import com.github.seecret1.userservice.exception.PersonDataExistsException;
import com.github.seecret1.userservice.mapper.IndividualMapper;
import com.github.seecret1.userservice.repository.IndividualRepository;
import com.github.seecret1.userservice.repository.UserRepository;
import com.github.seecret1.userservice.service.IndividualService;
import com.github.seecret1.userservice.service.InternalUserService;
import com.github.seecret1.userservice.service.RecipientUserEventService;
import com.github.seecret1.userservice.service.UserNotificationService;
import com.github.seecret1.userservice.utils.AuthUtil;
import com.github.seecret1.userservice.utils.EncryptionUtils;
import com.github.seecret1.userservice.utils.PassportMaskUtils;
import com.github.seecret1.userservice.utils.PhoneUtils;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class IndividualServiceImpl implements IndividualService {

    private final UserRepository userRepository;

    private final IndividualRepository individualRepository;

    private final IndividualMapper individualMapper;

    private final InternalUserService internalUserService;

    private final EncryptionUtils encryptionUtils;

    private final RecipientUserEventService recipientUserEventService;

    private final UserNotificationService userNotificationService;

    @Override
    @Cacheable(value = "individualAll", key = "#pageModel.toString()")
    @Transactional(readOnly = true)
    public PageResponse<IndividualResponse> findAll(PageModel pageModel) {
        log.info("Find all individuals");

        Pageable pageable = pageModel.toPageRequest();
        var page = individualRepository.findAll(pageable);
        log.debug("Find individuals list. page: {}, size list: {}, page list: {}",
                page.getTotalPages(), page.getTotalElements(), page.getContent());

        return new PageResponse<>(
                page.getTotalElements(),
                page.getTotalPages(),
                individualMapper.toResponseDto(page.getContent())
        );
    }

    @Override
    @Cacheable(value = "individualById", key = "#id")
    @Transactional(readOnly = true)
    public IndividualResponse findById(String id) {
        var individual = findIndividual(id);
        log.info("IN - findById: individual with id: [{}] successfully found", id);
        return individualMapper.toResponseDto(individual);
    }

    @Override
    @Cacheable(value = "individualByPhoneNumber", key = "#phoneNumber")
    @Transactional(readOnly = true)
    public IndividualResponse findByPhoneNumber(String phoneNumber) {
        String phoneEncrypt = encryptionUtils.encrypt(phoneNumber);
        var individual = individualRepository.findByPhoneNumber(phoneEncrypt)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Individual not found by phone number: " + phoneNumber
                ));
        log.info("IN - findByPhoneNumber: individual with phone number: [{}] successfully found", phoneNumber);
        return individualMapper.toResponseDto(individual);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "individualProfileByUser", key = "#userId")
    public IndividualProfileResponse findYour(String userId) {
        var individual = findIndividualByUserId(userId);
        return individualMapper.toProfileResponse(individual);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "individualProfileUnmaskedByUser", key = "#userId")
    public IndividualProfileResponse findYourUnmasked(String userId) {
        var individual = findIndividualByUserId(userId);
        return individualMapper.toUnmaskedProfileResponse(individual);
    }

    @Override
    @CacheEvict(
            value = {
                    "individualAll",
                    "individualById",
                    "individualByPhoneNumber",
                    "userAll",
                    "userActiveAll",
                    "userFilter",
                    "userById",
                    "userByEmail",
                    "userByUsername",
                    "userActiveById",
                    "individualProfileByUser",
                    "individualProfileUnmaskedByUser",
                    "personInfoByUser"
            },
            allEntries = true
    )
    @Transactional
    public IndividualResponse recordPersonalData(String userId, IndividualRequest request) {
        User user = internalUserService.findUserEntityById(userId);

        if (individualRepository.existsByUserId(userId)) {
            throw new PersonException("Individual profile already exists for user id=[%s]", userId);
        }

        checkPassportAndPhone(request);

        Individual individual = individualMapper.toEntity(request);
        individual.setUser(user);
        user.setStatus(UserStatus.ACTIVE);

        individualRepository.save(individual);
        recipientUserEventService.enqueue(user, individual.getPhoneNumber());

        loggingIndividualInfo(request);

        log.info("IN - recordPersonalData: individual for user [{}] created", user.getEmail());
        return individualMapper.toResponseYourDto(individual);
    }

    @Override
    @CacheEvict(
            value = {
                    "individualAll",
                    "individualByPhoneNumber",
                    "individualProfileByUser",
                    "individualProfileUnmaskedByUser",
                    "personInfoByUser",
                    "userAll",
                    "userActiveAll",
                    "userFilter",
                    "userById",
                    "userByEmail",
                    "userByUsername",
                    "userActiveById"
            }, allEntries = true
    )
    @CachePut(value = "individualById", key = "#id")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public IndividualResponse update(String id, IndividualRequest request) {
        var individual = findIndividual(id);
        AuthUtil.checkUserPersonalData(individual.getUser());
        return updateIndividual(individual, request);
    }

    @Override
    @CacheEvict(
            value = {
                    "individualAll",
                    "individualByPhoneNumber",
                    "individualProfileByUser",
                    "individualProfileUnmaskedByUser",
                    "personInfoByUser",
                    "userAll",
                    "userActiveAll",
                    "userFilter",
                    "userById",
                    "userByEmail",
                    "userByUsername",
                    "userActiveById"
            }, allEntries = true
    )
    @CachePut(value = "individualById", key = "#result.id()")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public IndividualResponse updateYour(String userId, IndividualRequest request) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "User not found by id: " + userId
                ));
        loggingIndividualInfo(request);
        var individual = user.getIndividual();
        return updateIndividual(individual, request);
    }

    @Override
    @CacheEvict(
            value = {
                    "individualAll",
                    "individualById",
                    "individualByPhoneNumber",
                    "individualProfileByUser",
                    "individualProfileUnmaskedByUser",
                    "personInfoByUser",
                    "userAll",
                    "userActiveAll",
                    "userFilter",
                    "userById",
                    "userByEmail",
                    "userByUsername",
                    "userActiveById"
            },
            allEntries = true
    )
    @Transactional
    public void softDelete(String id) {
        log.info("IN - softDelete: individual by id=[{}]", id);
        var individual = individualRepository.findById(id);
        individualRepository.softDelete(id);
        individual.ifPresent(value -> recipientUserEventService.enqueueInactive(value.getUser().getId()));
    }

    @Override
    @CacheEvict(
            value = {
                    "individualAll",
                    "individualById",
                    "individualByPhoneNumber",
                    "individualProfileByUser",
                    "individualProfileUnmaskedByUser",
                    "personInfoByUser",
                    "userAll",
                    "userActiveAll",
                    "userFilter",
                    "userById",
                    "userByEmail",
                    "userByUsername",
                    "userActiveById"
            },
            allEntries = true
    )
    @Transactional
    public void hardDelete(String id) {
        var individual = findIndividual(id);
        log.info("IN - hardDelete: individual by id=[{}]", id);
        recipientUserEventService.enqueueInactive(individual.getUser().getId());
        individualRepository.delete(individual);
    }

    private Individual findIndividual(String id) {
        return individualRepository.findById(id)
                .orElseThrow(() -> new PersonException(
                        "Individual not found by id=[%s]", id
                ));
    }

    private Individual findIndividualByUserId(String userId) {
        return individualRepository.findByUserIdAndDeletedFalse(userId)
                .orElseThrow(() -> new PersonException(
                        "Individual profile not found for user id=[%s]", userId
                ));
    }

    private IndividualResponse updateIndividual(Individual individual, IndividualRequest request) {
        checkPassportAndPhone(individual, request);

        var user = individual.getUser();
        boolean phoneNumberChanged = !Objects.equals(
                individual.getPhoneNumber(),
                encryptionUtils.encrypt(request.phoneNumber())
        );

        if (user.getStatus() == UserStatus.INACTIVE) {
            user.setStatus(UserStatus.ACTIVE);
            userRepository.save(user);
        }

        individualMapper.update(individual, request);
        individualRepository.save(individual);
        recipientUserEventService.enqueue(user, individual.getPhoneNumber());
        if (phoneNumberChanged) {
            userNotificationService.sendPhoneNumberChanged(user);
        } else {
            userNotificationService.sendPersonalDataUpdated(user);
        }
        return individualMapper.toResponseDto(individual);
    }

    private void checkPassportAndPhone(Individual individual, IndividualRequest request) {
        String newPassportNumber = request.passportNumber();
        if (newPassportNumber != null && !newPassportNumber.isEmpty()) {
            String newPassportEncrypted = encryptionUtils.encrypt(newPassportNumber);
            String currentPassportEncrypted = individual.getPassportNumber();
            if (!newPassportEncrypted.equals(currentPassportEncrypted)) {
                if (individualRepository.existsIndividualByPassportNumber(newPassportEncrypted)) {
                    throw new PersonDataExistsException(
                            "Passport number already exists"
                    );
                }
            }
        }

        String newPhoneNumber = request.phoneNumber();
        if (newPhoneNumber != null && !newPhoneNumber.isEmpty()) {
            String newPhoneEncrypted = encryptionUtils.encrypt(newPhoneNumber);
            String currentPhoneEncrypted = individual.getPhoneNumber();
            if (!newPhoneEncrypted.equals(currentPhoneEncrypted)) {
                if (individualRepository.existsIndividualByPhoneNumber(newPhoneEncrypted)) {
                    throw new PersonDataExistsException(
                            "Phone number already exists"
                    );
                }
            }
        }
    }

    private void checkPassportAndPhone(IndividualRequest request) {
        String passportNumber = request.passportNumber();
        if (passportNumber != null && !passportNumber.isEmpty()) {
            String passportEncrypted = encryptionUtils.encrypt(passportNumber);
            if (individualRepository.existsIndividualByPassportNumber(passportEncrypted)) {
                throw new PersonDataExistsException("Passport number already exists");
            }
        }
        String phoneNumber = request.phoneNumber();
        if (phoneNumber != null && !phoneNumber.isEmpty()) {
            String phoneEncrypted = encryptionUtils.encrypt(phoneNumber);
            if (individualRepository.existsIndividualByPhoneNumber(phoneEncrypted)) {
                throw new PersonDataExistsException("Phone number already exists");
            }
        }
    }

    private static void loggingIndividualInfo(IndividualRequest request) {
        log.info("Body: phoneNumber={}, passportNumber={}",
                PhoneUtils.maskPhoneWithPrefix(request.phoneNumber()),
                PassportMaskUtils.maskPassportFull(request.passportNumber()));
    }
}

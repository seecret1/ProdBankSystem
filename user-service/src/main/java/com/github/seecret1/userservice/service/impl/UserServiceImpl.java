package com.github.seecret1.userservice.service.impl;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.userservice.dto.request.CreateUserRequest;
import com.github.seecret1.userservice.dto.request.UpdateUserRequest;
import com.github.seecret1.userservice.dto.response.UserResponse;
import com.github.seecret1.userservice.entity.User;
import com.github.seecret1.userservice.entity.enums.UserStatus;
import com.github.seecret1.userservice.exception.*;
import com.github.seecret1.userservice.mapper.UserMapper;
import com.github.seecret1.userservice.model.UserFilterModel;
import com.github.seecret1.userservice.repository.UserRepository;
import com.github.seecret1.userservice.repository.IndividualRepository;
import com.github.seecret1.userservice.repository.specification.UserSpecification;
import com.github.seecret1.userservice.service.InternalUserService;
import com.github.seecret1.userservice.service.UserService;
import com.github.seecret1.userservice.service.RecipientUserEventService;
import com.github.seecret1.userservice.service.UserNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.text.MessageFormat;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService, InternalUserService {

    private final UserRepository userRepository;

    private final UserMapper userMapper;

    private final PasswordEncoder passwordEncoder;

    private final IndividualRepository individualRepository;

    private final RecipientUserEventService recipientUserEventService;

    private final UserNotificationService userNotificationService;

    @Override
    @Cacheable(value = "userAll", key = "#pageModel.toString()")
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> findAllUsers(PageModel pageModel) {
        log.info("Find all users");

        Pageable pageable = pageModel.toPageRequest();
        var page = userRepository.findAll(pageable);
        log.debug("Find users list. page: {}, size list: {}, page list: {}",
                page.getTotalPages(), page.getTotalElements(), page.getContent());

        return new PageResponse<>(
                page.getTotalElements(),
                page.getTotalPages(),
                userMapper.toListResponse(page.getContent())
        );
    }

    @Override
    @Cacheable(value = "userActiveAll", key = "#pageModel.toString()")
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> findAllActiveUsers(PageModel pageModel) {
        log.info("Find all active users");

        Pageable pageable = pageModel.toPageRequest();
        var page = userRepository.findAllActiveUsers(pageable);
        log.debug("Find active users list. page: {}, size list: {}, page list: {}",
                page.getTotalPages(), page.getTotalElements(), page.getContent());

        return new PageResponse<>(
                page.getTotalElements(),
                page.getTotalPages(),
                userMapper.toListResponse(page.getContent())
        );
    }

    @Override
    @Cacheable(value = "userFilter", key = "#filter.toString()")
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> findByFilter(UserFilterModel filter) {
        log.info("Find users by filter: {}", filter);

        var page = userRepository.findAll(
                UserSpecification.withFilter(filter),
                filter.getPage().toPageRequest()
        );
        log.debug("Find page by filter, Page: {}", page);
        return new PageResponse<>(
                page.getTotalElements(),
                page.getTotalPages(),
                userMapper.toListResponse(page.getContent())
        );
    }

    @Override
    @Cacheable(value = "userById", key = "#id")
    @Transactional(readOnly = true)
    public UserResponse findById(String id) {
        log.info("Find user by id: {}", id);
        var user = findUserEntityById(id);
        return userMapper.toResponse(user);
    }

    @Override
    @Cacheable(value = "userByEmail", key = "#email")
    @Transactional(readOnly = true)
    public UserResponse findByEmail(String email) {
        log.info("Find user by email: {}", email);
        var user = findUserEntityByEmail(email);
        return userMapper.toResponse(user);
    }

    @Override
    @Cacheable(value = "userByUsername", key = "#username")
    @Transactional(readOnly = true)
    public UserResponse findByUsername(String username) {
        log.info("Find user by username: {}", username);
        var user = findUserEntityByUsername(username);
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "userActiveById", key = "#id")
    public UserResponse findActiveById(String id) {
        var response = findById(id);
        if (response.status() != UserStatus.ACTIVE) {
            throw new UserStatusException(
                    "User status is '%s'. Complete your profile to activate the account",
                    response.status()
            );
        }
        return response;
    }

    @Override
    @CacheEvict(
            value = {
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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UserResponse create(CreateUserRequest request) {
        log.info("Call method create");

        var username = request.username();
        var email = request.email();

        if (userRepository.existsByUsernameOrEmail(username, email)) {
            throw new RegisterUserException(
                    MessageFormat.format(
                            "User by username {0} or email {1} exists",
                            username, email
                    )
            );
        }
        User user = userMapper.toEntity(request);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userRepository.save(user);

        log.debug("Success create user: {}", user);
        return userMapper.toResponse(user);
    }

    @Override
    @CacheEvict(
            value = {
                    "userAll",
                    "userActiveAll",
                    "userFilter",
                    "userByEmail",
                    "userByUsername",
                    "userActiveById",
                    "individualProfileByUser",
                    "individualProfileUnmaskedByUser",
                    "personInfoByUser"
            },
            allEntries = true
    )
    @CachePut(value = "userById", key = "#id")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UserResponse updateFull(String id, CreateUserRequest request) {
        log.info("Full update user by id: {}", id);

        User existingUser = findUserEntityById(id);
        String previousEmail = existingUser.getEmail();
        UserStatus previousStatus = existingUser.getStatus();

        existingUser.setUsername(request.username());
        existingUser.setStatus(request.status());
        existingUser.setEmail(request.email());
        existingUser.setPassword(passwordEncoder.encode(request.password()));
        existingUser.setFirstName(request.firstName());
        existingUser.setLastName(request.lastName());
        existingUser.setMiddleName(request.middleName());
        existingUser.setBirthDate(request.birthDate());
        existingUser.setRole(request.role());

        User savedUser = userRepository.save(existingUser);
        individualRepository.findByUserIdAndDeletedFalse(id)
                .ifPresent(individual -> recipientUserEventService.enqueue(savedUser, individual.getPhoneNumber()));
        if (!Objects.equals(previousEmail, savedUser.getEmail())) {
            userNotificationService.sendEmailChanged(savedUser);
        }
        if (previousStatus != UserStatus.BLOCKED && savedUser.getStatus() == UserStatus.BLOCKED) {
            userNotificationService.sendAccountBlocked(savedUser);
        }

        log.debug("Success full update user: {}", savedUser);
        return userMapper.toResponse(savedUser);
    }

    @Override
    @CacheEvict(
            value = {
                    "userAll",
                    "userActiveAll",
                    "userFilter",
                    "userByEmail",
                    "userByUsername",
                    "userActiveById",
                    "individualProfileByUser",
                    "individualProfileUnmaskedByUser",
                    "personInfoByUser"
            },
            allEntries = true
    )
    @CachePut(value = "userById", key = "#userId")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UserResponse updateYour(String userId, UpdateUserRequest request) {
        log.info("Update user by id: {}", userId);

        var userUpdate = findUserEntityById(userId);
        String previousEmail = userUpdate.getEmail();
        try {
            if (request.username() != null) {
                userUpdate.setUsername(request.username());
            }
            if (request.email() != null) {
                userUpdate.setEmail(request.email());
            }

            userRepository.save(userUpdate);
            if (!Objects.equals(previousEmail, userUpdate.getEmail())) {
                userNotificationService.sendEmailChanged(userUpdate);
            }
            log.debug("Success update user: {}", userUpdate);
            return userMapper.toResponse(userUpdate);

        } catch (DataIntegrityViolationException ex) {
            throw new PersonDataExistsException("Person data updated exists: " + ex.getMessage());
        }
    }

    @Override
    @CacheEvict(
            value = {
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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(String deletedBy, String id) {
        log.info("Delete user by id: {}", id);
        var user = findUserEntityById(id);
        log.debug("Success delete user: {}", user);

        user.softDelete(deletedBy);
        userRepository.save(user);
        individualRepository.findByUserIdAndDeletedFalse(id)
                .ifPresent(individual -> recipientUserEventService.enqueue(user, individual.getPhoneNumber()));
    }

    @Override
    @Transactional(readOnly = true)
    public User findUserEntityById(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(
                        "User not found by id: " + id
                ));
    }

    @Override
    public User findUserEntityByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException(
                        "User not found by email: " + email
                ));
    }

    @Override
    public User findUserEntityByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException(
                        "User not found by username: " + username
                ));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void saveUser(User user) {
        log.info("Save user: {}", user);
        userRepository.save(user);
        log.debug("Success save user: {}", user);
    }
}

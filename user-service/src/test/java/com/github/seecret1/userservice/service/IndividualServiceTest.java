package com.github.seecret1.userservice.service;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.userservice.dto.request.AddressRequest;
import com.github.seecret1.userservice.dto.request.IndividualRequest;
import com.github.seecret1.userservice.dto.response.AddressBaseResponse;
import com.github.seecret1.userservice.dto.response.AddressResponse;
import com.github.seecret1.userservice.dto.response.IndividualProfileResponse;
import com.github.seecret1.userservice.dto.response.IndividualResponse;
import com.github.seecret1.userservice.entity.Address;
import com.github.seecret1.userservice.entity.Country;
import com.github.seecret1.userservice.entity.Individual;
import com.github.seecret1.userservice.entity.User;
import com.github.seecret1.userservice.entity.enums.RoleType;
import com.github.seecret1.userservice.entity.enums.UserStatus;
import com.github.seecret1.userservice.exception.PersonDataExistsException;
import com.github.seecret1.userservice.exception.PersonException;
import com.github.seecret1.userservice.mapper.IndividualMapper;
import com.github.seecret1.userservice.repository.IndividualRepository;
import com.github.seecret1.userservice.repository.UserRepository;
import com.github.seecret1.userservice.service.impl.IndividualServiceImpl;
import com.github.seecret1.userservice.utils.AuthUtil;
import com.github.seecret1.userservice.utils.EncryptionUtils;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IndividualServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private IndividualRepository individualRepository;

    @Mock
    private IndividualMapper individualMapper;

    @Mock
    private InternalUserService internalUserService;

    @Mock
    private RecipientUserEventService recipientUserEventService;

    @Mock
    private EncryptionUtils encryptionUtils;

    @Mock
    private UserNotificationService userNotificationService;

    @InjectMocks
    private IndividualServiceImpl individualService;

    private User user;
    private Individual individual;
    private IndividualResponse individualResponse;
    private IndividualRequest individualRequest;
    private Address address;
    private Country country;

    @BeforeEach
    void setUp() {
        lenient().when(encryptionUtils.encrypt(anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        country = new Country();
        country.setId(1);
        country.setCode("US");
        country.setName("United States");

        address = new Address();
        address.setId("1");
        address.setAddress("123 Main St");
        address.setZipCode("12345");
        address.setCity("New York");
        address.setCountry(country);

        user = new User();
        user.setId("1");
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setStatus(UserStatus.PENDING_PROFILE);
        user.setRole(RoleType.ROLE_USER);
        user.setFirstName("Test");
        user.setLastName("User");
        user.setMiddleName("M");
        user.setBirthDate(LocalDate.of(1990, 1, 1));

        individual = new Individual();
        individual.setId("1");
        individual.setPassportNumber("AB1234567");
        individual.setPhoneNumber("+1234567890");
        individual.setUser(user);
        individual.setAddress(address);

        AddressResponse addressResponse = new AddressResponse(
                false, null, null, null, null,
                "123 Main St", "12345", "New York"
        );

        individualResponse = new IndividualResponse(
                "1", "Test", "User", "M",
                "test@example.com", "AB1234567",
                "+1234567890", addressResponse
        );

        AddressRequest addressRequest = new AddressRequest(
                "123 Main St", "12345", "New York", "US"
        );

        individualRequest = new IndividualRequest(
                "AB1234567", "+1234567890", addressRequest
        );
    }

    @Test
    void findAll_ShouldReturnPageResponse() {
        PageModel pageModel = new PageModel(0, 10);
        Page<Individual> page = new PageImpl<>(List.of(individual));
        when(individualRepository.findAll(any(Pageable.class))).thenReturn(page);
        when(individualMapper.toResponseDto(anyList())).thenReturn(List.of(individualResponse));

        PageResponse<IndividualResponse> result = individualService.findAll(pageModel);

        assertThat(result).isNotNull();
        assertThat(result.getData()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(individualRepository).findAll(any(Pageable.class));
    }

    @Test
    void findById_ShouldReturnIndividualResponse_WhenExists() {
        when(individualRepository.findById(anyString())).thenReturn(Optional.of(individual));
        when(individualMapper.toResponseDto(individual)).thenReturn(individualResponse);

        IndividualResponse result = individualService.findById("AB1234567");

        assertThat(result).isNotNull();
        assertThat(result.passportNumber()).isEqualTo("AB1234567");
        verify(individualRepository).findById("AB1234567");
    }

    @Test
    void findById_ShouldThrowEntityNotFoundException_WhenNotExists() {
        when(individualRepository.findById(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> individualService.findById("nonexistent"))
                .isInstanceOf(PersonException.class)
                .hasMessageContaining("Individual not found by id=[nonexistent]");
    }

    @Test
    void findYour_ShouldReturnUnmaskedProfileForAuthenticatedUser() {
        var profileResponse = new IndividualProfileResponse(
                "1", "Test", "User", "M", "test@example.com",
                "AB1234567", "+1234567890",
                new AddressBaseResponse("123 Main St", "12345", "New York", "US", false)
        );
        when(individualRepository.findByUserIdAndDeletedFalse("1")).thenReturn(Optional.of(individual));
        when(individualMapper.toProfileResponse(individual)).thenReturn(profileResponse);

        var result = individualService.findYour("1");

        assertThat(result).isEqualTo(profileResponse);
        verify(individualRepository).findByUserIdAndDeletedFalse("1");
        verify(individualMapper).toProfileResponse(individual);
    }

    @Test
    void findYour_ShouldThrowPersonException_WhenProfileDoesNotExist() {
        when(individualRepository.findByUserIdAndDeletedFalse("1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> individualService.findYour("1"))
                .isInstanceOf(PersonException.class)
                .hasMessageContaining("Individual profile not found for user id=[1]");
    }

    @Test
    void findYourUnmasked_ShouldReturnDecryptedProfileForAuthenticatedUser() {
        var profileResponse = new IndividualProfileResponse(
                "1", "Test", "User", "M", "test@example.com",
                "AB1234567", "+1234567890",
                new AddressBaseResponse("123 Main St", "12345", "New York", "US", false)
        );
        when(individualRepository.findByUserIdAndDeletedFalse("1")).thenReturn(Optional.of(individual));
        when(individualMapper.toUnmaskedProfileResponse(individual)).thenReturn(profileResponse);

        var result = individualService.findYourUnmasked("1");

        assertThat(result).isEqualTo(profileResponse);
        verify(individualMapper).toUnmaskedProfileResponse(individual);
    }

    @Test
    void recordPersonalData_ShouldReturnIndividualResponse_WhenValidRequest() {
        Individual newIndividual = new Individual();
        newIndividual.setId("1");
        newIndividual.setPassportNumber("AB1234567");
        newIndividual.setPhoneNumber("+1234567890");
        newIndividual.setAddress(address);

        when(internalUserService.findUserEntityById(anyString())).thenReturn(user);
        when(individualRepository.existsByUserId(anyString())).thenReturn(false);
        when(individualMapper.toEntity(any(IndividualRequest.class))).thenReturn(newIndividual);
        when(individualRepository.save(any(Individual.class))).thenAnswer(inv -> inv.getArgument(0));

        IndividualResponse mockResponse = new IndividualResponse(
                "1", "Test", "User", "M",
                "test@example.com", "AB1234567",
                "+1234567890", null
        );
        when(individualMapper.toResponseYourDto(any(Individual.class))).thenReturn(mockResponse);

        try (MockedStatic<AuthUtil> authUtil = mockStatic(AuthUtil.class)) {
            IndividualResponse result = individualService.recordPersonalData("1", individualRequest);

            assertThat(result).isNotNull();
            assertThat(result.passportNumber()).isEqualTo("AB1234567");
            verify(individualRepository).save(any(Individual.class));
        }
    }

    @Test
    void recordPersonalData_ShouldThrowPersonException_WhenProfileExists() {
        when(internalUserService.findUserEntityById(anyString())).thenReturn(user);
        when(individualRepository.existsByUserId(anyString())).thenReturn(true);

        assertThatThrownBy(() -> individualService.recordPersonalData("1", individualRequest))
                .isInstanceOf(PersonException.class)
                .hasMessageContaining("Individual profile already exists");
    }

    @Test
    void update_ShouldReturnUpdatedIndividualResponse_WhenValid() {
        User activeUser = new User();
        activeUser.setId("1");
        activeUser.setStatus(UserStatus.ACTIVE);
        activeUser.setEmail("test@example.com");

        Individual testIndividual = new Individual();
        testIndividual.setId("1");
        testIndividual.setPassportNumber("AB1234567");
        testIndividual.setPhoneNumber("+1234567890");
        testIndividual.setUser(activeUser);
        testIndividual.setAddress(address);

        IndividualRequest updateRequest = new IndividualRequest(
                "XY9876543", "+9876543210",
                new AddressRequest("456 Main St", "54321", "Boston", "US")
        );

        when(individualRepository.findById(anyString())).thenReturn(Optional.of(testIndividual));
        when(individualRepository.existsIndividualByPassportNumber("XY9876543")).thenReturn(false);
        when(individualRepository.existsIndividualByPhoneNumber("+9876543210")).thenReturn(false);
        when(individualRepository.save(any(Individual.class))).thenReturn(testIndividual);
        when(individualMapper.toResponseDto(any(Individual.class))).thenReturn(individualResponse);
        doNothing().when(individualMapper).update(any(Individual.class), any(IndividualRequest.class));

        IndividualResponse result = individualService.update("AB1234567", updateRequest);

        assertThat(result).isNotNull();
        verify(individualRepository).save(testIndividual);
        verify(individualMapper).update(testIndividual, updateRequest);
    }

    @Test
    void update_ShouldThrowIndividualDataExistsException_WhenPassportAlreadyExists() {
        User activeUser = new User();
        activeUser.setId("1");
        activeUser.setStatus(UserStatus.ACTIVE);

        Individual testIndividual = new Individual();
        testIndividual.setId("1");
        testIndividual.setPassportNumber("AB1234567");
        testIndividual.setPhoneNumber("+1234567890");
        testIndividual.setUser(activeUser);

        when(individualRepository.findById(anyString())).thenReturn(Optional.of(testIndividual));
        when(individualRepository.existsIndividualByPassportNumber("NEW_PASSPORT")).thenReturn(true);

        IndividualRequest requestWithNewPassport = new IndividualRequest(
                "NEW_PASSPORT", "+1234567890",
                new AddressRequest("123 Main St", "12345", "New York", "US")
        );

        assertThatThrownBy(() -> individualService.update("AB1234567", requestWithNewPassport))
                .isInstanceOf(PersonDataExistsException.class)
                .hasMessageContaining("Passport number already exists");
    }

    @Test
    void update_ShouldThrowIndividualDataExistsException_WhenPhoneAlreadyExists() {
        User activeUser = new User();
        activeUser.setId("1");
        activeUser.setStatus(UserStatus.ACTIVE);

        Individual testIndividual = new Individual();
        testIndividual.setId("1");
        testIndividual.setPassportNumber("AB1234567");
        testIndividual.setPhoneNumber("+1234567890");
        testIndividual.setUser(activeUser);

        when(individualRepository.findById(anyString())).thenReturn(Optional.of(testIndividual));
        when(individualRepository.existsIndividualByPhoneNumber("+9999999999")).thenReturn(true);

        IndividualRequest requestWithNewPhone = new IndividualRequest(
                "AB1234567", "+9999999999",
                new AddressRequest("123 Main St", "12345", "New York", "US")
        );

        assertThatThrownBy(() -> individualService.update("AB1234567", requestWithNewPhone))
                .isInstanceOf(PersonDataExistsException.class)
                .hasMessageContaining("Phone number already exists");
    }

    @Test
    void update_ShouldThrowPersonException_WhenIndividualNotFound() {
        when(individualRepository.findById(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> individualService.update("nonexistent", individualRequest))
                .isInstanceOf(PersonException.class)
                .hasMessageContaining("Individual not found by id=[nonexistent]");
    }

    @Test
    void updateYour_ShouldReturnUpdatedIndividualResponse_WhenValid() {
        User activeUser = new User();
        activeUser.setId("1");
        activeUser.setStatus(UserStatus.ACTIVE);
        activeUser.setEmail("test@example.com");

        Individual testIndividual = new Individual();
        testIndividual.setId("1");
        testIndividual.setPassportNumber("AB1234567");
        testIndividual.setPhoneNumber("+1234567890");
        testIndividual.setUser(activeUser);
        testIndividual.setAddress(address);
        activeUser.setIndividual(testIndividual);

        IndividualRequest updateRequest = new IndividualRequest(
                "XY9876543", "+9876543210",
                new AddressRequest("456 Main St", "54321", "Boston", "US")
        );

        when(userRepository.findById(anyString())).thenReturn(Optional.of(activeUser));
        when(individualRepository.existsIndividualByPassportNumber("XY9876543")).thenReturn(false);
        when(individualRepository.existsIndividualByPhoneNumber("+9876543210")).thenReturn(false);
        when(individualRepository.save(any(Individual.class))).thenReturn(testIndividual);
        when(individualMapper.toResponseDto(any(Individual.class))).thenReturn(individualResponse);
        doNothing().when(individualMapper).update(any(Individual.class), any(IndividualRequest.class));

        IndividualResponse result = individualService.updateYour("1", updateRequest);

        assertThat(result).isNotNull();
        verify(individualRepository).save(testIndividual);
        verify(individualMapper).update(testIndividual, updateRequest);
    }

    @Test
    void updateYour_ShouldThrowIndividualDataExistsException_WhenPassportAlreadyExists() {
        User activeUser = new User();
        activeUser.setId("1");
        activeUser.setStatus(UserStatus.ACTIVE);

        Individual testIndividual = new Individual();
        testIndividual.setId("1");
        testIndividual.setPassportNumber("AB1234567");
        testIndividual.setPhoneNumber("+1234567890");
        testIndividual.setUser(activeUser);
        activeUser.setIndividual(testIndividual);

        when(userRepository.findById(anyString())).thenReturn(Optional.of(activeUser));
        when(individualRepository.existsIndividualByPassportNumber("NEW_PASSPORT")).thenReturn(true);

        IndividualRequest requestWithNewPassport = new IndividualRequest(
                "NEW_PASSPORT", "+1234567890",
                new AddressRequest("123 Main St", "12345", "New York", "US")
        );

        assertThatThrownBy(() -> individualService.updateYour("1", requestWithNewPassport))
                .isInstanceOf(PersonDataExistsException.class)
                .hasMessageContaining("Passport number already exists");
    }

    @Test
    void updateYour_ShouldThrowIndividualDataExistsException_WhenPhoneAlreadyExists() {
        User activeUser = new User();
        activeUser.setId("1");
        activeUser.setStatus(UserStatus.ACTIVE);

        Individual testIndividual = new Individual();
        testIndividual.setId("1");
        testIndividual.setPassportNumber("AB1234567");
        testIndividual.setPhoneNumber("+1234567890");
        testIndividual.setUser(activeUser);
        activeUser.setIndividual(testIndividual);

        when(userRepository.findById(anyString())).thenReturn(Optional.of(activeUser));
        when(individualRepository.existsIndividualByPhoneNumber("+9999999999")).thenReturn(true);

        IndividualRequest requestWithNewPhone = new IndividualRequest(
                "AB1234567", "+9999999999",
                new AddressRequest("123 Main St", "12345", "New York", "US")
        );

        assertThatThrownBy(() -> individualService.updateYour("1", requestWithNewPhone))
                .isInstanceOf(PersonDataExistsException.class)
                .hasMessageContaining("Phone number already exists");
    }

    @Test
    void updateYour_ShouldThrowEntityNotFoundException_WhenUserNotFound() {
        when(userRepository.findById(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> individualService.updateYour("999", individualRequest))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("User not found by id");
    }

    @Test
    void softDelete_ShouldCallRepositorySoftDelete() {
        doNothing().when(individualRepository).softDelete(anyString());
        individualService.softDelete("AB1234567");
        verify(individualRepository).softDelete("AB1234567");
    }

    @Test
    void hardDelete_ShouldDeleteIndividual_WhenExists() {
        when(individualRepository.findById(anyString())).thenReturn(Optional.of(individual));
        doNothing().when(individualRepository).delete(any(Individual.class));

        individualService.hardDelete("AB1234567");

        verify(individualRepository).delete(individual);
    }

    @Test
    void hardDelete_ShouldThrowPersonException_WhenIndividualNotFound() {
        when(individualRepository.findById(anyString())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> individualService.hardDelete("nonexistent"))
                .isInstanceOf(PersonException.class);
    }
}

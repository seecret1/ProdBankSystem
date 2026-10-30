package com.github.seecret1.delivery_service.aop;

import com.github.seecret1.delivery_service.entity.Courier;
import com.github.seecret1.delivery_service.repository.CourierRepository;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourierAccessAspectTest {

    private static final String USER_ID = "user-1";

    @Mock
    private CourierRepository courierRepository;

    @InjectMocks
    private CourierAccessAspect courierAccessAspect;

    private final CourierOnly courierOnly = mock(CourierOnly.class);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldAllowActiveCourier() {
        authenticate(USER_ID);
        when(courierRepository.findByUserIdAndDeletedFalse(USER_ID))
                .thenReturn(Optional.of(mock(Courier.class)));

        assertThatNoException().isThrownBy(
                () -> courierAccessAspect.checkCourierAccess(courierOnly)
        );

        verify(courierRepository).findByUserIdAndDeletedFalse(USER_ID);
    }

    @Test
    void shouldRejectUserWhoIsNotActiveCourier() {
        authenticate(USER_ID);
        when(courierRepository.findByUserIdAndDeletedFalse(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> courierAccessAspect.checkCourierAccess(courierOnly))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("User is not an active courier");
    }

    @Test
    void shouldRejectMissingAuthentication() {
        assertThatThrownBy(() -> courierAccessAspect.checkCourierAccess(courierOnly))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Authenticated user is required");
    }

    private void authenticate(String userId) {
        UserPrincipal principal = new UserPrincipal(
                "courier@example.com",
                "password",
                List.of(),
                userId,
                "courier@example.com",
                "ROLE_USER"
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
    }
}

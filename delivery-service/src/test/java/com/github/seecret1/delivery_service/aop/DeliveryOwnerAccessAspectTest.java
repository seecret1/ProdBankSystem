package com.github.seecret1.delivery_service.aop;

import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import org.aspectj.lang.JoinPoint;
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

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryOwnerAccessAspectTest {

    private static final String USER_ID = "user-1";
    private static final String ORDER_ID = "order-1";

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private JoinPoint joinPoint;

    @Mock
    private DeliveryOwnerOnly deliveryOwnerOnly;

    @InjectMocks
    private DeliveryOwnerAccessAspect aspect;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void allowsOwner() {
        authenticate();
        when(joinPoint.getArgs()).thenReturn(new Object[]{ORDER_ID});
        when(deliveryRepository.existsByOrderIdAndRecipientUserIdAndDeletedFalse(ORDER_ID, USER_ID))
                .thenReturn(true);

        assertThatNoException().isThrownBy(() -> aspect.checkOwnership(joinPoint, deliveryOwnerOnly));

        verify(deliveryRepository)
                .existsByOrderIdAndRecipientUserIdAndDeletedFalse(ORDER_ID, USER_ID);
    }

    @Test
    void rejectsAnotherUsersOrder() {
        authenticate();
        when(joinPoint.getArgs()).thenReturn(new Object[]{ORDER_ID});
        when(deliveryRepository.existsByOrderIdAndRecipientUserIdAndDeletedFalse(ORDER_ID, USER_ID))
                .thenReturn(false);

        assertThatThrownBy(() -> aspect.checkOwnership(joinPoint, deliveryOwnerOnly))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Delivery does not belong to authenticated user");
    }

    @Test
    void rejectsMissingAuthentication() {
        assertThatThrownBy(() -> aspect.checkOwnership(joinPoint, deliveryOwnerOnly))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Authenticated user is required");

        verifyNoInteractions(deliveryRepository);
    }

    private void authenticate() {
        UserPrincipal principal = new UserPrincipal(
                "user@example.com", "", List.of(), USER_ID, "user@example.com", "ROLE_USER"
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
    }
}

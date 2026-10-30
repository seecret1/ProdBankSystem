package com.github.seecret1.delivery_service.aop;

import com.github.seecret1.delivery_service.entity.Courier;
import com.github.seecret1.delivery_service.repository.CourierRepository;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import org.aspectj.lang.JoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourierAccessAspectTest {

    private static final String USER_ID = "user-1";

    private static final String DELIVERY_ID = "delivery-1";

    @Mock
    private CourierRepository courierRepository;

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private JoinPoint joinPoint;

    @InjectMocks
    private CourierAccessAspect courierAccessAspect;

    private final CourierOnly courierOnly = mock(CourierOnly.class);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldAllowCourierAssignedToDelivery() {
        authenticate(USER_ID);
        mockDeliveryIdArgument();
        when(courierRepository.findByUserIdAndDeletedFalse(USER_ID))
                .thenReturn(Optional.of(mock(Courier.class)));
        when(deliveryRepository.existsByIdAndCourierUserId(DELIVERY_ID, USER_ID))
                .thenReturn(true);

        assertThatNoException().isThrownBy(
                () -> courierAccessAspect.checkCourierAccess(joinPoint, courierOnly)
        );

        verify(courierRepository).findByUserIdAndDeletedFalse(USER_ID);
        verify(deliveryRepository).existsByIdAndCourierUserId(DELIVERY_ID, USER_ID);
    }

    @Test
    void shouldRejectUserWhoIsNotActiveCourier() {
        authenticate(USER_ID);
        when(courierRepository.findByUserIdAndDeletedFalse(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> courierAccessAspect.checkCourierAccess(joinPoint, courierOnly))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("User is not an active courier");

        verifyNoInteractions(deliveryRepository);
    }

    @Test
    void shouldRejectCourierNotAssignedToDelivery() {
        authenticate(USER_ID);
        mockDeliveryIdArgument();
        when(courierRepository.findByUserIdAndDeletedFalse(USER_ID))
                .thenReturn(Optional.of(mock(Courier.class)));
        when(deliveryRepository.existsByIdAndCourierUserId(DELIVERY_ID, USER_ID))
                .thenReturn(false);

        assertThatThrownBy(() -> courierAccessAspect.checkCourierAccess(joinPoint, courierOnly))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Delivery is not assigned to authenticated courier");
    }

    @Test
    void shouldRejectMissingAuthentication() {
        assertThatThrownBy(() -> courierAccessAspect.checkCourierAccess(joinPoint, courierOnly))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Authenticated user is required");

        verifyNoInteractions(courierRepository, deliveryRepository);
    }

    @Test
    void shouldApplyCheckWhenAnnotationIsDeclaredOnClass() {
        authenticate(USER_ID);
        when(courierRepository.findByUserIdAndDeletedFalse(USER_ID))
                .thenReturn(Optional.of(mock(Courier.class)));
        when(deliveryRepository.existsByIdAndCourierUserId(DELIVERY_ID, USER_ID))
                .thenReturn(false);

        AspectJProxyFactory proxyFactory = new AspectJProxyFactory(new ClassAnnotatedEndpoint());
        proxyFactory.addAspect(courierAccessAspect);
        ClassAnnotatedEndpoint proxy = proxyFactory.getProxy();

        assertThatThrownBy(() -> proxy.update(DELIVERY_ID))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Delivery is not assigned to authenticated courier");
    }

    private void mockDeliveryIdArgument() {
        when(joinPoint.getArgs()).thenReturn(new Object[]{DELIVERY_ID});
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

    @CourierOnly
    static class ClassAnnotatedEndpoint {

        public void update(String deliveryId) {
        }
    }
}

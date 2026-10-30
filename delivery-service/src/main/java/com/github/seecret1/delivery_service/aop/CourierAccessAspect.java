package com.github.seecret1.delivery_service.aop;

import com.github.seecret1.delivery_service.repository.CourierRepository;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
public class CourierAccessAspect {

    private final CourierRepository courierRepository;

    private final DeliveryRepository deliveryRepository;

    @Before("""
            @within(courierOnly)
            || @annotation(courierOnly)
            """)
    public void checkCourierAccess(JoinPoint joinPoint, CourierOnly courierOnly) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Authenticated user is required");
        }

        courierRepository.findByUserIdAndDeletedFalse(principal.getUserId())
                .orElseThrow(() -> new AccessDeniedException(
                        "User is not an active courier"
                ));

        String deliveryId = getDeliveryId(joinPoint);
        if (!deliveryRepository.existsByIdAndCourierUserId(deliveryId, principal.getUserId())) {
            throw new AccessDeniedException(
                    "Delivery is not assigned to authenticated courier"
            );
        }
    }

    private String getDeliveryId(JoinPoint joinPoint) {
        Object[] arguments = joinPoint.getArgs();
        if (arguments.length == 0) {
            throw new IllegalStateException("Delivery ID argument is required");
        }

        Object deliveryId = arguments[0];
        if (!(deliveryId instanceof String value) || value.isBlank()) {
            throw new IllegalStateException("Delivery ID argument must be a non-blank string");
        }
        return value;
    }
}

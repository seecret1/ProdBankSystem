package com.github.seecret1.delivery_service.aop;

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
public class DeliveryOwnerAccessAspect {

    private final DeliveryRepository deliveryRepository;

    @Before("@annotation(com.github.seecret1.delivery_service.aop.DeliveryOwnerOnly)")
    public void checkOwnership(JoinPoint joinPoint) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Authenticated user is required");
        }

        String orderId = extractOrderId(joinPoint);
        if (!deliveryRepository.existsByOrderIdAndRecipientUserIdAndDeletedFalse(
                orderId, principal.getUserId()
        )) {
            throw new AccessDeniedException("Delivery does not belong to authenticated user");
        }
    }

    private String extractOrderId(JoinPoint joinPoint) {
        Object[] arguments = joinPoint.getArgs();
        if (arguments.length == 0 || !(arguments[0] instanceof String orderId) || orderId.isBlank()) {
            throw new IllegalStateException("Order ID argument must be a non-blank string");
        }
        return orderId;
    }
}

package com.github.seecret1.delivery_service.aop;

import com.github.seecret1.delivery_service.repository.CourierRepository;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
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

    @Before("@annotation(courierOnly)")
    public void checkCourierAccess(CourierOnly courierOnly) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Authenticated user is required");
        }

        courierRepository.findByUserIdAndDeletedFalse(principal.getUserId())
                .orElseThrow(() -> new AccessDeniedException(
                        "User is not an active courier"
                ));
    }
}

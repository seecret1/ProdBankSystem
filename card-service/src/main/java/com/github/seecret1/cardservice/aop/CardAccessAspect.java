package com.github.seecret1.cardservice.aop;

import com.github.seecret1.cardservice.entity.enums.RoleType;
import com.github.seecret1.cardservice.exception.CardNotFoundException;
import com.github.seecret1.cardservice.repository.CardActionRequestRepository;
import com.github.seecret1.cardservice.repository.CardRepository;
import com.github.seecret1.cardservice.utils.CardHashUtils;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@Aspect
@Component
@RequiredArgsConstructor
public class CardAccessAspect {

    private final CardRepository cardRepository;

    private final CardActionRequestRepository actionRepository;

    @Before("@annotation(access)")
    public void checkAccess(JoinPoint joinPoint, CardAccess access) {
        Object[] arguments = joinPoint.getArgs();
        if (access.idArgument() < 0 || access.idArgument() >= arguments.length) {
            throw new IllegalStateException("Invalid card access argument index");
        }

        Object argument = arguments[access.idArgument()];
        String ownerId = findOwner(argument, access.resource());
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (!hasAccess(ownerId, authentication, access.mode())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    private String findOwner(Object argument, CardResource resource) {
        String resourceId = Objects.toString(argument, null);
        return switch (resource) {
            case CARD_ID -> cardRepository.findById(resourceId)
                    .orElseThrow(() -> new CardNotFoundException("Card not found by id: " + resourceId))
                    .getUserId();
            case CARD_NUMBER -> cardRepository.findByNumberHash(CardHashUtils.hash(resourceId))
                    .orElseThrow(() -> new CardNotFoundException("Card not found by number"))
                    .getUserId();
            case ACTION_ID -> actionRepository.findById(resourceId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card action not found"))
                    .getUserId();
            case PRINCIPAL -> {
                if (!(argument instanceof UserPrincipal principal)) {
                    throw new IllegalStateException("User principal is required for access check");
                }
                yield principal.getUserId();
            }
        };
    }

    private boolean hasAccess(String ownerId, Authentication authentication, AccessMode mode) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return false;
        }
        boolean admin = hasAuthority(authentication, RoleType.ROLE_ADMIN);
        boolean manager = hasAuthority(authentication, RoleType.ROLE_MANAGER);
        return admin || mode == AccessMode.READ && manager || Objects.equals(ownerId, principal.getUserId());
    }

    private boolean hasAuthority(Authentication authentication, RoleType authority) {
        return authentication.getAuthorities().stream()
                .anyMatch(granted -> granted.getAuthority().equals(authority.name()));
    }
}

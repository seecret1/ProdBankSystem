package com.github.seecret1.invoice_service.aop;

import com.github.seecret1.invoice_service.dto.request.CardInvoiceCreateRequest;
import com.github.seecret1.invoice_service.entity.enums.RoleType;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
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
public class InvoiceAccessAspect {

    private final InvoiceRepository invoiceRepository;

    @Before("@annotation(access)")
    public void checkAccess(JoinPoint joinPoint, InvoiceAccess access) {
        Object[] arguments = joinPoint.getArgs();
        if (access.idArgument() < 0 || access.idArgument() >= arguments.length) {
            throw new IllegalStateException("Invalid invoice access argument index");
        }

        String ownerId = findOwner(arguments[access.idArgument()], access.resource());
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (!hasAccess(ownerId, authentication, access.mode())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    private String findOwner(Object argument, InvoiceResource resource) {
        return switch (resource) {
            case INVOICE_ID -> invoiceRepository.findByIdNotDeleted(Objects.toString(argument, null))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"))
                    .getUserId();
            case CREATE_REQUEST -> {
                if (!(argument instanceof CardInvoiceCreateRequest request)) {
                    throw new IllegalStateException("Card invoice request is required for access check");
                }
                yield request.userId();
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

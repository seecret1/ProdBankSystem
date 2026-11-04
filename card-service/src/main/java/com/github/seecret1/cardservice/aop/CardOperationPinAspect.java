package com.github.seecret1.cardservice.aop;

import com.github.seecret1.cardservice.dto.security.CardAuthorizationRequest;
import com.github.seecret1.cardservice.service.CardOperationPinVerifier;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
public class CardOperationPinAspect {

    private final CardOperationPinVerifier verifier;

    @Before(
            value = "@annotation(verifyCardOperationPin) && args(cardId, principal, request)",
            argNames = "verifyCardOperationPin,cardId,principal,request"
    )
    public void verify(
            VerifyCardOperationPin verifyCardOperationPin,
            String cardId,
            UserPrincipal principal,
            CardAuthorizationRequest request
    ) {
        verifier.verify(cardId, principal.getUserId(), request);
    }
}

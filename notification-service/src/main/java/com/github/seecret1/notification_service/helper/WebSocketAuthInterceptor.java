package com.github.seecret1.notification_service.helper;

import com.github.seecret1.jwt_common.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel
    ) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message,
                        StompHeaderAccessor.class
                );

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authorization =
                    accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);

            if (authorization == null || !authorization.startsWith("Bearer ")) {
                throw new AccessDeniedException("JWT token is missing");
            }

            String token = authorization.substring(7);

            if (!jwtTokenProvider.validateToken(token)) {
                throw new AccessDeniedException("Invalid JWT token");
            }

            String userId = jwtTokenProvider.getUserIdFromToken(token);
            if (userId == null || userId.isBlank()) {
                throw new AccessDeniedException("JWT token does not contain userId");
            }

            accessor.setUser(new UsernamePasswordAuthenticationToken(
                    userId,
                    null,
                    List.of()
            ));
        }

        return message;
    }
}

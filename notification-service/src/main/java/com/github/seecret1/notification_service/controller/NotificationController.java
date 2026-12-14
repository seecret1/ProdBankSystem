package com.github.seecret1.notification_service.controller;

import com.github.seecret1.jwt_common.security.UserPrincipal;
import com.github.seecret1.notification_service.dto.NotificationResponse;
import com.github.seecret1.notification_service.dto.UnreadCountResponse;
import com.github.seecret1.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/public/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public Page<NotificationResponse> findAll(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return notificationService.findForUser(
                principal.getUserId(),
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return new UnreadCountResponse(notificationService.unreadCount(principal.getUserId()));
    }

    @PatchMapping("/{id}/read")
    public NotificationResponse markRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id
    ) {
        return notificationService.markRead(principal.getUserId(), id);
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllRead(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        notificationService.markAllRead(principal.getUserId());
        return ResponseEntity.noContent().build();
    }

}

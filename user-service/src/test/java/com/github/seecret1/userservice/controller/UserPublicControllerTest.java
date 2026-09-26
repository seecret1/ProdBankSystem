package com.github.seecret1.userservice.controller;

import com.github.seecret1.userservice.controller.publics.UserPublicController;
import com.github.seecret1.userservice.dto.response.UserResponse;
import com.github.seecret1.userservice.entity.User;
import com.github.seecret1.userservice.entity.enums.RoleType;
import com.github.seecret1.userservice.entity.enums.UserStatus;
import com.github.seecret1.userservice.security.CustomUserDetails;
import com.github.seecret1.userservice.service.UserService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserPublicControllerTest {

    @Test
    void shouldReturnAuthenticatedUserWithProfileStatus() {
        UserService userService = mock(UserService.class);
        UserPublicController controller = new UserPublicController(userService);
        User user = new User();
        user.setId("user-id");
        user.setUsername("test-user");
        user.setRole(RoleType.ROLE_USER);
        user.setStatus(UserStatus.PENDING_PROFILE);
        user.setDeleted(false);
        UserResponse expected = new UserResponse(
                "user-id", "test-user", UserStatus.PENDING_PROFILE,
                "user@example.com", "Test", "User", null, null,
                RoleType.ROLE_USER, null, null, false, null, null
        );
        when(userService.findById("user-id")).thenReturn(expected);

        var response = controller.findYourself(new CustomUserDetails(user));

        assertThat(response.getBody()).isEqualTo(expected);
        assertThat(response.getBody().status()).isEqualTo(UserStatus.PENDING_PROFILE);
        verify(userService).findById("user-id");
    }
}

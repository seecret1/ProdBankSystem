package com.github.seecret1.delivery_service.client;

import com.github.seecret1.delivery_service.config.feign.UserServiceFeignConfig;
import com.github.seecret1.delivery_service.dto.user.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "user-service",
        configuration = UserServiceFeignConfig.class,
        qualifiers = "rawUserServiceClient",
        primary = false
)
public interface UserServiceClient {

    @GetMapping("/api/v1/public/users/services/{id}")
    UserResponse findUserById(@PathVariable String id);
}

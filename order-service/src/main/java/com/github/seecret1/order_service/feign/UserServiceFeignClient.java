package com.github.seecret1.order_service.feign;

import com.github.seecret1.order_service.config.feign.UserServiceFeignConfig;
import com.github.seecret1.order_service.dto.user.PersonInfo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "user-service",
        configuration = UserServiceFeignConfig.class
)
public interface UserServiceFeignClient {

    @GetMapping("/api/v1/public/person/services/{userId}")
    PersonInfo getPersonInfo(@PathVariable String userId);
}

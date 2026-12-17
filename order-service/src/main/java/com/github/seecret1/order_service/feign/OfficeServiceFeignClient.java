package com.github.seecret1.order_service.feign;

import com.github.seecret1.order_service.config.feign.OfficeServiceFeignConfig;
import com.github.seecret1.order_service.dto.office.OfficeMainResponse;
import com.github.seecret1.order_service.dto.office.OfficeResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(
        name = "office-service",
        configuration = OfficeServiceFeignConfig.class,
        qualifiers = "rawOfficeServiceFeignClient",
        primary = false
)
public interface OfficeServiceFeignClient {

    @GetMapping("/api/v1/public/offices/services/{city}")
    List<OfficeResponse> findOfficeByCity(@PathVariable String city);

    @GetMapping("/api/v1/public/offices/services/main")
    OfficeMainResponse findMainOfficeNearestByCity();
}

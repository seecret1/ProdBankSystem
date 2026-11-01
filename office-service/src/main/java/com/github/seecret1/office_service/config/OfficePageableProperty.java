package com.github.seecret1.office_service.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.pageable.settings")
public class OfficePageableProperty {

    private int minPageSize;

    private int defaultPageSize;

    private int maxPageSize;
}

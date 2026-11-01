package com.github.seecret1.delivery_service.model;

import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryAdminFilter {

    private String userId;

    private String orderId;

    private DeliveryStatus status;

    @Valid
    @NotNull
    @Builder.Default
    private PageModel page = new PageModel();
}

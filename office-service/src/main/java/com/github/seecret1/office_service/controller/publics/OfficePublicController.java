package com.github.seecret1.office_service.controller.publics;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.office_service.dto.response.OfficeMainResponse;
import com.github.seecret1.office_service.dto.response.OfficeResponse;
import com.github.seecret1.office_service.service.OfficeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/public/offices")
@Tag(name = "Office Service Management", description = "API for managing office")
public class OfficePublicController {

    // TODO: вынести
    private static final String X_INTERNAL_API_KEY = "X-Internal-Api-Key";

    private final OfficeService officeService;

    @GetMapping
    @Operation(summary = "Find offices by city", description = "Find active offices by city, 20 items per page")
    public PageResponse<OfficeResponse> findOfficesByCity(
            @RequestParam @NotBlank @Size(min = 2, max = 128) String city,
            @RequestParam(defaultValue = "0") @PositiveOrZero int number
    ) {
        return officeService.findOfficesByCity(
                city.trim(),
                PageModel.builder().number(number).size(20).build()
        );
    }

    @GetMapping("/services/main")
    @Operation(summary = "Find offices by city", description = "Find offices by city")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Success find offices"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Not Found")
    })
    public OfficeMainResponse findMainOfficeNearestByCity(
            @RequestHeader(value = X_INTERNAL_API_KEY, required = false) String apiKey
    ) {
        return officeService.findMainOfficeNearestByCity(apiKey);
    }

    @GetMapping("/services/{city}")
    @Operation(summary = "Find offices by city", description = "Find offices by city")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Success find offices"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Not Found")
    })
    public List<OfficeResponse> findOfficesByCity(
            @PathVariable String city,
            @RequestHeader(value = X_INTERNAL_API_KEY, required = false) String apiKey
    ) {
        return officeService.findOfficesByCity(city, apiKey);
    }
}

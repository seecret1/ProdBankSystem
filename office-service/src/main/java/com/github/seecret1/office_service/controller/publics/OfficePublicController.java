package com.github.seecret1.office_service.controller.publics;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.office_service.dto.response.CityResponse;
import com.github.seecret1.office_service.dto.response.OfficeMainResponse;
import com.github.seecret1.office_service.dto.response.OfficeResponse;
import com.github.seecret1.office_service.metrics.CitySearchMetrics;
import com.github.seecret1.office_service.service.CityService;
import com.github.seecret1.office_service.service.OfficeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/public/offices")
@Tag(name = "Office Service Management", description = "API for managing office")
public class OfficePublicController {

    // TODO: вынести
    private static final String X_INTERNAL_API_KEY = "X-Internal-Api-Key";

    private final OfficeService officeService;

    private final CityService cityService;

    private final CitySearchMetrics citySearchMetrics;

    @GetMapping("/cities")
    @Operation(summary = "Search cities", description = "Search up to 20 cities by country and part of the name")
    public List<CityResponse> searchCities(
            @RequestParam
            @Pattern(regexp = "[A-Za-z]{3}", message = "Country code must contain three letters")
            String countryCode,
            @RequestParam
            @NotBlank
            @Size(min = 2, max = 100)
            String query
    ) {
        String normalizedCountryCode = countryCode.trim().toUpperCase(Locale.ROOT);
        String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);
        return citySearchMetrics.record(() -> cityService.search(normalizedCountryCode, normalizedQuery));
    }

    @GetMapping
    @Operation(summary = "Find available offices", description = "Find active offices in the selected city")
    public PageResponse<OfficeResponse> findAvailableOffices(
            @RequestParam
            @Pattern(regexp = "[A-Za-z]{3}", message = "Country code must contain three letters")
            String countryCode,
            @RequestParam @NotBlank @Size(max = 128) String city,
            @Valid PageModel pageModel
    ) {
        return officeService.findAvailableOffices(countryCode, city.trim(), pageModel);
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

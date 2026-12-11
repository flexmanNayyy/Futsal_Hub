package com.futsalhub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public class FieldDtos {

    public record FieldResponse(
            Long id,
            String name,
            String location,
            BigDecimal pricePerHour
    ) {}

    public record FieldCreateRequest(
            @NotBlank String name,
            String location,
            @NotNull @Positive BigDecimal pricePerHour
    ) {}

    public record FieldUpdateRequest(
            @NotBlank String name,
            String location,
            @NotNull @Positive BigDecimal pricePerHour
    ) {}
}

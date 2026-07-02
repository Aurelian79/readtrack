package com.readtrack.reading.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProgressUpdateRequest(
        @NotNull @Min(1) Integer pageNumber,
        @Min(0) Integer paragraphNumber,
        @Min(0) Integer lineNumber,
        @Size(max = 1000) String anchorText,
        @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal completionPercentage
) {
}

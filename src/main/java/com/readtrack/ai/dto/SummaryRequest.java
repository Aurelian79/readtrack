package com.readtrack.ai.dto;

import jakarta.validation.constraints.Size;

public record SummaryRequest(@Size(max = 2000) String text) {
}

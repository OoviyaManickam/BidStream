package com.bidstream.labidding.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TopUpRequest(@NotNull @Positive(message = "amount must be positive") Double amount) {}

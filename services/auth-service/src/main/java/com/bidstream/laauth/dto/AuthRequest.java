package com.bidstream.laauth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthRequest(
        @NotBlank(message = "username is required")
        @Size(min = 3, max = 30, message = "username must be 3–30 characters")
        String username,

        @NotBlank(message = "password is required")
        @Size(min = 4, max = 100, message = "password must be at least 4 characters")
        String password
) {}

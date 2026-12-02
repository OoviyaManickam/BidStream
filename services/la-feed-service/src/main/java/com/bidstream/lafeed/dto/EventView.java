package com.bidstream.lafeed.dto;

import java.time.Instant;

public record EventView(
        long seq,
        String kind,
        String actorName,
        Double amount,
        String message,
        Instant createdAt
) {}

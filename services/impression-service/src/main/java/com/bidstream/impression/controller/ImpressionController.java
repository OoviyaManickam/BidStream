package com.bidstream.impression.controller;

import com.bidstream.impression.model.Impression;
import com.bidstream.impression.service.ImpressionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/impressions")
@RequiredArgsConstructor
@Tag(name = "Impression Service", description = "Query logged impression data")
public class ImpressionController {

    private final ImpressionService impressionService;

    @GetMapping
    @Operation(summary = "Get all logged impressions")
    public ResponseEntity<List<Impression>> getAllImpressions() {
        return ResponseEntity.ok(impressionService.getAllImpressions());
    }

    @GetMapping("/campaign/{campaignId}")
    @Operation(summary = "Get impressions by campaign ID")
    public ResponseEntity<List<Impression>> getByCampaign(@PathVariable String campaignId) {
        return ResponseEntity.ok(impressionService.getImpressionsByCampaignId(campaignId));
    }

    @GetMapping("/health")
    @Operation(summary = "Health check")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "impression-service"
        ));
    }
}

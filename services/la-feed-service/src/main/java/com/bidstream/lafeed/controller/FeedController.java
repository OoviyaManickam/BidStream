package com.bidstream.lafeed.controller;

import com.bidstream.lafeed.dto.EventView;
import com.bidstream.lafeed.dto.HistoryView;
import com.bidstream.lafeed.service.FeedService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/feed")
@RequiredArgsConstructor
public class FeedController {

    private final FeedService feedService;

    // Public — the auction room polls this every ~1s.
    @GetMapping("/{auctionId}")
    public List<EventView> feed(@PathVariable Long auctionId,
                                @RequestParam(defaultValue = "0") long sinceSeq) {
        return feedService.feed(auctionId, sinceSeq);
    }

    // Authenticated — the signed-in user's verified bid/win log.
    @GetMapping("/me/history")
    public HistoryView history(@AuthenticationPrincipal String username) {
        return feedService.history(username);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "la-feed-service");
    }
}

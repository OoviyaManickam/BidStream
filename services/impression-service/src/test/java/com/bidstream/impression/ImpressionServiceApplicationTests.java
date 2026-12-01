package com.bidstream.impression;

import com.bidstream.impression.dto.ImpressionWonEvent;
import com.bidstream.impression.repository.ImpressionRepository;
import com.bidstream.impression.service.ImpressionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ImpressionServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ImpressionService impressionService;

    @Autowired
    private ImpressionRepository impressionRepository;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/impressions/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void processEventPersistsImpression() {
        ImpressionWonEvent event = new ImpressionWonEvent(
                "auction-99999", "req-99999", "campaign-101",
                "pub-1", 5.25, "2026-12-01T10:00:00Z"
        );

        impressionService.processEvent(event);

        assertThat(impressionRepository.existsByAuctionId("auction-99999")).isTrue();
    }

    @Test
    void duplicateEventIsIgnored() {
        ImpressionWonEvent event = new ImpressionWonEvent(
                "auction-duplicate-test", "req-dup", "campaign-101",
                "pub-1", 5.25, "2026-12-01T10:00:00Z"
        );

        impressionService.processEvent(event);
        impressionService.processEvent(event); // second call should be ignored

        long count = impressionRepository.findAll().stream()
                .filter(i -> i.getAuctionId().equals("auction-duplicate-test"))
                .count();
        assertThat(count).isEqualTo(1);
    }
}

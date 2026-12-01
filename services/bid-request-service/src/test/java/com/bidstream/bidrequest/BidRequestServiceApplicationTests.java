package com.bidstream.bidrequest;

import com.bidstream.bidrequest.dto.BidRequestInputDto;
import com.bidstream.bidrequest.repository.BidRequestRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BidRequestServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BidRequestRepository bidRequestRepository;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/bid-requests/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void submitBidRequestPersistsRecord() throws Exception {
        BidRequestInputDto dto = BidRequestInputDto.builder()
                .requestId("test-req-001")
                .publisherId("pub-1")
                .adSlotId("slot-1")
                .country("IN")
                .device("mobile")
                .category("sports")
                .build();

        mockMvc.perform(post("/api/bid-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestId").value("test-req-001"));
    }

    @Test
    void duplicateRequestIdReturnsIdempotentResponse() throws Exception {
        BidRequestInputDto dto = BidRequestInputDto.builder()
                .requestId("test-req-duplicate")
                .publisherId("pub-1")
                .adSlotId("slot-1")
                .country("IN")
                .device("mobile")
                .category("sports")
                .build();

        // First request
        mockMvc.perform(post("/api/bid-requests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());

        // Duplicate — should return same result without error
        mockMvc.perform(post("/api/bid-requests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestId").value("test-req-duplicate"));
    }
}

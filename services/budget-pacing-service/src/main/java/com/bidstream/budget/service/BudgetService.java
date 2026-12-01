package com.bidstream.budget.service;

import com.bidstream.budget.dto.BudgetEligibilityDto;
import com.bidstream.budget.model.Campaign;
import com.bidstream.budget.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class BudgetService {

    private final CampaignRepository campaignRepository;
    private final StringRedisTemplate redisTemplate;

    private static final String CACHE_KEY_PREFIX = "budget:eligibility:";
    private static final Duration CACHE_TTL = Duration.ofSeconds(60);

    public BudgetEligibilityDto checkEligibility(String campaignId) {
        String cached = redisTemplate.opsForValue().get(CACHE_KEY_PREFIX + campaignId);
        if (cached != null) {
            boolean cachedEligible = Boolean.parseBoolean(cached);
            log.debug("Cache hit for campaign {}: eligible={}", campaignId, cachedEligible);
            return BudgetEligibilityDto.builder()
                    .campaignId(campaignId)
                    .eligible(cachedEligible)
                    .status("CACHED")
                    .build();
        }

        Campaign campaign = getCampaign(campaignId);
        boolean eligible = campaign.getActive() && campaign.getRemainingBudget() > 0;

        log.debug("Eligibility check for {}: eligible={}, remaining={}", campaignId, eligible, campaign.getRemainingBudget());

        redisTemplate.opsForValue().set(CACHE_KEY_PREFIX + campaignId, String.valueOf(eligible), CACHE_TTL);

        return BudgetEligibilityDto.builder()
                .campaignId(campaignId)
                .eligible(eligible)
                .remainingBudget(campaign.getRemainingBudget())
                .status("OK")
                .build();
    }

    @Transactional
    public BudgetEligibilityDto deductBudget(String campaignId, double amount) {
        Campaign campaign = getCampaign(campaignId);

        if (campaign.getRemainingBudget() < amount) {
            return BudgetEligibilityDto.builder()
                    .campaignId(campaignId)
                    .eligible(false)
                    .remainingBudget(campaign.getRemainingBudget())
                    .status("INSUFFICIENT_BUDGET")
                    .message("Requested amount exceeds remaining budget")
                    .build();
        }

        campaign.setRemainingBudget(campaign.getRemainingBudget() - amount);
        campaignRepository.save(campaign);

        redisTemplate.delete(CACHE_KEY_PREFIX + campaignId);

        log.info("Deducted {} from campaign {}. Remaining: {}", amount, campaignId, campaign.getRemainingBudget());

        return BudgetEligibilityDto.builder()
                .campaignId(campaignId)
                .eligible(campaign.getRemainingBudget() > 0)
                .remainingBudget(campaign.getRemainingBudget())
                .status("OK")
                .build();
    }

    public Campaign getCampaign(String id) {
        return campaignRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Campaign not found: " + id));
    }
}

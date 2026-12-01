package com.bidstream.impression.repository;

import com.bidstream.impression.model.Impression;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ImpressionRepository extends JpaRepository<Impression, Long> {
    boolean existsByAuctionId(String auctionId);
    List<Impression> findByCampaignId(String campaignId);
}

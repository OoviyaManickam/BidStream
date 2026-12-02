package com.bidstream.labidding.repository;

import com.bidstream.labidding.model.Bid;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {
    List<Bid> findByBidderNameOrderByCreatedAtDesc(String bidderName);
}

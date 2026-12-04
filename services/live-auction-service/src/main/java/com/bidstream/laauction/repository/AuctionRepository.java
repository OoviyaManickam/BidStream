package com.bidstream.laauction.repository;

import com.bidstream.laauction.model.Auction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuctionRepository extends JpaRepository<Auction, Long> {
    List<Auction> findAllByOrderByStartTimeAsc();
    List<Auction> findByStatus(String status);
}

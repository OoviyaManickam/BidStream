package com.bidstream.bidrequest.repository;

import com.bidstream.bidrequest.model.BidRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BidRequestRepository extends JpaRepository<BidRequest, Long> {
    Optional<BidRequest> findByRequestId(String requestId);
}

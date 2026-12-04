package com.bidstream.labidding.repository;

import com.bidstream.labidding.model.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalletRepository extends JpaRepository<Wallet, String> {
}

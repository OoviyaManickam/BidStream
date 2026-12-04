package com.bidstream.labidding.repository;

import com.bidstream.labidding.model.WalletDebit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalletDebitRepository extends JpaRepository<WalletDebit, String> {
}

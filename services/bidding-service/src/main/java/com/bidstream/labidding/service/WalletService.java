package com.bidstream.labidding.service;

import com.bidstream.labidding.model.Wallet;
import com.bidstream.labidding.model.WalletDebit;
import com.bidstream.labidding.repository.WalletDebitRepository;
import com.bidstream.labidding.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    public static final double STARTING_BALANCE = 5000.0;

    private final WalletRepository wallets;
    private final WalletDebitRepository debits;

    @Transactional
    public Wallet getOrCreate(String username) {
        return wallets.findById(username).orElseGet(() ->
                wallets.save(Wallet.builder().username(username).balance(STARTING_BALANCE).build()));
    }

    @Transactional(readOnly = true)
    public double balance(String username) {
        return wallets.findById(username).map(Wallet::getBalance).orElse(STARTING_BALANCE);
    }

    @Transactional(readOnly = true)
    public boolean canAfford(String username, double amount) {
        return balance(username) >= amount;
    }

    @Transactional
    public double topUp(String username, double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Top-up amount must be positive");
        Wallet w = getOrCreate(username);
        w.setBalance(w.getBalance() + amount);
        return wallets.save(w).getBalance();
    }

    /** Idempotent debit when a user wins an auction. eventId = auctionId:seq. */
    @Transactional
    public void debitForWin(String eventId, String username, double amount) {
        if (debits.existsById(eventId)) {
            log.debug("Debit for event {} already applied — skipping", eventId);
            return;
        }
        Wallet w = getOrCreate(username);
        w.setBalance(w.getBalance() - amount);
        wallets.save(w);
        debits.save(WalletDebit.builder().eventId(eventId).username(username).amount(amount).build());
        log.info("Debited {} for winning event {} by {} — new balance {}", username, eventId, amount, w.getBalance());
    }
}

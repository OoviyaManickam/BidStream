package com.bidstream.labidding.service;

import com.bidstream.labidding.model.Wallet;
import com.bidstream.labidding.model.WalletDebit;
import com.bidstream.labidding.repository.WalletDebitRepository;
import com.bidstream.labidding.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WalletServiceTest {

    WalletRepository wallets;
    WalletDebitRepository debits;
    WalletService service;

    @BeforeEach
    void setup() {
        wallets = mock(WalletRepository.class);
        debits = mock(WalletDebitRepository.class);
        when(wallets.save(any(Wallet.class))).thenAnswer(i -> i.getArgument(0));
        when(debits.save(any(WalletDebit.class))).thenAnswer(i -> i.getArgument(0));
        service = new WalletService(wallets, debits);
    }

    @Test
    void newUserGetsStartingBalance() {
        when(wallets.findById("alice")).thenReturn(Optional.empty());
        assertThat(service.balance("alice")).isEqualTo(5000.0);
    }

    @Test
    void canAffordRespectsBalance() {
        when(wallets.findById("alice")).thenReturn(Optional.of(
                Wallet.builder().username("alice").balance(100.0).build()));
        assertThat(service.canAfford("alice", 100.0)).isTrue();
        assertThat(service.canAfford("alice", 100.01)).isFalse();
    }

    @Test
    void topUpAddsFundsAndRejectsNonPositive() {
        when(wallets.findById("alice")).thenReturn(Optional.of(
                Wallet.builder().username("alice").balance(100.0).build()));
        assertThat(service.topUp("alice", 50.0)).isEqualTo(150.0);
        assertThatThrownBy(() -> service.topUp("alice", 0.0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.topUp("alice", -5.0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void debitForWinSubtractsOnceAndIsIdempotent() {
        when(wallets.findById("alice")).thenReturn(Optional.of(
                Wallet.builder().username("alice").balance(1000.0).build()));
        when(debits.existsById("7:3")).thenReturn(false);
        service.debitForWin("7:3", "alice", 200.0);
        verify(wallets).save(argThat(w -> w.getBalance() == 800.0));

        // second delivery of the same event — already recorded, must not debit again
        when(debits.existsById("7:3")).thenReturn(true);
        service.debitForWin("7:3", "alice", 200.0);
        verify(wallets, times(1)).save(any(Wallet.class));
    }
}

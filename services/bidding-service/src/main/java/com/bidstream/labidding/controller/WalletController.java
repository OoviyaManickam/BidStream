package com.bidstream.labidding.controller;

import com.bidstream.labidding.dto.TopUpRequest;
import com.bidstream.labidding.dto.WalletView;
import com.bidstream.labidding.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping
    public WalletView get(@AuthenticationPrincipal String username) {
        return new WalletView(walletService.balance(username));
    }

    @PostMapping("/topup")
    public WalletView topUp(@Valid @RequestBody TopUpRequest req, @AuthenticationPrincipal String username) {
        return new WalletView(walletService.topUp(username, req.amount()));
    }
}

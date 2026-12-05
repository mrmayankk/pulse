package com.pulse.pulse_backend.controller;

import com.pulse.pulse_backend.entity.Wallet;
import com.pulse.pulse_backend.repository.WalletRepository;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletRepository repository;

    public WalletController(WalletRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public Wallet getWallet(@RequestParam String phone) {
        return repository.findById(phone)
            .orElseGet(() -> repository.save(
                new Wallet(phone, BigDecimal.ZERO)
            ));
    }

    @PostMapping("/topups")
    public Wallet topUp(@RequestBody Map<String, String> request) {
        String phone = request.get("phone");
        BigDecimal amount = new BigDecimal(request.get("amount"));

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        Wallet wallet = repository.findById(phone)
            .orElseGet(() -> new Wallet(phone, BigDecimal.ZERO));

        wallet.setBalance(wallet.getBalance().add(amount));

        return repository.save(wallet);
    }
}
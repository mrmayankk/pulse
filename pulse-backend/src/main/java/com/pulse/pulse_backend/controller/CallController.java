
package com.pulse.pulse_backend.controller;

import com.pulse.pulse_backend.entity.CallSession;
import com.pulse.pulse_backend.entity.Wallet;
import com.pulse.pulse_backend.repository.CallSessionRepository;
import com.pulse.pulse_backend.repository.WalletRepository;

import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/calls")
public class CallController {

    private final CallSessionRepository calls;
    private final WalletRepository wallets;

    private static final BigDecimal RATE = new BigDecimal("1.00");

    public CallController(CallSessionRepository calls,
                          WalletRepository wallets) {
        this.calls = calls;
        this.wallets = wallets;
    }

    @PostMapping
    @Transactional
    public Map<String, Object> startCall(@RequestBody Map<String, String> request) {

        String phone = request.get("phone");

        Wallet wallet = wallets.findById(phone)
                .orElseThrow(() -> new RuntimeException("Wallet not found"));

        if (wallet.getBalance().compareTo(RATE) < 0) {
            throw new RuntimeException("Insufficient wallet balance");
        }

        // Debit the first minute when the call connects.
        wallet.setBalance(wallet.getBalance().subtract(RATE));
        wallets.save(wallet);

        CallSession call = new CallSession();
        call.setCallerPhone(phone);
        call.setListenerName("Asha");
        call.setStartTime(LocalDateTime.now());
        call.setBilledMinutes(1);
        call.setActive(true);

        calls.save(call);

        return Map.of(
                "callId", call.getId(),
                "listener", "Asha",
                "status", "CONNECTED",
                "balance", wallet.getBalance()
        );
    }

    @PostMapping("/{id}/heartbeat")
    @Transactional
    public Map<String, Object> heartbeat(@PathVariable Long id) {

        CallSession call = calls.findById(id)
                .orElseThrow(() -> new RuntimeException("Call not found"));

        Wallet wallet = wallets.findById(call.getCallerPhone())
                .orElseThrow(() -> new RuntimeException("Wallet not found"));

        if (!call.isActive()) {
            return Map.of("status", "ENDED",
                    "balance", wallet.getBalance());
        }

        long seconds = Duration.between(
                call.getStartTime(), LocalDateTime.now()
        ).getSeconds();

        int requiredMinutes = Math.max(1, (int) ((seconds + 59) / 60));

        while (call.getBilledMinutes() < requiredMinutes
                && wallet.getBalance().compareTo(RATE) >= 0) {

            wallet.setBalance(wallet.getBalance().subtract(RATE));
            call.setBilledMinutes(call.getBilledMinutes() + 1);
        }

        if (call.getBilledMinutes() < requiredMinutes) {
            call.setActive(false);
            call.setEndTime(LocalDateTime.now());
        }

        wallets.save(wallet);
        calls.save(call);

        return Map.of(
                "status", call.isActive() ? "CONNECTED" : "ENDED",
                "elapsedSeconds", seconds,
                "billedMinutes", call.getBilledMinutes(),
                "balance", wallet.getBalance()
        );
    }

    @PostMapping("/{id}/end")
    @Transactional
    public Map<String, String> endCall(@PathVariable Long id) {

        CallSession call = calls.findById(id)
                .orElseThrow(() -> new RuntimeException("Call not found"));

        call.setActive(false);
        call.setEndTime(LocalDateTime.now());
        calls.save(call);

        return Map.of("status", "ENDED", "message", "Call ended successfully");
    }
}

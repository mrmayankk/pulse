# Engineering & Design Notes — Pulse

## Key Design Decisions

1. **Backend as the Single Source of Truth for Billing**
   - The Android client never calculates call charges, deducts wallet credits, or decides when a call should terminate due to insufficient funds.
   - All elapsed-time calculations (`Duration.between(startTime, LocalDateTime.now())`) and wallet debits execute inside `@Transactional` methods in `CallController.java`. The mobile client simply displays `elapsedSeconds`, `billedMinutes`, `status`, and `balance` returned by the server.

2. **Upfront First-Minute Debit + Ceiling-Based Heartbeat Settlement**
   - When `POST /api/calls` is called, the backend verifies `balance >= 1.00`, immediately debits `₹1.00` for the first started minute, and sets `billedMinutes = 1`.
   - Subsequent heartbeats (`POST /api/calls/{id}/heartbeat`) calculate `requiredMinutes = Math.max(1, (int) ((seconds + 59) / 60))` and loop only while `billedMinutes < requiredMinutes` and `balance >= 1.00`. This makes multiple heartbeats within the same 60-second window idempotent and prevents double-billing.
   - If `billedMinutes < requiredMinutes` after available credits are exhausted, the server marks `active = false` and returns `"status": "ENDED"`, prompting the mobile client to exit the in-call screen automatically.

3. **Double-Tap Call Start Protection**
   - On the Android client (`PulseDashboardScreen`), the **Call Asha** button is disabled while a network request is in flight (`enabled = !busy && (balance ?: 0.0) >= 1.0`) and includes an immediate guard (`if (busy || activeCallId != null) return`) inside `onClick` so rapid taps cannot start duplicate call sessions.

4. **Physical Device Testing via ADB Reverse Tunnel**
   - Running the Android Emulator simultaneously with Android Studio, Spring Boot, and MariaDB caused heavy CPU load. Testing on a physical Android device (`Samsung SM-X115`) using `adb reverse tcp:8080 tcp:8080` (`http://127.0.0.1:8080/`) eliminated Wi-Fi IP fluctuations and kept system thermals stable.

---

## Issues Encountered & Fixed Manually

### 1. Hibernate `FOR UPDATE OF` SQL Syntax Error on XAMPP MariaDB
- **What went wrong:** Using default MySQL dialect settings in Spring Data JPA against XAMPP's MariaDB instance generated SQL with `FOR UPDATE OF ...` syntax that MariaDB rejected at runtime.
- **How I fixed it manually:** Explicitly configured `spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MariaDBDialect` in `application.properties` so transactional wallet updates and heartbeat queries execute cleanly against `pulse_db`.

### 2. Jetpack Compose `CancellationException` Caught on Auto-End
- **What went wrong:** When the 15-second heartbeat loop received `"status": "ENDED"` from the server and set `activeCallId = null`, Jetpack Compose immediately cancelled the `LaunchedEffect(activeCallId)` coroutine scope. The generic `catch (e: Exception)` block caught Compose's internal `CancellationException` and overwrote the status text with `"Wallet error: The coroutine scope left the composition"`.
- **How I fixed it manually:** Removed the redundant `refreshWallet()` call inside `LaunchedEffect(activeCallId)` (since the heartbeat response already returns the final `balance`), updated `statusMessage` before setting `activeCallId = null`, and explicitly rethrew `CancellationException` in coroutine `catch` blocks so Compose lifecycle cancellations are never treated as network errors.
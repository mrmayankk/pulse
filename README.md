# Pulse — Paid Audio-Call & Wallet Billing Application

Pulse is a full-stack paid audio-calling application built with a **Spring Boot (Java 21)** backend and a native **Android (Kotlin + Jetpack Compose)** client. The backend acts as the single source of truth for wallet balances, per-minute billing, heartbeat tracking, and automatic call termination when a caller's balance reaches zero.

---

## Tech Stack

- **Backend:** Java 21, Spring Boot, Spring Web, Spring Data JPA, Hibernate
- **Database:** MariaDB (via XAMPP, database name: `pulse_db`)
- **Mobile Client:** Kotlin, Jetpack Compose, Retrofit 2, Gson, Kotlin Coroutines

---

## Prerequisites

1. **Java 21** installed and configured on `PATH`.
2. **XAMPP** with **MySQL / MariaDB** running on port `3306`.
3. **Android Studio** (with an Android Emulator or physical Android device with USB Debugging enabled).

---

## Database Setup

1. Open **XAMPP Control Panel** and start **MySQL (MariaDB)**.
2. Open phpMyAdmin (`http://localhost/phpmyadmin`) or a MariaDB shell and create the database:
   ```sql
   CREATE DATABASE IF NOT EXISTS pulse_db;
   ```
3. Confirm `pulse-backend/src/main/resources/application.properties` contains:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/pulse_db
   spring.datasource.username=root
   spring.datasource.password=
   spring.jpa.hibernate.ddl-auto=update
   spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MariaDBDialect
   ```

---

## Running the Backend

1. Navigate to the backend directory:
   ```powershell
   cd pulse-backend
   ```
2. Start the Spring Boot server:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
3. The API server starts on `http://localhost:8080`.

---

## Running the Android App

1. Open `PulseApp` in **Android Studio**.
2. Set the backend base URL in `app/src/main/java/com/pulse/app/network/PulseApi.kt`:
   - **Android Emulator:** `http://10.0.2.2:8080/`
   - **Physical Android Device via USB Tunnel (Recommended):**
     1. Run `adb reverse tcp:8080 tcp:8080` in the Android Studio Terminal.
     2. Set `.baseUrl("http://127.0.0.1:8080/")` in `PulseApi.kt`.
   - **Physical Android Device via Wi-Fi:** `http://<YOUR_PC_LAN_IP>:8080/`
3. Sync Gradle if prompted, select your device, and click **Run** (`Shift + F10`).

---

## Test Account & Seeded Data

- **Test Caller Phone:** `+910000000001` (starts at `₹0.00` balance; auto-created on first wallet lookup)
- **OTP Verification:** Mock SMS mode returns the generated code directly in the `dev_otp` response field and auto-fills on the login screen.
- **Seeded Listener:** `Asha` (`₹1.00` per started minute)

---

## API Endpoints

| Method | Endpoint | Request Body / Params | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/otp/request` | `{"phone": "+910000000001"}` | Generates a mock OTP and returns `dev_otp`. |
| `POST` | `/api/auth/otp/verify` | `{"phone": "+910000000001", "code": "123456"}` | Verifies the OTP and authenticates the caller. |
| `GET` | `/api/wallet?phone=%2B910000000001` | Query param `phone` | Retrieves (or initializes at `₹0.00`) the caller's wallet. |
| `POST` | `/api/wallet/topups` | `{"phone": "+910000000001", "amount": "5.00"}` | Credits mock funds to the caller's wallet. |
| `POST` | `/api/calls` | `{"phone": "+910000000001"}` | Starts a call with Asha and debits the first `₹1.00`. |
| `POST` | `/api/calls/{id}/heartbeat` | Path param `id` | Computes elapsed time, bills started minutes, and auto-ends if balance reaches `₹0.00`. |
| `POST` | `/api/calls/{id}/end` | Path param `id` | Manually terminates an active call session. |

---

## Billing Rules & Verification Tests

- **Billing Rule:** Callers pay `₹1.00` per started minute. The first `₹1.00` is debited immediately when the call connects. Every ~15 seconds, the client sends a heartbeat; the backend computes `requiredMinutes = max(1, ceil(elapsedSeconds / 60.0))` and charges only `requiredMinutes - billedMinutes`.
- **Verification Tests (PowerShell):**
  1. **Duplicate Heartbeat Test (Idempotency within the same minute):**
     Top up `₹5.00`, start a call (`$call = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/calls -ContentType "application/json" -Body '{"phone":"+910000000001"}'`), and send two immediate heartbeats to `/api/calls/$($call.callId)/heartbeat`. Both return `billedMinutes = 1` and `balance = 4.00` with no duplicate deduction.
  2. **Zero-Balance Auto-End Test:**
     Start a call with `₹2.00` balance (`₹1.00` debited on connect, `₹1.00` remaining). After 60 seconds elapse, the heartbeat bills minute 2 (`balance = 0.00`), and the subsequent heartbeat past 120 seconds sees insufficient funds (`₹0.00`), sets status to `ENDED`, and performs zero extra debits.

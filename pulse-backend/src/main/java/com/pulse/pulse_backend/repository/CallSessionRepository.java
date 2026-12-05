package com.pulse.pulse_backend.repository;

import com.pulse.pulse_backend.entity.CallSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface CallSessionRepository extends JpaRepository<CallSession, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CallSession> findById(Long id);
}
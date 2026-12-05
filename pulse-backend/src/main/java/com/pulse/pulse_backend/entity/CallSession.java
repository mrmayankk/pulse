package com.pulse.pulse_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "call_sessions")
public class CallSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String callerPhone;
    private String listenerName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int billedMinutes;
    private boolean active;

    public CallSession() {}

    public Long getId() { return id; }
    public String getCallerPhone() { return callerPhone; }
    public void setCallerPhone(String phone) { this.callerPhone = phone; }
    public String getListenerName() { return listenerName; }
    public void setListenerName(String name) { this.listenerName = name; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime time) { this.startTime = time; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime time) { this.endTime = time; }
    public int getBilledMinutes() { return billedMinutes; }
    public void setBilledMinutes(int minutes) { this.billedMinutes = minutes; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
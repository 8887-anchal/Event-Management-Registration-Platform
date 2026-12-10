package com.eventsphere.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "revoked_tokens")
public class RevokedToken {

    @Id
    @Column(length = 64)
    private String jti;

    @Column(nullable = false)
    private long expiresAtEpochMillis;

    public RevokedToken() {
    }

    public RevokedToken(String jti, long expiresAtEpochMillis) {
        this.jti = jti;
        this.expiresAtEpochMillis = expiresAtEpochMillis;
    }

    public String getJti() { return jti; }
    public void setJti(String jti) { this.jti = jti; }

    public long getExpiresAtEpochMillis() { return expiresAtEpochMillis; }
    public void setExpiresAtEpochMillis(long expiresAtEpochMillis) { this.expiresAtEpochMillis = expiresAtEpochMillis; }
}

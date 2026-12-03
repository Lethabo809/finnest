package com.finnest.bank;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bank_accounts")
public class BankAccount {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "bank_name", nullable = false, length = 50)
    private String bankName;

    @Column(name = "nickname", nullable = false, length = 100)
    private String nickname;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "short_history", nullable = false)
    private boolean shortHistory;

    protected BankAccount() {
    }

    public BankAccount(UUID userId, String bankName, String nickname) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.bankName = bankName;
        this.nickname = nickname;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getBankName() {
        return bankName;
    }

    public String getNickname() {
        return nickname;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isShortHistory() {
        return shortHistory;
    }

    public void setShortHistory(boolean shortHistory) {
        this.shortHistory = shortHistory;
    }
}

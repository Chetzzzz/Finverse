package com.Finverse.Ledger.Entity;

import com.Finverse.Ledger.Enums.LedgerAccountType;
import com.Finverse.Wallet.Entity.Wallet;
import jakarta.persistence.*;

import java.time.LocalDateTime;


@Entity
@Table(name = "ledger_accounts")
public class LedgerAccount{

@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;

@Column(nullable = false, unique = true)
private String accountNumber;

@Column(nullable = false)
private String accountName;

@Enumerated(EnumType.STRING)
@Column(nullable = false)
private LedgerAccountType accountType;

@Column(nullable = false)
private String status;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wallet_id",  unique = true)
    private Wallet wallet;


@Column(nullable = false)
private LocalDateTime createdAt;


    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }


    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public LedgerAccountType getAccountType() {
        return accountType;
    }

    public void setAccountType(LedgerAccountType accountType) {
        this.accountType = accountType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Wallet getWallet() {
        return wallet;
    }

    public void setWallet(Wallet wallet) {
        this.wallet = wallet;
    }
}

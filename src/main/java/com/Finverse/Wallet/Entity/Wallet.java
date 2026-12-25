package com.Finverse.Wallet.Entity;

import com.Finverse.User.Entity.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "wallets")
public class Wallet {

@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

@OneToOne
@JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

@Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    private String currency;

    private String status;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate(){

        createdAt = LocalDateTime.now();

        if (balance == null){
            balance = BigDecimal.ZERO;
        }
        if (currency == null){
            currency = "INR";
        }
        if (status == null){
            status = "ACTIVE";
        }
    }


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

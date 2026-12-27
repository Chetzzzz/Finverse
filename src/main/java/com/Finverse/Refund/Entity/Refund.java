package com.Finverse.Refund.Entity;


import com.Finverse.Payment.Entity.WalletTransaction;
import jakarta.persistence.*;
import java.time.LocalDateTime;


@Entity
@Table(name = "refunds")
public class Refund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_transaction_id", nullable = false, unique = true)
    private WalletTransaction originalTransaction;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "refund_transaction_id", nullable = false, unique = true)
    private WalletTransaction refundTransaction;

    @Column(nullable = false)
    private LocalDateTime createdAt;



    public Refund() {
    }




    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public WalletTransaction getOriginalTransaction() {
        return originalTransaction;
    }

    public void setOriginalTransaction(WalletTransaction originalTransaction) {
        this.originalTransaction = originalTransaction;
    }

    public WalletTransaction getRefundTransaction() {
        return refundTransaction;
    }

    public void setRefundTransaction(WalletTransaction refundTransaction) {
        this.refundTransaction = refundTransaction;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
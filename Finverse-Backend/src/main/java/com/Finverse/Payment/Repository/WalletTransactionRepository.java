package com.Finverse.Payment.Repository;

import com.Finverse.Payment.Entity.WalletTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction,Long> {


    List<WalletTransaction> findBySenderId(Long senderId);

    List<WalletTransaction> findByRecipientId(Long recipientId);

    Optional<WalletTransaction> findByReferenceNumber (String referenceNumber);

    Optional<WalletTransaction> findByIdempotencyKey(String idempotencyKey);


    @Query("""
        SELECT COALESCE(SUM(t.amount), 0)
        FROM WalletTransaction t
        WHERE t.sender.id = :userId
        AND t.status = 'SUCCESS'
        AND t.transactionType IN ('WALLET_TRANSFER', 'MERCHANT_PAYMENT')
        AND t.createdAt >= :start
        AND t.createdAt < :end
        """)
    BigDecimal getTotalDailyOutgoing(
            @Param("userId") Long userId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );



    @Query("""
        SELECT COALESCE(SUM(t.amount), 0)
        FROM WalletTransaction t
        WHERE t.recipient.id = :userId
        AND t.status = 'SUCCESS'
        AND t.transactionType = 'WALLET_TOP_UP'
        AND t.createdAt >= :start
        AND t.createdAt < :end
        """)
    BigDecimal getTotalDailyTopUps(
            @Param("userId") Long userId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );



    @Query("""
    SELECT t
    FROM WalletTransaction t
    WHERE t.recipient.id = :userId
    AND t.status = 'SUCCESS'
    AND t.transactionType = 'MERCHANT_PAYMENT'
    AND t.createdAt >= :start
    AND t.createdAt < :end
    """)
    Page<WalletTransaction> getMerchantStatement(
            @Param("userId") Long userId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            Pageable pageable
    );


    @Query("""
    SELECT t
    FROM WalletTransaction t
    WHERE t.sender.id = :userId
       OR t.recipient.id = :userId
    """)
    Page<WalletTransaction> findUserTransactions(
            @Param("userId") Long userId,
            Pageable pageable
    );


    @Query("""
    SELECT t FROM WalletTransaction t
    WHERE t.recipient.id = :merchantUserId
    AND t.status = 'SUCCESS'
    AND t.transactionType = 'MERCHANT_PAYMENT'
    AND t.settlement IS NULL
    AND t.createdAt >= :start
    AND t.createdAt < :end
    """)
    List<WalletTransaction> findUnsettledMerchantPayments(
            @Param("merchantUserId") Long merchantUserId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );


    @Query("""
    SELECT COUNT(t)
    FROM WalletTransaction t
    WHERE t.sender.id = :userId
    AND t.status = 'SUCCESS'
    AND t.transactionType IN ('WALLET_TRANSFER', 'MERCHANT_PAYMENT')
    AND t.createdAt >= :startTime
    """)
    long countRecentOutgoingTransactions(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime
    );

}

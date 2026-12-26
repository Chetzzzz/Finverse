package com.Finverse.Payment.Repository;

import com.Finverse.Payment.Entity.WalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction,Long> {


    List<WalletTransaction> findBySenderId(Long senderId);

    List<WalletTransaction> findByRecipientId(Long recipientId);

}

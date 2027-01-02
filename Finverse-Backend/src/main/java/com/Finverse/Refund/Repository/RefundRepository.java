package com.Finverse.Refund.Repository;

import com.Finverse.Refund.Entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund,Long> {

    Optional<Refund> findByOriginalTransactionId (Long transactionId);

    boolean existsByOriginalTransactionId (Long transactionId);

}

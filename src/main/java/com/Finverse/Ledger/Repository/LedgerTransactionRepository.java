package com.Finverse.Ledger.Repository;

import com.Finverse.Ledger.Entity.LedgerTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LedgerTransactionRepository extends JpaRepository<LedgerTransaction,Long> {


    Optional<LedgerTransaction> findByReferenceNumber (String referenceNumber);
}

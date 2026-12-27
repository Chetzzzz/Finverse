package com.Finverse.Ledger.Repository;

import com.Finverse.Ledger.Entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry,Long> {

    List<LedgerEntry> findByLedgerTransactionId (Long ledgerTransactionId );

    List<LedgerEntry> findByLedgerAccountId (Long ledgerAccountId);
}

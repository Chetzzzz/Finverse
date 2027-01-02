package com.Finverse.Ledger.Repository;

import com.Finverse.Ledger.Entity.LedgerAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LedgerAccountRepository extends JpaRepository<LedgerAccount,Long> {

    Optional<LedgerAccount> findByWalletId (Long id);

    Optional<LedgerAccount> findByAccountNumber(String accountNumber);
}

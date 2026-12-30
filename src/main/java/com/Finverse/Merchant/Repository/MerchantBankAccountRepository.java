package com.Finverse.Merchant.Repository;

import com.Finverse.Merchant.Entity.MerchantBankAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MerchantBankAccountRepository extends JpaRepository<MerchantBankAccount,Long> {


    Optional<MerchantBankAccount> findByMerchantId(Long merchantId);

    boolean existsByAccountNumber(String accountNumber);
}

package com.Finverse.PaymentProvider.Repository;

import com.Finverse.Settlement.Entity.Settlement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SettlementRepository extends JpaRepository<Settlement,Long> {


    List<Settlement> findByStatus(String status);

    boolean existsByMerchant_IdAndPeriodStartAndPeriodEnd(
            Long merchantId,
            LocalDate periodStart,
            LocalDate periodEnd
    );

}

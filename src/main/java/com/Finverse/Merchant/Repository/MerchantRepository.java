package com.Finverse.Merchant.Repository;

import com.Finverse.Merchant.Entity.Merchant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MerchantRepository extends JpaRepository<Merchant,Long> {

    Optional<Merchant> findByUserId(Long id);

    boolean existsByBusinessEmail(String businessEmail);

    List<Merchant> findByStatus(String status);
}

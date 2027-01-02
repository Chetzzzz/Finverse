package com.Finverse.Admin.Service;

import com.Finverse.Admin.Dto.PendingMerchantResponse;
import com.Finverse.Exception.BusinessException;
import com.Finverse.Exception.ResourceNotFoundException;
import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Merchant.Repository.MerchantRepository;
import com.Finverse.User.Entity.User;
import com.Finverse.User.Enums.Role;
import com.Finverse.User.Repository.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AdminService {

    private final MerchantRepository merchantRepository;
    private final UserRepository userRepository;

    public AdminService(MerchantRepository merchantRepository, UserRepository userRepository) {
        this.merchantRepository = merchantRepository;
        this.userRepository=userRepository;
    }



    public List<PendingMerchantResponse> getPendingMerchants(){

        List<Merchant> merchants = merchantRepository.findByStatus("PENDING");

        List<PendingMerchantResponse> responses = new ArrayList<>();

        for (Merchant merchant : merchants){
            PendingMerchantResponse response = new PendingMerchantResponse(

                    merchant.getId(),
                    merchant.getBusinessName(),
                    merchant.getBusinessEmail(),
                    merchant.getBusinessType(),
                    merchant.getStatus(),
                    merchant.getCreatedAt()

            );
            responses.add(response);
        }
        return responses;
    }



    @Caching(evict = {
            @CacheEvict(value = "activeMerchants", allEntries = true),
            @CacheEvict(value = "merchantDetails", key = "#id")
    })
    @Transactional
    public void approveMerchant(Long id){

        Merchant merchant = merchantRepository.findById(id)
                .orElseThrow(()->new ResourceNotFoundException("Merchant not found"));

        if (!"PENDING".equals(merchant.getStatus())) {
            throw new BusinessException("Merchant is not pending approval");
        }

        merchant.setStatus("ACTIVE");

        User user = merchant.getUser();
        user.setRole(Role.MERCHANT);

        merchantRepository.save(merchant);
        userRepository.save(user);

    }



    @Caching(evict = {
            @CacheEvict(value = "activeMerchants", allEntries = true),
            @CacheEvict(value = "merchantDetails", key = "#id")
    })
    @Transactional
    public void rejectMerchant(Long id){

        Merchant merchant = merchantRepository.findById(id)
                .orElseThrow(()->new ResourceNotFoundException("Merchant not found"));

        if (!"PENDING".equals(merchant.getStatus())) {
            throw new BusinessException("Merchant is not pending approval");
        }

        merchant.setStatus("REJECTED");

        merchantRepository.save(merchant);

    }

}

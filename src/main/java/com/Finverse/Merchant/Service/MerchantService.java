package com.Finverse.Merchant.Service;

import com.Finverse.Merchant.Dto.MerchantProfileResponse;
import com.Finverse.Merchant.Dto.MerchantRegistrationRequest;
import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Merchant.Repository.MerchantRepository;
import com.Finverse.User.Entity.User;
import com.Finverse.User.Repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MerchantService {

    private final MerchantRepository merchantRepository;



    public MerchantService(MerchantRepository merchantRepository) {
        this.merchantRepository = merchantRepository;

    }



    @Transactional
    public Merchant registerMerchant(MerchantRegistrationRequest merchantRegistrationRequest){

        User user = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();


        if (merchantRepository.findByUserId(user.getId()).isPresent()){
            throw new RuntimeException("Merchant profile already exists");
        }

        if (merchantRepository.existsByBusinessEmail(merchantRegistrationRequest.getBusinessEmail())){
            throw new RuntimeException("Business email already registered");
        }

        Merchant merchant = new Merchant();

        merchant.setBusinessName(merchantRegistrationRequest.getBusinessName());
        merchant.setBusinessEmail(merchantRegistrationRequest.getBusinessEmail());
        merchant.setBusinessType(merchantRegistrationRequest.getBusinessType());

        merchant.setUser(user);

        return merchantRepository.save(merchant);

    }


    public MerchantProfileResponse getMyProfile (){

        User user = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();

        Merchant merchant = merchantRepository.findByUserId(user.getId())
                .orElseThrow(()->new RuntimeException("Merchant profile not found"));


        return  new MerchantProfileResponse(

                merchant.getId(),
                merchant.getBusinessName(),
                merchant.getBusinessEmail(),
                merchant.getBusinessType(),
                merchant.getStatus(),
                merchant.getCreatedAt()
        );

    }
}

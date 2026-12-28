package com.Finverse.Merchant.Service;

import com.Finverse.Exception.BusinessException;
import com.Finverse.Exception.EmailAlreadyExistsException;
import com.Finverse.Exception.ResourceNotFoundException;
import com.Finverse.Merchant.Dto.MerchantListResponse;
import com.Finverse.Merchant.Dto.MerchantProfileResponse;
import com.Finverse.Merchant.Dto.MerchantPublicProfileResponse;
import com.Finverse.Merchant.Dto.MerchantRegistrationRequest;
import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Merchant.Repository.MerchantRepository;
import com.Finverse.User.Entity.User;
import com.Finverse.User.Repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;

import java.util.ArrayList;
import java.util.List;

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
            throw new BusinessException("Merchant profile already exists");
        }

        if (merchantRepository.existsByBusinessEmail(merchantRegistrationRequest.getBusinessEmail())){
            throw new EmailAlreadyExistsException("Business email already registered");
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
                .orElseThrow(()->new ResourceNotFoundException("Merchant profile not found"));


        return  new MerchantProfileResponse(

                merchant.getId(),
                merchant.getBusinessName(),
                merchant.getBusinessEmail(),
                merchant.getBusinessType(),
                merchant.getStatus(),
                merchant.getCreatedAt()
        );

    }



    @Cacheable(value = "activeMerchants")
    public List<MerchantListResponse> getActiveMerchants (){

        List<Merchant> merchants = merchantRepository.findByStatus("ACTIVE");

        List<MerchantListResponse> response = new ArrayList<>();

        for (Merchant merchant : merchants){

            MerchantListResponse merchantResponse  = new MerchantListResponse(

                    merchant.getId(),
                    merchant.getBusinessName(),
                    merchant.getBusinessEmail(),
                    merchant.getBusinessType()
            );

            response.add(merchantResponse);
        }
        return response;

    }




    @Cacheable(value = "merchantDetails", key = "#id")
      public MerchantPublicProfileResponse getMerchantById (Long id){

            Merchant merchant = merchantRepository.findById(id)
                    .orElseThrow(()-> new ResourceNotFoundException("Merchant not found"));

        if (!"ACTIVE".equals(merchant.getStatus())) {
            throw new BusinessException("Merchant is not active");
        }

        return new MerchantPublicProfileResponse(
                merchant.getId(),
                merchant.getBusinessName(),
                merchant.getBusinessEmail(),
                merchant.getBusinessType()
        );

    }


}

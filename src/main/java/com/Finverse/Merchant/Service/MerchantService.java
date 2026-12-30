package com.Finverse.Merchant.Service;

import com.Finverse.Exception.BusinessException;
import com.Finverse.Exception.EmailAlreadyExistsException;
import com.Finverse.Exception.ResourceNotFoundException;
import com.Finverse.Merchant.Dto.*;
import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Merchant.Repository.MerchantRepository;
import com.Finverse.Payment.Entity.WalletTransaction;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import com.Finverse.User.Entity.User;
import com.Finverse.User.Repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import com.Finverse.Merchant.Entity.MerchantBankAccount;
import com.Finverse.Merchant.Repository.MerchantBankAccountRepository;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class MerchantService {

    private final MerchantRepository merchantRepository;

    private final WalletTransactionRepository walletTransactionRepository;

    private final MerchantBankAccountRepository merchantBankAccountRepository;
    private final SecureRandom secureRandom = new SecureRandom();


    public MerchantService(MerchantRepository merchantRepository, WalletTransactionRepository walletTransactionRepository,
                           MerchantBankAccountRepository merchantBankAccountRepository) {
        this.merchantRepository = merchantRepository;
        this.walletTransactionRepository=walletTransactionRepository;
        this.merchantBankAccountRepository=merchantBankAccountRepository;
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

        Merchant savedMerchant = merchantRepository.save(merchant);

        createBankAccount(savedMerchant);

        return savedMerchant;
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




    public Page<MerchantStatementResponse> getMerchantStatement (LocalDate startDate, LocalDate endDate, Pageable pageable){


        User user = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();


        Merchant merchant = merchantRepository.findByUserId(user.getId())
                .orElseThrow(()-> new ResourceNotFoundException("Merchant profile not found"));

        LocalDateTime start = startDate.atStartOfDay();

        LocalDateTime end = endDate.plusDays(1).atStartOfDay();

        Page<WalletTransaction> transactionPage = walletTransactionRepository.getMerchantStatement(

                user.getId(),
                start,
                end,
                pageable

        );


        List<MerchantStatementResponse> response = new ArrayList<>();

        for (WalletTransaction transaction : transactionPage.getContent()){

            MerchantStatementResponse statement = new MerchantStatementResponse(

                    transaction.getReferenceNumber(),
                    transaction.getSender().getEmail(),
                    merchant.getBusinessName(),
                    transaction.getAmount(),
                    transaction.getCurrency(),
                    transaction.getStatus(),
                    transaction.getCreatedAt()

            );

            response.add(statement);

        }

        return new PageImpl<>(

                response,
                pageable,
                transactionPage.getTotalElements()

        );

    }


    private void createBankAccount(Merchant merchant) {

        String accountNumber;

        do {
            accountNumber = String.valueOf(
                    secureRandom.nextLong(100000000000L, 1000000000000L)
            );
        } while (merchantBankAccountRepository.existsByAccountNumber(accountNumber));

        MerchantBankAccount bankAccount = new MerchantBankAccount();

        bankAccount.setMerchant(merchant);
        bankAccount.setAccountHolderName(merchant.getBusinessName());
        bankAccount.setBankName("Finverse Partner Bank");
        bankAccount.setAccountNumber(accountNumber);
        bankAccount.setIfscCode("FNVX0000001");

        merchantBankAccountRepository.save(bankAccount);
    }



}

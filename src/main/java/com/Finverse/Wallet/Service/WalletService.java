package com.Finverse.Wallet.Service;

import com.Finverse.User.Entity.User;
import com.Finverse.Wallet.Dto.WalletBalanceResponse;
import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Repository.WalletRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class WalletService {

    private final WalletRepository walletRepository;

    public WalletService(WalletRepository walletRepository){
        this.walletRepository=walletRepository;
    }


    public Wallet getMyWallet(){

        User user = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();

        return walletRepository.findByUserId(user.getId())
                .orElseThrow(()->new RuntimeException("Wallet not found"));
    }

        public BigDecimal getMyBalance(){

            Wallet wallet = getMyWallet();
            return wallet.getBalance();

        }



}

package com.Finverse.Wallet.Controller;

import com.Finverse.Wallet.Dto.WalletBalanceResponse;
import com.Finverse.Wallet.Dto.WalletResponse;
import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Service.WalletService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/wallet")
public class WalletController {


    private final WalletService walletService;

    public WalletController(WalletService walletService){
        this.walletService=walletService;
    }


    @GetMapping("/me")
    public ResponseEntity<WalletResponse> getMyWallet(){

        Wallet wallet = walletService.getMyWallet();

       WalletResponse response = new WalletResponse(

               wallet.getId(),
               wallet.getBalance(),
               wallet.getCurrency(),
               wallet.getStatus(),
               wallet.getCreatedAt()
       );

       return ResponseEntity.ok(response);
    }

    @GetMapping("/balance")
    public ResponseEntity<WalletBalanceResponse> getMyBalance(){

       BigDecimal response =  walletService.getMyBalance();

       WalletBalanceResponse walletBalanceResponse = new WalletBalanceResponse(response);

       return ResponseEntity.ok(walletBalanceResponse);

    }


}

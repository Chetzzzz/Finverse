package com.Finverse.Wallet.Controller;

import com.Finverse.Payment.Dto.TransactionHistoryResponse;
import com.Finverse.Wallet.Dto.*;
import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Service.WalletService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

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


    @PostMapping("/transfer")
    public ResponseEntity<WalletTransferResponse> transferMoney (@Valid @RequestBody WalletTransferRequest request){


        return ResponseEntity.ok(walletService.transferMoney(request));

    }



    @GetMapping("/transactions")
    public ResponseEntity<Page<TransactionHistoryResponse>> getMyTransactionHistory (@ParameterObject Pageable pageable){

        return ResponseEntity.ok(walletService.getMyTransactionHistory(pageable));

    }



    @PostMapping("/top-up")
   public ResponseEntity<WalletTopUpResponse> topUpWallet (@Valid @RequestBody WalletTopUpRequest request){

        return ResponseEntity.ok(walletService.topUpWallet(request));

    }

}

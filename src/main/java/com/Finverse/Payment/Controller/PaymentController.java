package com.Finverse.Payment.Controller;

import com.Finverse.Merchant.Dto.MerchantPaymentRequest;
import com.Finverse.Merchant.Dto.MerchantPaymentResponse;
import com.Finverse.Wallet.Service.WalletService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {


    private final WalletService walletService;


    public PaymentController(WalletService walletService) {
        this.walletService = walletService;
    }


    @PostMapping("/merchant")
    public ResponseEntity<MerchantPaymentResponse> payMerchant(@Valid @RequestBody MerchantPaymentRequest request,
                                             @RequestHeader(name = "Idempotency-Key",required = false) String idempotencyKey ) {


        return ResponseEntity.ok(walletService.payMerchant(request,idempotencyKey));

    }

}

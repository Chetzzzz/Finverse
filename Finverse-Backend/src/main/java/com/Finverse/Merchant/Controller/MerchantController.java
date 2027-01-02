package com.Finverse.Merchant.Controller;

import com.Finverse.Merchant.Dto.*;
import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Merchant.Service.MerchantService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

import java.util.List;

@RestController
@RequestMapping("/api/v1/merchants")
public class MerchantController {

    private final MerchantService merchantService;

    public MerchantController(MerchantService merchantService) {
        this.merchantService = merchantService;
    }


    @PostMapping("/register")
    public ResponseEntity<MerchantRegistrationResponse> register(@Valid @RequestBody MerchantRegistrationRequest request) {

        Merchant response = merchantService.registerMerchant(request);

        MerchantRegistrationResponse registrationResponse = new MerchantRegistrationResponse(
                "Merchant registration submitted successfully",
                response.getBusinessName(),
                response.getBusinessEmail(),
                response.getStatus()
        );


        return ResponseEntity.status(HttpStatus.CREATED).body(registrationResponse);
    }


    @GetMapping("/me")
    public ResponseEntity<MerchantProfileResponse> getMyProfile() {

        return ResponseEntity.ok(merchantService.getMyProfile());


    }


    @GetMapping
    public ResponseEntity<List<MerchantListResponse>> getActiveMerchants() {

        return ResponseEntity.ok(merchantService.getActiveMerchants());
    }


    @GetMapping("/{id}")
    public ResponseEntity<MerchantPublicProfileResponse> getMerchantById(@PathVariable Long id) {

        return ResponseEntity.ok(merchantService.getMerchantById(id));
    }




    @GetMapping("/me/statement")
    public ResponseEntity<Page<MerchantStatementResponse>> getMerchantStatement(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate, @ParameterObject Pageable pageable) {


        return ResponseEntity.ok(merchantService.getMerchantStatement(startDate,endDate,pageable));


    }




    }
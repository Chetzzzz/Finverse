package com.Finverse.Refund.Controller;

import com.Finverse.Refund.Dto.RefundRequest;
import com.Finverse.Refund.Dto.RefundResponse;
import com.Finverse.Refund.Service.RefundService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/refunds")
public class RefundController {


        private final RefundService refundService;


    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }



    @PostMapping
    public ResponseEntity<RefundResponse> processRefund (@Valid @RequestBody RefundRequest request){

        RefundResponse response = refundService.processRefund(request);

        return ResponseEntity.ok(response);

    }



}

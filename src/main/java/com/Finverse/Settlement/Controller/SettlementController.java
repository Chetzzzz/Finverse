package com.Finverse.Settlement.Controller;


import com.Finverse.Settlement.Dto.SettlementResponse;
import com.Finverse.Settlement.Entity.Settlement;
import com.Finverse.Settlement.Service.SettlementService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/settlements")
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @PostMapping("/merchant/{merchantId}")
    public ResponseEntity<SettlementResponse> processSettlement(
            @PathVariable Long merchantId, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {


        Settlement settlement = settlementService.processSettlement(
                merchantId, startDate, endDate);

        SettlementResponse response = new SettlementResponse(
                settlement.getId(),
                settlement.getReferenceNumber(),
                settlement.getAmount(),
                settlement.getStatus(),
                settlement.getPeriodStart(),
                settlement.getPeriodEnd(),
                settlement.getPayoutReference(),
                settlement.getProcessedAt()
        );


        return ResponseEntity.ok(response);

    }

    @GetMapping("/{id}")
    public ResponseEntity<SettlementResponse> getSettlement(@PathVariable Long id) {

        Settlement settlement = settlementService.getSettlementById(id);

        SettlementResponse response = new SettlementResponse(
                settlement.getId(),
                settlement.getReferenceNumber(),
                settlement.getAmount(),
                settlement.getStatus(),
                settlement.getPeriodStart(),
                settlement.getPeriodEnd(),
                settlement.getPayoutReference(),
                settlement.getProcessedAt()
        );

        return ResponseEntity.ok(response);
    }


}
package com.Finverse.Ledger.Controller;


import com.Finverse.Ledger.Dto.ReconciliationResponse;
import com.Finverse.Ledger.Service.LedgerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/reconciliation")
public class ReconciliationController {


    private final LedgerService ledgerService;


    public ReconciliationController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }



@GetMapping
    public ResponseEntity<ReconciliationResponse> reconcileTransactions(){

        return ResponseEntity.ok(ledgerService.reconcileTransactions());

    }


}

package com.Finverse.Admin.Controller;

import com.Finverse.Admin.Dto.PendingMerchantResponse;
import com.Finverse.Admin.Service.AdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

        private final AdminService adminService;


    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }



    @GetMapping("/merchants/pending")
    public ResponseEntity<List<PendingMerchantResponse>> getPendingMerchants(){

        return ResponseEntity.ok(adminService.getPendingMerchants());
    }

    @PutMapping("/merchants/{id}/approve")
    public ResponseEntity<String> approveMerchant (@PathVariable Long id){

        adminService.approveMerchant(id);

        return ResponseEntity.ok("Merchant approved successfully");
    }


    @PutMapping("/merchants/{id}/reject")
    public ResponseEntity<String> rejectMerchant (@PathVariable Long id){

        adminService.rejectMerchant(id);

        return ResponseEntity.ok("Merchant rejected successfully");
    }


}

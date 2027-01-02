package com.Finverse.Refund.Service;

import com.Finverse.Exception.BusinessException;
import com.Finverse.Exception.ResourceNotFoundException;
import com.Finverse.Ledger.Service.LedgerService;
import com.Finverse.Payment.Entity.WalletTransaction;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import com.Finverse.Refund.Dto.RefundRequest;
import com.Finverse.Refund.Dto.RefundResponse;
import com.Finverse.Refund.Entity.Refund;
import com.Finverse.Refund.Repository.RefundRepository;
import com.Finverse.User.Entity.User;
import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Repository.WalletRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RefundService {


    private final RefundRepository refundRepository;
    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final LedgerService ledgerService;


    public RefundService(LedgerService ledgerService, RefundRepository refundRepository, WalletRepository walletRepository,
                         WalletTransactionRepository walletTransactionRepository) {

        this.ledgerService = ledgerService;
        this.refundRepository = refundRepository;
        this.walletRepository = walletRepository;
        this.walletTransactionRepository = walletTransactionRepository;
    }



    @Transactional
    public RefundResponse processRefund (RefundRequest request){


        User merchantUser  = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();


        WalletTransaction originalTransaction = walletTransactionRepository
                .findByReferenceNumber(request.getReferenceNumber())
                .orElseThrow(()-> new ResourceNotFoundException("Transaction not found"));


        if (! "MERCHANT_PAYMENT".equals(originalTransaction.getTransactionType())){
            throw new BusinessException("Only merchant payments can be refunded");
        }

        if (! "SUCCESS".equals(originalTransaction.getStatus())){
            throw new BusinessException("Only successful payments can be refunded");
        }


        if (! merchantUser.getId().equals(originalTransaction.getRecipient().getId())) {
            throw new BusinessException("You cannot refund another merchant's payment");
        }


        if (refundRepository.existsByOriginalTransactionId(originalTransaction.getId())) {
            throw new BusinessException("This payment has already been refunded");
        }


        User customer = originalTransaction.getSender();


        Wallet merchantWallet;
        Wallet customerWallet;

        if (merchantUser.getId().compareTo(customer.getId()) < 0) {

            merchantWallet = walletRepository.findByUserIdForUpdate(merchantUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Merchant wallet not found"));

            customerWallet = walletRepository.findByUserIdForUpdate(customer.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer wallet not found"));

        } else {

            customerWallet = walletRepository.findByUserIdForUpdate(customer.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer wallet not found"));

            merchantWallet = walletRepository.findByUserIdForUpdate(merchantUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Merchant wallet not found"));
        }

        if (refundRepository.existsByOriginalTransactionId(originalTransaction.getId())) {
            throw new BusinessException("This payment has already been refunded");
        }

        if (!"ACTIVE".equals(merchantWallet.getStatus()) ||
                !"ACTIVE".equals(customerWallet.getStatus())) {
            throw new BusinessException("One or both wallets are inactive");
        }

        if (merchantWallet.getBalance().compareTo(originalTransaction.getAmount()) < 0) {
            throw new BusinessException("Merchant has insufficient balance for refund");
        }


        merchantWallet.setBalance(
                merchantWallet.getBalance().subtract(originalTransaction.getAmount())
        );

        customerWallet.setBalance(
                customerWallet.getBalance().add(originalTransaction.getAmount())
        );


        walletRepository.save(merchantWallet);
        walletRepository.save(customerWallet);


        WalletTransaction refundTransaction = new WalletTransaction();

        refundTransaction.setReferenceNumber("TXN-" + UUID.randomUUID());
        refundTransaction.setSender(merchantUser);
        refundTransaction.setRecipient(customer);
        refundTransaction.setAmount(originalTransaction.getAmount());
        refundTransaction.setCurrency(originalTransaction.getCurrency());
        refundTransaction.setStatus("SUCCESS");
        refundTransaction.setTransactionType("REFUND");


        WalletTransaction savedRefund = walletTransactionRepository.save(refundTransaction);


        ledgerService.recordWalletTransfer(savedRefund,merchantWallet,customerWallet);


        Refund refund = new Refund();


        refund.setOriginalTransaction(originalTransaction);

        refund.setRefundTransaction(savedRefund);


        refundRepository.save(refund);


        return new RefundResponse(

                "Refund successful",
                originalTransaction.getReferenceNumber(),
                savedRefund.getReferenceNumber(),
                customer.getEmail(),
                savedRefund.getAmount(),
                "SUCCESS",
                savedRefund.getCreatedAt()

        );

    }



}

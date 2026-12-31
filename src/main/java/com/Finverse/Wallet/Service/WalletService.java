package com.Finverse.Wallet.Service;

import com.Finverse.Audit.Service.AuditLogService;
import com.Finverse.Config.WalletLimitConfig;
import com.Finverse.Exception.BusinessException;
import com.Finverse.Exception.ResourceNotFoundException;
import com.Finverse.Fraud.Service.FraudDetectionService;
import com.Finverse.Ledger.Service.LedgerService;
import com.Finverse.Merchant.Dto.MerchantPaymentRequest;
import com.Finverse.Merchant.Dto.MerchantPaymentResponse;
import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Merchant.Repository.MerchantRepository;
import com.Finverse.Payment.Dto.TransactionHistoryResponse;
import com.Finverse.Payment.Entity.WalletTransaction;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import com.Finverse.PaymentProvider.Service.MockPaymentProviderService;
import com.Finverse.User.Entity.User;
import com.Finverse.User.Repository.UserRepository;
import com.Finverse.Wallet.Dto.*;
import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Repository.WalletRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final MerchantRepository merchantRepository;
    private final LedgerService ledgerService;
    private final WalletLimitConfig walletLimitConfig;
    private final AuditLogService auditLogService;
    private final MockPaymentProviderService mockPaymentProviderService;
    private final FraudDetectionService fraudDetectionService;

    public WalletService(WalletRepository walletRepository, UserRepository userRepository,
                         WalletTransactionRepository walletTransactionRepository, MerchantRepository merchantRepository,
                         LedgerService ledgerService, WalletLimitConfig walletLimitConfig, AuditLogService auditLogService,
                         MockPaymentProviderService mockPaymentProviderService, FraudDetectionService fraudDetectionService){


        this.walletRepository=walletRepository;
        this.userRepository=userRepository;
        this.walletTransactionRepository=walletTransactionRepository;
        this.merchantRepository=merchantRepository;
        this.ledgerService=ledgerService;
        this.walletLimitConfig=walletLimitConfig;
        this.auditLogService=auditLogService;
        this.mockPaymentProviderService=mockPaymentProviderService;
        this.fraudDetectionService=fraudDetectionService;
    }


    public Wallet getMyWallet(){

        User user = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();

        return walletRepository.findByUserId(user.getId())
                .orElseThrow(()->new ResourceNotFoundException("Wallet not found"));
    }

        public BigDecimal getMyBalance(){

            Wallet wallet = getMyWallet();
            return wallet.getBalance();

        }



        @Transactional
        public WalletTransferResponse transferMoney (WalletTransferRequest request){


            if (request.getAmount() == null ||
                    request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

                throw new BusinessException("Transfer amount must be greater than zero");
            }

            validatePerTransactionLimit(request.getAmount());

        User sender = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();

        User recipient = userRepository.findByEmail(request.getRecipientEmail())
                .orElseThrow(()->new ResourceNotFoundException("Recipient not found"));


        if (sender.getId().equals(recipient.getId())){
            throw new BusinessException("Cannot transfer money to yourself");
        }

            Wallet senderWallet;
            Wallet recipientWallet;

            if (sender.getId().compareTo(recipient.getId()) < 0) {

                senderWallet = walletRepository.findByUserIdForUpdate(sender.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Sender wallet not found"));

                recipientWallet = walletRepository.findByUserIdForUpdate(recipient.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Recipient wallet not found"));

            } else {

                recipientWallet = walletRepository.findByUserIdForUpdate(recipient.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Recipient wallet not found"));

                senderWallet = walletRepository.findByUserIdForUpdate(sender.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Sender wallet not found"));
            }

            if (!"ACTIVE".equals(senderWallet.getStatus()) ||
                    !"ACTIVE".equals(recipientWallet.getStatus())) {

                throw new BusinessException("One or both wallets are inactive");
            }

            validateMaximumWalletBalance(recipientWallet, request.getAmount());

            validateDailyOutgoingLimit(sender.getId(), request.getAmount());


            fraudDetectionService.checkRapidTransactions(sender.getId());
            fraudDetectionService.checkRepeatedInsufficientBalanceAttempts(sender.getId());
            fraudDetectionService.checkUnusualTransactionFrequency(sender.getId());



            if (senderWallet.getBalance().compareTo(request.getAmount()) < 0) {

                fraudDetectionService.recordInsufficientBalanceAttempt(sender.getId());

                throw new BusinessException("Insufficient wallet balance");
            }


        if (! senderWallet.getCurrency().equals(recipientWallet.getCurrency())){
            throw new BusinessException("Currency mismatch");
        }


        senderWallet.setBalance(senderWallet.getBalance().subtract(request.getAmount()));

        recipientWallet.setBalance(recipientWallet.getBalance().add(request.getAmount()));


        walletRepository.save(senderWallet);
        walletRepository.save(recipientWallet);


            WalletTransaction walletTransaction = new WalletTransaction();

            walletTransaction.setReferenceNumber("TXN-" + UUID.randomUUID());
            walletTransaction.setSender(sender);
            walletTransaction.setRecipient(recipient);
            walletTransaction.setAmount(request.getAmount());
            walletTransaction.setCurrency(senderWallet.getCurrency());
            walletTransaction.setStatus("SUCCESS");
            walletTransaction.setTransactionType("WALLET_TRANSFER");


            WalletTransaction savedTransaction = walletTransactionRepository.save(walletTransaction);

            ledgerService.recordWalletTransfer(savedTransaction,senderWallet,recipientWallet);

            auditLogService.logAction(
                    sender.getId(),
                    "WALLET_TRANSFER",
                    "Wallet Transfer Successful",
                    savedTransaction.getReferenceNumber()
            );

        return new WalletTransferResponse(

                "Transfer successful",
                sender.getEmail(),
                recipient.getEmail(),
                request.getAmount(),
                senderWallet.getBalance()
        );


        }



        public Page<TransactionHistoryResponse> getMyTransactionHistory (Pageable pageable){

        User user = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();



            Page<WalletTransaction> transactionPage =
                    walletTransactionRepository.findUserTransactions(user.getId(),pageable);


            List<TransactionHistoryResponse> responses = new ArrayList<>();

        for (WalletTransaction transaction : transactionPage.getContent()){

            boolean isSent = transaction.getSender() != null &&
                    transaction.getSender().getId().equals(user.getId());

            String otherParty;

            if (isSent){

                otherParty = transaction.getRecipient().getEmail();

                if ("MERCHANT_PAYMENT".equals(transaction.getTransactionType())) {

                    Optional<Merchant> merchant = merchantRepository.findByUserId(
                            transaction.getRecipient().getId()
                    );



                    if (merchant.isPresent()) {
                        otherParty = merchant.get().getBusinessEmail();
                    }
            }

            }

            else {

                if ("WALLET_TOP_UP".equals(transaction.getTransactionType())) {
                    otherParty = "Finverse Platform";
                } else {
                    otherParty = transaction.getSender().getEmail();
                }

            }


            TransactionHistoryResponse response = new TransactionHistoryResponse(

                    transaction.getReferenceNumber(),
                    isSent ? "SENT" : "RECEIVED",
                    otherParty,
                    transaction.getAmount(),
                    transaction.getCurrency(),
                    transaction.getStatus(),
                    transaction.getCreatedAt()

            );

            responses.add(response);

        }

        return new PageImpl<>(

                responses,
                pageable,
                transactionPage.getTotalElements()
        );


    }





@Transactional
        public WalletTopUpResponse topUpWallet (WalletTopUpRequest request){


            if (request.getAmount() == null ||
                    request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

                throw new BusinessException("Top-up amount must be greater than zero");
            }

    validatePerTransactionLimit(request.getAmount());

            User user = (User) SecurityContextHolder
                    .getContext()
                    .getAuthentication()
                    .getPrincipal();


            // Lock customer's wallet
            Wallet wallet = walletRepository.findByUserIdForUpdate(user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

            if (!"ACTIVE".equals(wallet.getStatus())) {
                throw new BusinessException("Wallet is inactive");
            }


    validateDailyTopUpLimit(user.getId(), request.getAmount());
    validateMaximumWalletBalance(wallet, request.getAmount());


    String providerReference =
            mockPaymentProviderService.processPayment(request.getAmount());

    if (providerReference == null) {
        throw new BusinessException("Payment provider rejected the payment");
    }


            wallet.setBalance(wallet.getBalance().add(request.getAmount()));

            walletRepository.save(wallet);


            // Create top-up transaction
            WalletTransaction transaction = new WalletTransaction();

            transaction.setReferenceNumber("TXN-" + UUID.randomUUID());
            transaction.setSender(null);
            transaction.setRecipient(user);
            transaction.setAmount(request.getAmount());
            transaction.setCurrency(wallet.getCurrency());
            transaction.setStatus("SUCCESS");
            transaction.setTransactionType("WALLET_TOP_UP");
            transaction.setProviderReference(providerReference);
            transaction.setBalanceAfterTransaction(wallet.getBalance());



            WalletTransaction savedTransaction =
                    walletTransactionRepository.save(transaction);


            ledgerService.recordWalletTopUp(savedTransaction,wallet);


         auditLogService.logAction(
                 user.getId(),
                "WALLET_TOP_UP",
                "Wallet Top-Up Successful",
                 savedTransaction.getReferenceNumber()
    );


            return new WalletTopUpResponse(

                    "Wallet top-up successful",
                    savedTransaction.getReferenceNumber(),
                    request.getAmount(),
                    wallet.getBalance(),
                    "SUCCESS",
                    savedTransaction.getProviderReference()


            );


        }







    private MerchantPaymentResponse getExistingPaymentResponse(
            WalletTransaction transaction,
            User customer,
            Merchant merchant,
            BigDecimal amount) {

        if (!transaction.getSender().getId().equals(customer.getId()) ||
                !transaction.getRecipient().getId().equals(merchant.getUser().getId()) ||
                transaction.getAmount().compareTo(amount) != 0 ||
                !"MERCHANT_PAYMENT".equals(transaction.getTransactionType())) {

            throw new BusinessException(
                    "Idempotency key has already been used for a different payment"
            );
        }

        if (transaction.getBalanceAfterTransaction() == null) {
            throw new BusinessException("Original payment response is unavailable");
        }

        return new MerchantPaymentResponse(
                "Payment successful",
                transaction.getReferenceNumber(),
                customer.getEmail(),
                merchant.getBusinessName(),
                transaction.getAmount(),
                transaction.getBalanceAfterTransaction(),
                transaction.getStatus()
        );
    }






        @Transactional
        public MerchantPaymentResponse payMerchant (MerchantPaymentRequest request, String idempotencyKey){


            if (request.getAmount() == null ||
                    request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

                throw new BusinessException("Payment amount must be greater than zero");
            }

            validatePerTransactionLimit(request.getAmount());

            // Validate idempotency key
            if (idempotencyKey == null || idempotencyKey.isBlank()
                    || idempotencyKey.length() > 100) {

                throw new BusinessException("A valid Idempotency-Key is required");
            }

            idempotencyKey = idempotencyKey.trim();

        User customer =(User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();


            Merchant merchant = merchantRepository.findById(request.getMerchantId())
                    .orElseThrow(()->new ResourceNotFoundException("Merchant not found"));


            // First idempotency check
            Optional<WalletTransaction> existingTransaction =
                    walletTransactionRepository.findByIdempotencyKey(idempotencyKey);

            if (existingTransaction.isPresent()) {
                return getExistingPaymentResponse(
                        existingTransaction.get(), customer, merchant, request.getAmount()
                );
            }


            if (!"ACTIVE".equals(merchant.getStatus())) {
                 throw  new BusinessException("Merchant is not active");
            }

            if (customer.getId().equals(merchant.getUser().getId())){
                throw  new BusinessException("Cannot pay yourself");
            }


            Wallet customerWallet;
            Wallet merchantWallet;

            if (customer.getId().compareTo(merchant.getUser().getId()) < 0) {

                customerWallet = walletRepository.findByUserIdForUpdate(customer.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Customer wallet not found"));

                merchantWallet = walletRepository.findByUserIdForUpdate(merchant.getUser().getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Merchant wallet not found"));

            } else {

                merchantWallet = walletRepository.findByUserIdForUpdate(merchant.getUser().getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Merchant wallet not found"));

                customerWallet = walletRepository.findByUserIdForUpdate(customer.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Customer wallet not found"));
            }


            // Second idempotency check after acquiring locks
            existingTransaction =
                    walletTransactionRepository.findByIdempotencyKey(idempotencyKey);

            if (existingTransaction.isPresent()) {
                return getExistingPaymentResponse(
                        existingTransaction.get(), customer, merchant, request.getAmount()
                );
            }
            if (!"ACTIVE".equals(customerWallet.getStatus()) ||
                    !"ACTIVE".equals(merchantWallet.getStatus())) {

                throw new BusinessException("One or both wallets are inactive");
            }

            fraudDetectionService.checkRapidTransactions(customer.getId());

            fraudDetectionService.checkRepeatedInsufficientBalanceAttempts(customer.getId());

            fraudDetectionService.checkUnusualTransactionFrequency(customer.getId());

            validateMaximumWalletBalance(merchantWallet, request.getAmount());

            validateDailyOutgoingLimit(customer.getId(), request.getAmount());


            if (customerWallet.getBalance().compareTo(request.getAmount()) < 0) {

                fraudDetectionService.recordInsufficientBalanceAttempt(customer.getId());

                throw new BusinessException("Insufficient wallet balance");
            }

            if (! customerWallet.getCurrency().equals(merchantWallet.getCurrency())){
                throw new BusinessException("Currency mismatch");
            }


            customerWallet.setBalance(
                    customerWallet.getBalance().subtract(request.getAmount())
            );


            merchantWallet.setBalance(
                    merchantWallet.getBalance().add(request.getAmount())
            );



            walletRepository.save(customerWallet);
            walletRepository.save(merchantWallet);


            WalletTransaction transaction = new WalletTransaction();

            transaction.setReferenceNumber("TXN-" + UUID.randomUUID());
            transaction.setSender(customer);
            transaction.setRecipient(merchant.getUser());
            transaction.setAmount(request.getAmount());
            transaction.setCurrency(customerWallet.getCurrency());
            transaction.setStatus("SUCCESS");
            transaction.setTransactionType("MERCHANT_PAYMENT");



            // Store idempotency information
            transaction.setIdempotencyKey(idempotencyKey);
            transaction.setBalanceAfterTransaction(customerWallet.getBalance());


           WalletTransaction savedTransaction =  walletTransactionRepository.save(transaction);

           ledgerService.recordWalletTransfer(savedTransaction,customerWallet,merchantWallet);


            auditLogService.logAction(
                    customer.getId(),
                    "MERCHANT_PAYMENT",
                    "MERCHANT PAYMENT Successful",
                    savedTransaction.getReferenceNumber()
            );


            return new MerchantPaymentResponse(
                    "Payment successful",
                    transaction.getReferenceNumber(),
                    customer.getEmail(),
                    merchant.getBusinessName(),
                    request.getAmount(),
                    customerWallet.getBalance(),
                    "SUCCESS"

            );

        }



        private void validatePerTransactionLimit (BigDecimal amount){


        if (amount.compareTo(walletLimitConfig.getPerTransaction()) > 0){

            throw new BusinessException("Amount exceeds the Per-Transaction limit");
        }

        }


    private void validateDailyOutgoingLimit(Long userId, BigDecimal amount) {

        LocalDate today = LocalDate.now();

        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        BigDecimal totalOutgoing =
                walletTransactionRepository.getTotalDailyOutgoing(userId, start, end);

        BigDecimal newTotal = totalOutgoing.add(amount);

        if (newTotal.compareTo(walletLimitConfig.getDailyOutgoing()) > 0) {

            throw new BusinessException("Daily outgoing transaction limit exceeded");
        }
    }



    private void validateMaximumWalletBalance(Wallet wallet, BigDecimal amount) {

        BigDecimal newBalance = wallet.getBalance().add(amount);

        if (newBalance.compareTo(walletLimitConfig.getMaxBalance()) > 0) {

            throw new BusinessException("Maximum wallet balance limit exceeded");
        }
    }




    private void validateDailyTopUpLimit(Long userId, BigDecimal amount) {

        LocalDate today = LocalDate.now();

        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        BigDecimal totalTopUps =
                walletTransactionRepository.getTotalDailyTopUps(userId, start, end);

        BigDecimal newTotal = totalTopUps.add(amount);

        if (newTotal.compareTo(walletLimitConfig.getDailyTopUp()) > 0) {
            throw new BusinessException("Daily top-up limit exceeded");
        }
    }



}

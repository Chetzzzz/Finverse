package com.Finverse.Settlement.Service;


import com.Finverse.Exception.ResourceNotFoundException;
import com.Finverse.Ledger.Service.LedgerService;
import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Merchant.Entity.MerchantBankAccount;
import com.Finverse.Merchant.Repository.MerchantBankAccountRepository;
import com.Finverse.Merchant.Repository.MerchantRepository;
import com.Finverse.Payment.Entity.WalletTransaction;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import com.Finverse.PaymentProvider.Repository.SettlementRepository;
import com.Finverse.Settlement.Entity.Settlement;

import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final MerchantRepository merchantRepository;
    private final MerchantBankAccountRepository merchantBankAccountRepository;
    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final MockBankPayoutService mockBankPayoutService;
    private final LedgerService ledgerService;

    public SettlementService(
            SettlementRepository settlementRepository,
            MerchantRepository merchantRepository,
            MerchantBankAccountRepository merchantBankAccountRepository,
            WalletRepository walletRepository,
            WalletTransactionRepository walletTransactionRepository,
            MockBankPayoutService mockBankPayoutService,
            LedgerService ledgerService) {

        this.settlementRepository = settlementRepository;
        this.merchantRepository = merchantRepository;
        this.merchantBankAccountRepository = merchantBankAccountRepository;
        this.walletRepository = walletRepository;
        this.walletTransactionRepository = walletTransactionRepository;
        this.mockBankPayoutService = mockBankPayoutService;
        this.ledgerService = ledgerService;
    }

    @Transactional
    public Settlement processSettlement(
            Long merchantId,
            LocalDate startDate,
            LocalDate endDate) {

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() ->
                        new RuntimeException("Merchant not found"));

        if (startDate.isAfter(endDate)) {
            throw new RuntimeException("Invalid settlement date range");
        }

        if (settlementRepository.existsByMerchant_IdAndPeriodStartAndPeriodEnd(
                merchantId, startDate, endDate)) {

            throw new RuntimeException("Settlement already exists for this period");
        }

        MerchantBankAccount bankAccount =
                merchantBankAccountRepository.findByMerchantId(merchantId)
                        .orElseThrow(() ->
                                new RuntimeException("Merchant bank account not found"));

        Wallet merchantWallet = walletRepository
                .findByUserIdForUpdate(merchant.getUser().getId())
                .orElseThrow(() ->
                        new RuntimeException("Merchant wallet not found"));

        List<WalletTransaction> payments =
                walletTransactionRepository.findUnsettledMerchantPayments(
                        merchant.getUser().getId(),
                        startDate.atStartOfDay(),
                        endDate.plusDays(1).atStartOfDay()
                );

        if (payments.isEmpty()) {
            throw new RuntimeException("No eligible payments found for settlement");
        }

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (WalletTransaction payment : payments) {
            totalAmount = totalAmount.add(payment.getAmount());
        }

        Settlement settlement = new Settlement();

        settlement.setMerchant(merchant);
        settlement.setReferenceNumber("SET-" + UUID.randomUUID());
        settlement.setAmount(totalAmount);
        settlement.setPeriodStart(startDate);
        settlement.setPeriodEnd(endDate);
        settlement.setStatus("PENDING");

        settlementRepository.save(settlement);

        if (!"ACTIVE".equals(merchantWallet.getStatus())) {
            settlement.setStatus("FAILED");
            settlement.setFailureReason("Merchant wallet is not active");
            settlement.setProcessedAt(LocalDateTime.now());

            return settlementRepository.save(settlement);
        }

        if (merchantWallet.getBalance().compareTo(totalAmount) < 0) {
            settlement.setStatus("FAILED");
            settlement.setFailureReason("Insufficient merchant wallet balance");
            settlement.setProcessedAt(LocalDateTime.now());

            return settlementRepository.save(settlement);
        }

        String payoutReference = mockBankPayoutService.processPayout(
                totalAmount,
                bankAccount.getAccountNumber(),
                bankAccount.getIfscCode()
        );

        if (payoutReference == null) {
            settlement.setStatus("FAILED");
            settlement.setFailureReason("Bank payout failed");
            settlement.setProcessedAt(LocalDateTime.now());

            return settlementRepository.save(settlement);
        }

        // Deduct settlement amount from merchant wallet
        merchantWallet.setBalance(
                merchantWallet.getBalance().subtract(totalAmount)
        );

        walletRepository.save(merchantWallet);

        // Create one payout WalletTransaction
        WalletTransaction payoutTransaction = new WalletTransaction();

        payoutTransaction.setReferenceNumber("TXN-" + UUID.randomUUID());
        payoutTransaction.setSender(merchant.getUser());
        payoutTransaction.setRecipient(merchant.getUser());
        payoutTransaction.setAmount(totalAmount);
        payoutTransaction.setCurrency(merchantWallet.getCurrency());
        payoutTransaction.setStatus("SUCCESS");
        payoutTransaction.setTransactionType("MERCHANT_SETTLEMENT");
        payoutTransaction.setBalanceAfterTransaction(merchantWallet.getBalance());
        payoutTransaction.setSettlement(settlement);

        walletTransactionRepository.save(payoutTransaction);

        // Connect payout transaction to settlement
        settlement.setPayoutTransaction(payoutTransaction);
        settlement.setPayoutReference(payoutReference);
        settlement.setStatus("SUCCESS");
        settlement.setProcessedAt(LocalDateTime.now());

        settlementRepository.save(settlement);

        // Create exactly one LedgerTransaction and two LedgerEntries
        ledgerService.recordMerchantSettlement(
                payoutTransaction,
                merchantWallet
        );

        // Mark original merchant payments as settled
        for (WalletTransaction payment : payments) {
            payment.setSettlement(settlement);
        }

        walletTransactionRepository.saveAll(payments);

        return settlement;
    }


    public Settlement getSettlementById(Long id) {
        return settlementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Settlement not found"));
    }
}
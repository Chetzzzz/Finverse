package com.Finverse.Ledger.Service;

import com.Finverse.Audit.Service.AuditLogService;
import com.Finverse.Ledger.Dto.ReconciliationItemResponse;
import com.Finverse.Ledger.Dto.ReconciliationResponse;
import com.Finverse.Ledger.Entity.LedgerAccount;
import com.Finverse.Ledger.Entity.LedgerEntry;
import com.Finverse.Ledger.Entity.LedgerTransaction;
import com.Finverse.Ledger.Enums.LedgerAccountType;
import com.Finverse.Ledger.Enums.LedgerEntryType;
import com.Finverse.Ledger.Repository.LedgerAccountRepository;
import com.Finverse.Ledger.Repository.LedgerEntryRepository;
import com.Finverse.Ledger.Repository.LedgerTransactionRepository;
import com.Finverse.Payment.Entity.WalletTransaction;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import com.Finverse.User.Entity.User;
import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Repository.WalletRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class LedgerService implements CommandLineRunner {

    private final LedgerAccountRepository ledgerAccountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;
    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final AuditLogService auditLogService;


    public LedgerService(LedgerAccountRepository ledgerAccountRepository, LedgerEntryRepository ledgerEntryRepository,
                         LedgerTransactionRepository ledgerTransactionRepository, WalletRepository walletRepository,
                         WalletTransactionRepository walletTransactionRepository, AuditLogService auditLogService) {


        this.ledgerAccountRepository = ledgerAccountRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.ledgerTransactionRepository = ledgerTransactionRepository;
        this.walletRepository=walletRepository;
        this.walletTransactionRepository=walletTransactionRepository;
        this.auditLogService=auditLogService;
    }




    @Override
    public void run(String... args) {
        createLedgerAccountsForExistingWallets();
        createPlatformFundingAccount();
    }





    public void createWalletLedgerAccount(Wallet wallet){


        if (ledgerAccountRepository.findByWalletId(wallet.getId()).isPresent()){

            return;
        }

        LedgerAccount ledgerAccount = new LedgerAccount();

        ledgerAccount.setWallet(wallet);
        ledgerAccount.setAccountNumber("WAL-" + String.format("%06d", wallet.getId()));
        ledgerAccount.setAccountName("Wallet Liability - " + wallet.getId());
        ledgerAccount.setAccountType(LedgerAccountType.LIABILITY);
        ledgerAccount.setStatus("ACTIVE");


        ledgerAccountRepository.save(ledgerAccount);


    }




    public void createLedgerAccountsForExistingWallets (){

        List<Wallet> wallets = walletRepository.findAll();

        for (Wallet wallet : wallets){
            createWalletLedgerAccount(wallet);
        }

    }




    @Transactional
    public void recordWalletTransfer (WalletTransaction walletTransaction, Wallet senderWallet, Wallet recipientWallet) {


        LedgerAccount senderAccount = ledgerAccountRepository.findByWalletId(senderWallet.getId())
                .orElseThrow(() -> new RuntimeException("Sender ledger account not found"));

        LedgerAccount recipientAccount = ledgerAccountRepository.findByWalletId(recipientWallet.getId())
                .orElseThrow(() -> new RuntimeException("Recipient ledger account not found"));


        // Create Ledger Transaction
        LedgerTransaction ledgerTransaction = new LedgerTransaction();

        ledgerTransaction.setWalletTransaction(walletTransaction);
        ledgerTransaction.setReferenceNumber(walletTransaction.getReferenceNumber());
        ledgerTransaction.setTransactionType(walletTransaction.getTransactionType());
        ledgerTransaction.setStatus("POSTED");
        ledgerTransaction.setTotalAmount(walletTransaction.getAmount());


            ledgerTransactionRepository.save(ledgerTransaction);


        // Debit Sender
        LedgerEntry debitEntry = new LedgerEntry();

        debitEntry.setLedgerTransaction(ledgerTransaction);
        debitEntry.setLedgerAccount(senderAccount);
        debitEntry.setEntryType(LedgerEntryType.DEBIT);
        debitEntry.setAmount(walletTransaction.getAmount());
        debitEntry.setCurrency(walletTransaction.getCurrency());

        ledgerEntryRepository.save(debitEntry);


        // Credit Recipient
        LedgerEntry creditEntry = new LedgerEntry();

        creditEntry.setLedgerTransaction(ledgerTransaction);
        creditEntry.setLedgerAccount(recipientAccount);
        creditEntry.setEntryType(LedgerEntryType.CREDIT);
        creditEntry.setAmount(walletTransaction.getAmount());
        creditEntry.setCurrency(walletTransaction.getCurrency());

        ledgerEntryRepository.save(creditEntry);




    }



    @Transactional
    public void recordWalletTopUp(WalletTransaction walletTransaction, Wallet recipientWallet) {

        LedgerAccount platformAccount = ledgerAccountRepository
                .findByAccountNumber("PLATFORM-001")
                .orElseThrow(() -> new RuntimeException("Platform ledger account not found"));

        LedgerAccount recipientAccount = ledgerAccountRepository
                .findByWalletId(recipientWallet.getId())
                .orElseThrow(() -> new RuntimeException("Wallet ledger account not found"));

        // Create Ledger Transaction
        LedgerTransaction ledgerTransaction = new LedgerTransaction();

        ledgerTransaction.setWalletTransaction(walletTransaction);
        ledgerTransaction.setReferenceNumber(walletTransaction.getReferenceNumber());
        ledgerTransaction.setTransactionType(walletTransaction.getTransactionType());
        ledgerTransaction.setStatus("POSTED");
        ledgerTransaction.setTotalAmount(walletTransaction.getAmount());

        ledgerTransactionRepository.save(ledgerTransaction);

        // Debit Platform Account
        LedgerEntry debitEntry = new LedgerEntry();

        debitEntry.setLedgerTransaction(ledgerTransaction);
        debitEntry.setLedgerAccount(platformAccount);
        debitEntry.setEntryType(LedgerEntryType.DEBIT);
        debitEntry.setAmount(walletTransaction.getAmount());
        debitEntry.setCurrency(walletTransaction.getCurrency());

        ledgerEntryRepository.save(debitEntry);

        // Credit Customer Wallet Account
        LedgerEntry creditEntry = new LedgerEntry();

        creditEntry.setLedgerTransaction(ledgerTransaction);
        creditEntry.setLedgerAccount(recipientAccount);
        creditEntry.setEntryType(LedgerEntryType.CREDIT);
        creditEntry.setAmount(walletTransaction.getAmount());
        creditEntry.setCurrency(walletTransaction.getCurrency());

        ledgerEntryRepository.save(creditEntry);
    }





    public void createPlatformFundingAccount (){


        if (ledgerAccountRepository.findByAccountNumber("PLATFORM-001").isPresent()) {
            return;
        }


        LedgerAccount platformAccount  = new LedgerAccount();

        platformAccount.setAccountNumber("PLATFORM-001");
        platformAccount.setAccountName("Finverse Platform Funding");
        platformAccount.setAccountType(LedgerAccountType.ASSET);
        platformAccount.setStatus("ACTIVE");


        ledgerAccountRepository.save(platformAccount);

    }



    public ReconciliationResponse reconcileTransactions() {

        ReconciliationResponse response = new ReconciliationResponse();


        User admin = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();

        List<WalletTransaction> walletTransactions = walletTransactionRepository.findAll();

        int totalChecked = 0;
        int matched = 0;
        int mismatched = 0;
        int missingLedger = 0;



        List<ReconciliationItemResponse> results = new ArrayList<>();


        for (WalletTransaction walletTransaction : walletTransactions){


            if (!"SUCCESS".equals(walletTransaction.getStatus())) {
                continue;
            }

            totalChecked++;



            ReconciliationItemResponse item = new ReconciliationItemResponse();

            item.setReferenceNumber(walletTransaction.getReferenceNumber());
            item.setTransactionType(walletTransaction.getTransactionType());

            Optional<LedgerTransaction> ledgerTransactionOptional =
                    ledgerTransactionRepository.findByReferenceNumber(
                            walletTransaction.getReferenceNumber() );


            if (ledgerTransactionOptional.isEmpty()) {

                item.setResult("MISSING_LEDGER");
                item.setMessage("No corresponding ledger transaction found");

                missingLedger++;
                mismatched++;

                results.add(item);

                continue;
            }

            LedgerTransaction ledgerTransaction = ledgerTransactionOptional.get();

            List<String> issues = new ArrayList<>();

            if (!"POSTED".equals(ledgerTransaction.getStatus())) {
                issues.add("Ledger transaction is not POSTED");
            }

            if (ledgerTransaction.getTotalAmount().compareTo(walletTransaction.getAmount()) != 0) {
                issues.add("Ledger transaction amount does not match wallet transaction amount");
            }



            List<LedgerEntry> entries =
                    ledgerEntryRepository.findByLedgerTransactionId(ledgerTransaction.getId());

            int debitCount = 0;
            int creditCount = 0;

            LedgerEntry debitEntry = null;
            LedgerEntry creditEntry = null;

            for (LedgerEntry entry : entries) {

                if (entry.getEntryType() == LedgerEntryType.DEBIT) {
                    debitCount++;
                    debitEntry = entry;
                }

                if (entry.getEntryType() == LedgerEntryType.CREDIT) {
                    creditCount++;
                    creditEntry = entry;
                }
            }

            if (debitCount != 1) {
                issues.add("Ledger transaction must have exactly one DEBIT entry");
            }

            if (creditCount != 1) {
                issues.add("Ledger transaction must have exactly one CREDIT entry");
            }


            if (debitEntry != null && creditEntry != null) {

                if (debitEntry.getAmount().compareTo(creditEntry.getAmount()) != 0) {
                    issues.add("Debit and credit amounts do not match");
                }

                if (!debitEntry.getCurrency().equals(creditEntry.getCurrency())) {
                    issues.add("Debit and credit currencies do not match");
                }

                if (!debitEntry.getCurrency().equals(walletTransaction.getCurrency())) {
                    issues.add("Ledger currency does not match wallet transaction currency");
                }
            }

            if (issues.isEmpty()) {

                item.setResult("MATCHED");
                item.setMessage("Ledger entries are balanced");

                matched++;

            } else {

                item.setResult("MISMATCHED");
                item.setMessage(String.join(", ", issues));

                mismatched++;
            }

            results.add(item);


        }

        response.setTotalTransactionsChecked(totalChecked);
        response.setMatchedTransactions(matched);
        response.setMismatchedTransactions(mismatched);
        response.setMissingLedgerTransactions(missingLedger);
        response.setTransactionResults(results);



        auditLogService.logAction(
                admin.getId(),
                "TRANSACTION_RECONCILIATION",
                "Admin Performed Transaction Reconciliation",
                null
        );


        return response;

    }



    @Transactional
    public void recordMerchantSettlement(
            WalletTransaction walletTransaction,
            Wallet merchantWallet) {

        LedgerAccount merchantAccount = ledgerAccountRepository
                .findByWalletId(merchantWallet.getId())
                .orElseThrow(() ->
                        new RuntimeException("Merchant ledger account not found"));

        LedgerAccount platformAccount = ledgerAccountRepository
                .findByAccountNumber("PLATFORM-001")
                .orElseThrow(() ->
                        new RuntimeException("Platform ledger account not found"));

        // Create exactly ONE LedgerTransaction
        LedgerTransaction ledgerTransaction = new LedgerTransaction();

        ledgerTransaction.setWalletTransaction(walletTransaction);
        ledgerTransaction.setReferenceNumber(walletTransaction.getReferenceNumber());
        ledgerTransaction.setTransactionType(walletTransaction.getTransactionType());
        ledgerTransaction.setStatus("POSTED");
        ledgerTransaction.setTotalAmount(walletTransaction.getAmount());

        ledgerTransactionRepository.save(ledgerTransaction);

        // Debit Merchant Wallet Liability
        LedgerEntry debitEntry = new LedgerEntry();

        debitEntry.setLedgerTransaction(ledgerTransaction);
        debitEntry.setLedgerAccount(merchantAccount);
        debitEntry.setEntryType(LedgerEntryType.DEBIT);
        debitEntry.setAmount(walletTransaction.getAmount());
        debitEntry.setCurrency(walletTransaction.getCurrency());

        ledgerEntryRepository.save(debitEntry);

        // Credit Platform Funding Asset
        LedgerEntry creditEntry = new LedgerEntry();

        creditEntry.setLedgerTransaction(ledgerTransaction);
        creditEntry.setLedgerAccount(platformAccount);
        creditEntry.setEntryType(LedgerEntryType.CREDIT);
        creditEntry.setAmount(walletTransaction.getAmount());
        creditEntry.setCurrency(walletTransaction.getCurrency());

        ledgerEntryRepository.save(creditEntry);
    }


}

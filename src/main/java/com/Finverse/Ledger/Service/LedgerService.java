package com.Finverse.Ledger.Service;

import com.Finverse.Ledger.Entity.LedgerAccount;
import com.Finverse.Ledger.Entity.LedgerEntry;
import com.Finverse.Ledger.Entity.LedgerTransaction;
import com.Finverse.Ledger.Enums.LedgerAccountType;
import com.Finverse.Ledger.Enums.LedgerEntryType;
import com.Finverse.Ledger.Repository.LedgerAccountRepository;
import com.Finverse.Ledger.Repository.LedgerEntryRepository;
import com.Finverse.Ledger.Repository.LedgerTransactionRepository;
import com.Finverse.Payment.Entity.WalletTransaction;
import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Repository.WalletRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LedgerService implements CommandLineRunner {

    private final LedgerAccountRepository ledgerAccountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;
    private final WalletRepository walletRepository;


    public LedgerService(LedgerAccountRepository ledgerAccountRepository, LedgerEntryRepository ledgerEntryRepository,
                         LedgerTransactionRepository ledgerTransactionRepository, WalletRepository walletRepository) {

        this.ledgerAccountRepository = ledgerAccountRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.ledgerTransactionRepository = ledgerTransactionRepository;
        this.walletRepository=walletRepository;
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


}

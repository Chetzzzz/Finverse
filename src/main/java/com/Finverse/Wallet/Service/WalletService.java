package com.Finverse.Wallet.Service;

import com.Finverse.Merchant.Dto.MerchantPaymentRequest;
import com.Finverse.Merchant.Dto.MerchantPaymentResponse;
import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Merchant.Repository.MerchantRepository;
import com.Finverse.Payment.Dto.TransactionHistoryResponse;
import com.Finverse.Payment.Entity.WalletTransaction;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import com.Finverse.User.Entity.User;
import com.Finverse.User.Repository.UserRepository;
import com.Finverse.Wallet.Dto.WalletBalanceResponse;
import com.Finverse.Wallet.Dto.WalletTransferRequest;
import com.Finverse.Wallet.Dto.WalletTransferResponse;
import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Repository.WalletRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final MerchantRepository merchantRepository;


    public WalletService(WalletRepository walletRepository, UserRepository userRepository,
                         WalletTransactionRepository walletTransactionRepository, MerchantRepository merchantRepository){
        this.walletRepository=walletRepository;
        this.userRepository=userRepository;
        this.walletTransactionRepository=walletTransactionRepository;
        this.merchantRepository=merchantRepository;
    }


    public Wallet getMyWallet(){

        User user = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();

        return walletRepository.findByUserId(user.getId())
                .orElseThrow(()->new RuntimeException("Wallet not found"));
    }

        public BigDecimal getMyBalance(){

            Wallet wallet = getMyWallet();
            return wallet.getBalance();

        }



        @Transactional
        public WalletTransferResponse transferMoney (WalletTransferRequest request){


            if (request.getAmount() == null ||
                    request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

                throw new RuntimeException("Transfer amount must be greater than zero");
            }

        User sender = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();

        User recipient = userRepository.findByEmail(request.getRecipientEmail())
                .orElseThrow(()->new RuntimeException("Recipient not found"));


        if (sender.getId().equals(recipient.getId())){
            throw new RuntimeException("Cannot transfer money to yourself");
        }

        Wallet senderWallet = walletRepository.findByUserId(sender.getId())
                .orElseThrow(()-> new RuntimeException("Sender wallet not found"));

        Wallet recipientWallet = walletRepository.findByUserId(recipient.getId())
                .orElseThrow(()-> new RuntimeException("Recipient wallet not found"));

            if (!"ACTIVE".equals(senderWallet.getStatus()) ||
                    !"ACTIVE".equals(recipientWallet.getStatus())) {

                throw new RuntimeException("One or both wallets are inactive");
            }



        if (senderWallet.getBalance().compareTo(request.getAmount()) < 0){
            throw new RuntimeException("Insufficient wallet balance");
        }

        if (! senderWallet.getCurrency().equals(recipientWallet.getCurrency())){
            throw new RuntimeException("Currency mismatch");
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


            walletTransactionRepository.save(walletTransaction);


        return new WalletTransferResponse(

                "Transfer successful",
                sender.getEmail(),
                recipient.getEmail(),
                request.getAmount(),
                senderWallet.getBalance()
        );


        }



        public List<TransactionHistoryResponse> getMyTransactionHistory (){

        User user = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();


        List<WalletTransaction> sentTransactions =
                walletTransactionRepository.findBySenderId(user.getId());

        List<WalletTransaction> receivedTransactions =
                walletTransactionRepository.findByRecipientId(user.getId());


            List<TransactionHistoryResponse> responses = new ArrayList<>();

        for (WalletTransaction transaction : sentTransactions){

            String otherPartyEmail = transaction.getRecipient().getEmail();

            if ("MERCHANT_PAYMENT".equals(transaction.getTransactionType())) {

                Optional<Merchant> merchant = merchantRepository.findByUserId(
                        transaction.getRecipient().getId()
                );

                if (merchant.isPresent()) {
                    otherPartyEmail = merchant.get().getBusinessEmail();
                }
            }

            TransactionHistoryResponse response = new TransactionHistoryResponse(

                    transaction.getReferenceNumber(),
                    "SENT",
                    otherPartyEmail,
                    transaction.getAmount(),
                    transaction.getCurrency(),
                    transaction.getStatus(),
                    transaction.getCreatedAt()
            );

            responses.add(response);
        }

        for (WalletTransaction transaction : receivedTransactions){

            TransactionHistoryResponse response = new TransactionHistoryResponse(

                    transaction.getReferenceNumber(),
                    "RECEIVED",
                    transaction.getSender().getEmail(),
                    transaction.getAmount(),
                    transaction.getCurrency(),
                    transaction.getStatus(),
                    transaction.getCreatedAt()

            );

            responses.add(response);

        }

        responses.sort((first,second)->
                            second.getCreatedAt().compareTo(first.getCreatedAt()));


        return responses;
        }



        @Transactional
        public MerchantPaymentResponse payMerchant (MerchantPaymentRequest request){


            if (request.getAmount() == null ||
                    request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

                throw new RuntimeException("Payment amount must be greater than zero");
            }

        User customer =(User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();


            Merchant merchant = merchantRepository.findById(request.getMerchantId())
                    .orElseThrow(()->new RuntimeException("Merchant not found"));


            if (!"ACTIVE".equals(merchant.getStatus())) {
                 throw  new RuntimeException("Merchant is not active");
            }


            Wallet customerWallet = walletRepository.findByUserId(customer.getId())
                    .orElseThrow(()-> new RuntimeException("Customer wallet not found"));

            Wallet merchantWallet = walletRepository.findByUserId(merchant.getUser().getId())
                    .orElseThrow(()-> new RuntimeException("Merchant wallet not found"));

            if (!"ACTIVE".equals(customerWallet.getStatus()) ||
                    !"ACTIVE".equals(merchantWallet.getStatus())) {

                throw new RuntimeException("One or both wallets are inactive");
            }


            if (customer.getId().equals(merchant.getUser().getId())){
                throw  new RuntimeException("Cannot pay yourself");
            }

            if (customerWallet.getBalance().compareTo(request.getAmount()) < 0){
                throw new RuntimeException("Insufficient wallet balance");
            }

            if (! customerWallet.getCurrency().equals(merchantWallet.getCurrency())){
                throw new RuntimeException("Currency mismatch");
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


            walletTransactionRepository.save(transaction);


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


}

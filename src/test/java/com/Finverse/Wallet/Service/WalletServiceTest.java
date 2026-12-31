package com.Finverse.Wallet.Service;

import com.Finverse.Audit.Service.AuditLogService;
import com.Finverse.Config.WalletLimitConfig;
import com.Finverse.Exception.ResourceNotFoundException;
import com.Finverse.Fraud.Service.FraudDetectionService;
import com.Finverse.Ledger.Service.LedgerService;
import com.Finverse.Merchant.Repository.MerchantRepository;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import com.Finverse.PaymentProvider.Service.MockPaymentProviderService;
import com.Finverse.User.Repository.UserRepository;
import com.Finverse.Wallet.Dto.WalletTransferResponse;
import com.Finverse.Wallet.Repository.WalletRepository;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.Finverse.Merchant.Dto.MerchantPaymentRequest;
import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Payment.Dto.TransactionHistoryResponse;
import com.Finverse.Wallet.Dto.WalletTopUpRequest;

import java.time.LocalDateTime;
import java.util.List;

import com.Finverse.Exception.BusinessException;
import com.Finverse.User.Entity.User;
import com.Finverse.Wallet.Entity.Wallet;
import com.Finverse.Wallet.Dto.WalletTransferRequest;
import com.Finverse.Payment.Entity.WalletTransaction;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;



@ExtendWith(MockitoExtension.class)
public class WalletServiceTest {


    @Mock
    private WalletRepository walletRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletTransactionRepository walletTransactionRepository;

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private LedgerService ledgerService;

    @Mock
    private WalletLimitConfig walletLimitConfig;


    @Mock
    private AuditLogService auditLogService;

    @Mock
    private MockPaymentProviderService mockPaymentProviderService;

    @Mock
    private FraudDetectionService fraudDetectionService;



@InjectMocks
    private WalletService walletService;






    @Test
    void transferMoney_Success() {

        // 1. Create sender
        User sender = new User();
        sender.setId(1L);
        sender.setEmail("sender@gmail.com");

        // 2. Create recipient
        User recipient = new User();
        recipient.setId(2L);
        recipient.setEmail("recipient@gmail.com");

        // 3. Set logged-in sender in SecurityContext
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        // 4. Create sender wallet
        Wallet senderWallet = new Wallet();
        senderWallet.setBalance(new BigDecimal("5000.00"));
        senderWallet.setCurrency("INR");
        senderWallet.setStatus("ACTIVE");

        // 5. Create recipient wallet
        Wallet recipientWallet = new Wallet();
        recipientWallet.setBalance(new BigDecimal("2000.00"));
        recipientWallet.setCurrency("INR");
        recipientWallet.setStatus("ACTIVE");

        // 6. Create transfer request
        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("1000.00"),
                "recipient@gmail.com"
        );

        // 7. Mock transaction limits
        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(walletLimitConfig.getDailyOutgoing())
                .thenReturn(new BigDecimal("100000"));

        // 8. Mock repository responses
        when(userRepository.findByEmail("recipient@gmail.com"))
                .thenReturn(Optional.of(recipient));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));

        when(walletRepository.findByUserIdForUpdate(2L))
                .thenReturn(Optional.of(recipientWallet));

        when(walletTransactionRepository.getTotalDailyOutgoing(
                eq(1L), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        when(walletTransactionRepository.save(any(WalletTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // 9. Execute transfer
        WalletTransferResponse response = walletService.transferMoney(request);

        // 10. Verify wallet balances
        assertEquals(new BigDecimal("4000.00"), senderWallet.getBalance());

        assertEquals(new BigDecimal("3000.00"), recipientWallet.getBalance());

        // 11. Verify repository operations
        verify(walletRepository, times(2)).save(any(Wallet.class));

        verify(walletTransactionRepository, times(1))
                .save(any(WalletTransaction.class));

        verify(auditLogService).logAction(
                eq(1L),
                eq("WALLET_TRANSFER"),
                eq("Wallet Transfer Successful"),
                anyString()
        );

// Verify fraud detection rules were checked
        verify(fraudDetectionService).checkRapidTransactions(1L);
        verify(fraudDetectionService).checkRepeatedInsufficientBalanceAttempts(1L);
        verify(fraudDetectionService).checkUnusualTransactionFrequency(1L);

        // 12. Verify ledger integration
        verify(ledgerService, times(1))
                .recordWalletTransfer(
                        any(WalletTransaction.class),
                        eq(senderWallet),
                        eq(recipientWallet)
                );

        assertNotNull(response);

        SecurityContextHolder.clearContext();
    }





    @Test
    void transferMoney_InsufficientBalance() {

        // 1. Create sender
        User sender = new User();
        sender.setId(1L);
        sender.setEmail("sender@gmail.com");

        // 2. Create recipient
        User recipient = new User();
        recipient.setId(2L);
        recipient.setEmail("recipient@gmail.com");

        // 3. Set authenticated sender
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        // 4. Create sender wallet
        Wallet senderWallet = new Wallet();
        senderWallet.setBalance(new BigDecimal("500.00"));
        senderWallet.setCurrency("INR");
        senderWallet.setStatus("ACTIVE");

        // 5. Create recipient wallet
        Wallet recipientWallet = new Wallet();
        recipientWallet.setBalance(new BigDecimal("2000.00"));
        recipientWallet.setCurrency("INR");
        recipientWallet.setStatus("ACTIVE");

        // 6. Create transfer request
        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("1000.00"),
                "recipient@gmail.com"
        );

        // 7. Mock limits
        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(walletLimitConfig.getDailyOutgoing())
                .thenReturn(new BigDecimal("100000"));

        // 8. Mock repositories
        when(userRepository.findByEmail("recipient@gmail.com"))
                .thenReturn(Optional.of(recipient));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));

        when(walletRepository.findByUserIdForUpdate(2L))
                .thenReturn(Optional.of(recipientWallet));

        when(walletTransactionRepository.getTotalDailyOutgoing(
                eq(1L), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        // 9. Execute and expect exception
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("Insufficient wallet balance", exception.getMessage());

        // 10. Verify balances remain unchanged
        assertEquals(new BigDecimal("500.00"), senderWallet.getBalance());

        assertEquals(new BigDecimal("2000.00"), recipientWallet.getBalance());

        // 11. Verify no transaction or ledger record was created
        verify(walletRepository, never()).save(any(Wallet.class));

        // Verify insufficient balance attempt was recorded for fraud detection
        verify(fraudDetectionService).recordInsufficientBalanceAttempt(1L);

// No successful transaction should be created
        verify(walletTransactionRepository, never())
                .save(any(WalletTransaction.class));

        verify(walletTransactionRepository, never())
                .save(any(WalletTransaction.class));

        verify(ledgerService, never())
                .recordWalletTransfer(
                        any(WalletTransaction.class),
                        any(Wallet.class),
                        any(Wallet.class)
                );

        SecurityContextHolder.clearContext();
    }


    @Test
    void transferMoney_SelfTransfer() {

        // 1. Create sender
        User sender = new User();
        sender.setId(1L);
        sender.setEmail("sender@gmail.com");

        // 2. Set authenticated sender
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        // 3. Create request using sender's own email
        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("1000.00"),
                "sender@gmail.com"
        );

        // 4. Mock recipient lookup to return sender
        when(userRepository.findByEmail("sender@gmail.com"))
                .thenReturn(Optional.of(sender));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        // 5. Execute and expect exception
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("Cannot transfer money to yourself", exception.getMessage());

        // 6. Verify no wallet or transaction operations occurred
        verify(walletRepository, never())
                .findByUserIdForUpdate(anyLong());

        verify(walletRepository, never()).save(any(Wallet.class));

        verify(walletTransactionRepository, never())
                .save(any(WalletTransaction.class));

        verify(ledgerService, never())
                .recordWalletTransfer(
                        any(WalletTransaction.class),
                        any(Wallet.class),
                        any(Wallet.class)
                );

        SecurityContextHolder.clearContext();
    }


    @Test
    void transferMoney_RecipientNotFound() {

        User sender = new User();
        sender.setId(1L);
        sender.setEmail("sender@gmail.com");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("1000"),
                "unknown@gmail.com"
        );

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(userRepository.findByEmail("unknown@gmail.com"))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("Recipient not found", exception.getMessage());

        verify(walletRepository, never()).findByUserIdForUpdate(any());
        verify(walletRepository, never()).save(any(Wallet.class));
        verify(walletTransactionRepository, never()).save(any(WalletTransaction.class));
        verify(ledgerService, never()).recordWalletTransfer(any(), any(), any());

        SecurityContextHolder.clearContext();
    }



    @Test
    void transferMoney_ExceedsPerTransactionLimit() {

        User sender = new User();
        sender.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("60000"),
                "recipient@gmail.com"
        );

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("Amount exceeds the Per-Transaction limit",
                exception.getMessage());

        verify(userRepository, never()).findByEmail(any());
        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void transferMoney_ZeroAmount() {

        WalletTransferRequest request = new WalletTransferRequest(
                BigDecimal.ZERO,
                "recipient@gmail.com"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("Transfer amount must be greater than zero",
                exception.getMessage());

        verify(userRepository, never()).findByEmail(any());
        verify(walletRepository, never()).save(any(Wallet.class));
    }

    @Test
    void transferMoney_DailyLimitExceeded() {

        User sender = new User();
        sender.setId(1L);

        User recipient = new User();
        recipient.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        Wallet senderWallet = new Wallet();
        senderWallet.setBalance(new BigDecimal("10000"));
        senderWallet.setCurrency("INR");
        senderWallet.setStatus("ACTIVE");

        Wallet recipientWallet = new Wallet();
        recipientWallet.setBalance(new BigDecimal("2000"));
        recipientWallet.setCurrency("INR");
        recipientWallet.setStatus("ACTIVE");

        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("2000"),
                "recipient@gmail.com"
        );

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(walletLimitConfig.getDailyOutgoing())
                .thenReturn(new BigDecimal("100000"));

        when(userRepository.findByEmail("recipient@gmail.com"))
                .thenReturn(Optional.of(recipient));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));

        when(walletRepository.findByUserIdForUpdate(2L))
                .thenReturn(Optional.of(recipientWallet));

        when(walletTransactionRepository.getTotalDailyOutgoing(
                eq(1L), any(), any()))
                .thenReturn(new BigDecimal("99000"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("Daily outgoing transaction limit exceeded",
                exception.getMessage());

        assertEquals(new BigDecimal("10000"), senderWallet.getBalance());
        assertEquals(new BigDecimal("2000"), recipientWallet.getBalance());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }

    @Test
    void transferMoney_CurrencyMismatch() {

        User sender = new User();
        sender.setId(1L);

        User recipient = new User();
        recipient.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        Wallet senderWallet = new Wallet();
        senderWallet.setBalance(new BigDecimal("5000"));
        senderWallet.setCurrency("INR");
        senderWallet.setStatus("ACTIVE");

        Wallet recipientWallet = new Wallet();
        recipientWallet.setBalance(new BigDecimal("2000"));
        recipientWallet.setCurrency("USD");
        recipientWallet.setStatus("ACTIVE");

        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("1000"),
                "recipient@gmail.com"
        );

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(walletLimitConfig.getDailyOutgoing())
                .thenReturn(new BigDecimal("100000"));

        when(userRepository.findByEmail("recipient@gmail.com"))
                .thenReturn(Optional.of(recipient));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));

        when(walletRepository.findByUserIdForUpdate(2L))
                .thenReturn(Optional.of(recipientWallet));

        when(walletTransactionRepository.getTotalDailyOutgoing(
                eq(1L), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("Currency mismatch", exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }

    @Test
    void getMyWallet_Success() {

        User user = new User();
        user.setId(1L);

        Wallet wallet = new Wallet();
        wallet.setBalance(new BigDecimal("5000"));

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));

        Wallet response = walletService.getMyWallet();

        assertNotNull(response);
        assertEquals(new BigDecimal("5000"), response.getBalance());

        verify(walletRepository).findByUserId(1L);

        SecurityContextHolder.clearContext();
    }

    @Test
    void getMyWallet_NotFound() {

        User user = new User();
        user.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> walletService.getMyWallet()
        );

        assertEquals("Wallet not found", exception.getMessage());

        SecurityContextHolder.clearContext();
    }

    @Test
    void getMyBalance_Success() {

        User user = new User();
        user.setId(1L);

        Wallet wallet = new Wallet();
        wallet.setBalance(new BigDecimal("7500"));

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));

        BigDecimal balance = walletService.getMyBalance();

        assertEquals(new BigDecimal("7500"), balance);

        SecurityContextHolder.clearContext();
    }

    @Test
    void topUpWallet_Success() {

        User user = new User();
        user.setId(1L);
        user.setEmail("user@gmail.com");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        Wallet wallet = new Wallet();
        wallet.setBalance(new BigDecimal("5000"));
        wallet.setCurrency("INR");
        wallet.setStatus("ACTIVE");

        WalletTopUpRequest request = new WalletTopUpRequest();
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getDailyTopUp())
                .thenReturn(new BigDecimal("100000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(wallet));

        when(walletTransactionRepository.getTotalDailyTopUps(
                eq(1L), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        when(mockPaymentProviderService.processPayment(any(BigDecimal.class)))
                .thenReturn("PROVIDER-123");

        when(walletTransactionRepository.save(any(WalletTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = walletService.topUpWallet(request);

        assertNotNull(response);
        assertEquals(new BigDecimal("6000"), wallet.getBalance());

        verify(walletRepository).save(wallet);





        verify(walletTransactionRepository).save(any(WalletTransaction.class));
        verify(ledgerService).recordWalletTopUp(any(WalletTransaction.class), eq(wallet));


        // Verify mock payment provider was called
        verify(mockPaymentProviderService)
                .processPayment(new BigDecimal("1000"));
        verify(auditLogService).logAction(
                eq(1L),
                eq("WALLET_TOP_UP"),
                eq("Wallet Top-Up Successful"),
                anyString()
        );

        SecurityContextHolder.clearContext();
    }

    @Test
    void topUpWallet_ZeroAmount() {

        WalletTopUpRequest request = new WalletTopUpRequest();
        request.setAmount(BigDecimal.ZERO);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.topUpWallet(request)
        );

        assertEquals("Top-up amount must be greater than zero",
                exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));
    }

    @Test
    void topUpWallet_WalletNotFound() {

        User user = new User();
        user.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        WalletTopUpRequest request = new WalletTopUpRequest();
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> walletService.topUpWallet(request)
        );

        assertEquals("Wallet not found", exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }

    @Test
    void topUpWallet_DailyLimitExceeded() {

        User user = new User();
        user.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        Wallet wallet = new Wallet();
        wallet.setBalance(new BigDecimal("5000"));
        wallet.setCurrency("INR");
        wallet.setStatus("ACTIVE");

        WalletTopUpRequest request = new WalletTopUpRequest();
        request.setAmount(new BigDecimal("2000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getDailyTopUp())
                .thenReturn(new BigDecimal("100000"));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(wallet));

        when(walletTransactionRepository.getTotalDailyTopUps(
                eq(1L), any(), any()))
                .thenReturn(new BigDecimal("99000"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.topUpWallet(request)
        );

        assertEquals("Daily top-up limit exceeded", exception.getMessage());

        assertEquals(new BigDecimal("5000"), wallet.getBalance());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }

    @Test
    void payMerchant_Success() {

        User customer = new User();
        customer.setId(1L);
        customer.setEmail("customer@gmail.com");

        User merchantUser = new User();
        merchantUser.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(customer, null)
        );

        Merchant merchant = new Merchant();
        merchant.setId(1L);
        merchant.setBusinessName("ABC Store");
        merchant.setBusinessEmail("abc@gmail.com");
        merchant.setStatus("ACTIVE");
        merchant.setUser(merchantUser);

        Wallet customerWallet = new Wallet();
        customerWallet.setBalance(new BigDecimal("5000"));
        customerWallet.setCurrency("INR");
        customerWallet.setStatus("ACTIVE");

        Wallet merchantWallet = new Wallet();
        merchantWallet.setBalance(new BigDecimal("2000"));
        merchantWallet.setCurrency("INR");
        merchantWallet.setStatus("ACTIVE");

        MerchantPaymentRequest request = new MerchantPaymentRequest();
        request.setMerchantId(1L);
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(walletLimitConfig.getDailyOutgoing())
                .thenReturn(new BigDecimal("100000"));

        when(merchantRepository.findById(1L))
                .thenReturn(Optional.of(merchant));

        when(walletTransactionRepository.findByIdempotencyKey("payment-123"))
                .thenReturn(Optional.empty());

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(customerWallet));

        when(walletRepository.findByUserIdForUpdate(2L))
                .thenReturn(Optional.of(merchantWallet));

        when(walletTransactionRepository.getTotalDailyOutgoing(
                eq(1L), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        when(walletTransactionRepository.save(any(WalletTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = walletService.payMerchant(request, "payment-123");

        assertNotNull(response);

        assertEquals(new BigDecimal("4000"), customerWallet.getBalance());
        assertEquals(new BigDecimal("3000"), merchantWallet.getBalance());

        verify(walletRepository, times(2)).save(any(Wallet.class));

        verify(walletTransactionRepository)
                .save(any(WalletTransaction.class));

        verify(ledgerService).recordWalletTransfer(
                any(WalletTransaction.class),
                eq(customerWallet),
                eq(merchantWallet)
        );

        // Verify audit logging
        verify(auditLogService).logAction(
                eq(1L),
                eq("MERCHANT_PAYMENT"),
                eq("MERCHANT PAYMENT Successful"),
                anyString()
        );
// Verify fraud detection rules were checked
        verify(fraudDetectionService).checkRapidTransactions(1L);
        verify(fraudDetectionService).checkRepeatedInsufficientBalanceAttempts(1L);
        verify(fraudDetectionService).checkUnusualTransactionFrequency(1L);

        SecurityContextHolder.clearContext();
    }

    @Test
    void payMerchant_MerchantNotFound() {

        User customer = new User();
        customer.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(customer, null)
        );

        MerchantPaymentRequest request = new MerchantPaymentRequest();
        request.setMerchantId(1L);
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(merchantRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> walletService.payMerchant(request, "payment-123")
        );

        assertEquals("Merchant not found", exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }

    @Test
    void payMerchant_InvalidIdempotencyKey() {

        MerchantPaymentRequest request = new MerchantPaymentRequest();
        request.setMerchantId(1L);
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.payMerchant(request, "")
        );

        assertEquals("A valid Idempotency-Key is required",
                exception.getMessage());

        verify(merchantRepository, never()).findById(anyLong());
        verify(walletRepository, never()).save(any(Wallet.class));
    }



    @Test
    void transferMoney_SenderWalletNotFound() {

        User sender = new User();
        sender.setId(1L);

        User recipient = new User();
        recipient.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("1000"), "recipient@gmail.com"
        );

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(userRepository.findByEmail("recipient@gmail.com"))
                .thenReturn(Optional.of(recipient));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("Sender wallet not found", exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void transferMoney_RecipientWalletNotFound() {

        User sender = new User();
        sender.setId(1L);

        User recipient = new User();
        recipient.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("1000"), "recipient@gmail.com"
        );

        Wallet senderWallet = new Wallet();

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(userRepository.findByEmail("recipient@gmail.com"))
                .thenReturn(Optional.of(recipient));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));

        when(walletRepository.findByUserIdForUpdate(2L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("Recipient wallet not found", exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void transferMoney_InactiveWallet() {

        User sender = new User();
        sender.setId(1L);

        User recipient = new User();
        recipient.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        Wallet senderWallet = new Wallet();
        senderWallet.setBalance(new BigDecimal("5000"));
        senderWallet.setCurrency("INR");
        senderWallet.setStatus("INACTIVE");

        Wallet recipientWallet = new Wallet();
        recipientWallet.setBalance(new BigDecimal("2000"));
        recipientWallet.setCurrency("INR");
        recipientWallet.setStatus("ACTIVE");

        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("1000"), "recipient@gmail.com"
        );

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(userRepository.findByEmail("recipient@gmail.com"))
                .thenReturn(Optional.of(recipient));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));

        when(walletRepository.findByUserIdForUpdate(2L))
                .thenReturn(Optional.of(recipientWallet));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("One or both wallets are inactive", exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void transferMoney_MaximumBalanceExceeded() {

        User sender = new User();
        sender.setId(1L);

        User recipient = new User();
        recipient.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(sender, null)
        );

        Wallet senderWallet = new Wallet();
        senderWallet.setBalance(new BigDecimal("10000"));
        senderWallet.setCurrency("INR");
        senderWallet.setStatus("ACTIVE");

        Wallet recipientWallet = new Wallet();
        recipientWallet.setBalance(new BigDecimal("499500"));
        recipientWallet.setCurrency("INR");
        recipientWallet.setStatus("ACTIVE");

        WalletTransferRequest request = new WalletTransferRequest(
                new BigDecimal("1000"), "recipient@gmail.com"
        );

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(userRepository.findByEmail("recipient@gmail.com"))
                .thenReturn(Optional.of(recipient));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));

        when(walletRepository.findByUserIdForUpdate(2L))
                .thenReturn(Optional.of(recipientWallet));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.transferMoney(request)
        );

        assertEquals("Maximum wallet balance limit exceeded",
                exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void topUpWallet_PerTransactionLimitExceeded() {

        User user = new User();
        user.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        WalletTopUpRequest request = new WalletTopUpRequest();
        request.setAmount(new BigDecimal("60000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.topUpWallet(request)
        );

        assertEquals("Amount exceeds the Per-Transaction limit",
                exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void topUpWallet_MaximumBalanceExceeded() {

        User user = new User();
        user.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        Wallet wallet = new Wallet();
        wallet.setBalance(new BigDecimal("499500"));
        wallet.setCurrency("INR");
        wallet.setStatus("ACTIVE");

        WalletTopUpRequest request = new WalletTopUpRequest();
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getDailyTopUp())
                .thenReturn(new BigDecimal("100000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(wallet));

        when(walletTransactionRepository.getTotalDailyTopUps(
                eq(1L), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.topUpWallet(request)
        );

        assertEquals("Maximum wallet balance limit exceeded",
                exception.getMessage());

        assertEquals(new BigDecimal("499500"), wallet.getBalance());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void topUpWallet_InactiveWallet() {

        User user = new User();
        user.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        Wallet wallet = new Wallet();
        wallet.setBalance(new BigDecimal("5000"));
        wallet.setStatus("INACTIVE");

        WalletTopUpRequest request = new WalletTopUpRequest();
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(wallet));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.topUpWallet(request)
        );

        assertEquals("Wallet is inactive", exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }




    @Test
    void payMerchant_IdempotencyReplay() {

        User customer = new User();
        customer.setId(1L);
        customer.setEmail("customer@gmail.com");

        User merchantUser = new User();
        merchantUser.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(customer, null)
        );

        Merchant merchant = new Merchant();
        merchant.setId(1L);
        merchant.setBusinessName("ABC Store");
        merchant.setBusinessEmail("abc@gmail.com");
        merchant.setStatus("ACTIVE");
        merchant.setUser(merchantUser);

        WalletTransaction existing = new WalletTransaction();
        existing.setSender(customer);
        existing.setRecipient(merchantUser);
        existing.setAmount(new BigDecimal("1000"));
        existing.setReferenceNumber("TXN-123");
        existing.setTransactionType("MERCHANT_PAYMENT");
        existing.setBalanceAfterTransaction(new BigDecimal("4000"));
        existing.setStatus("SUCCESS");

        MerchantPaymentRequest request = new MerchantPaymentRequest();
        request.setMerchantId(1L);
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(merchantRepository.findById(1L))
                .thenReturn(Optional.of(merchant));

        when(walletTransactionRepository.findByIdempotencyKey("payment-123"))
                .thenReturn(Optional.of(existing));

        var response = walletService.payMerchant(request, "payment-123");

        assertNotNull(response);

        verify(walletTransactionRepository, never())
                .save(any(WalletTransaction.class));

        verify(walletRepository, never())
                .findByUserIdForUpdate(anyLong());

        verify(ledgerService, never())
                .recordWalletTransfer(any(), any(), any());

        SecurityContextHolder.clearContext();
    }


    @Test
    void payMerchant_IdempotencyKeyUsedForDifferentPayment() {

        User customer = new User();
        customer.setId(1L);
        customer.setEmail("customer@gmail.com");

        User merchantUser = new User();
        merchantUser.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(customer, null)
        );

        Merchant merchant = new Merchant();
        merchant.setId(1L);
        merchant.setBusinessName("ABC Store");
        merchant.setStatus("ACTIVE");
        merchant.setUser(merchantUser);

        WalletTransaction existing = new WalletTransaction();
        existing.setSender(customer);
        existing.setRecipient(merchantUser);
        existing.setAmount(new BigDecimal("1000"));
        existing.setTransactionType("MERCHANT_PAYMENT");
        existing.setBalanceAfterTransaction(new BigDecimal("4000"));

        MerchantPaymentRequest request = new MerchantPaymentRequest();
        request.setMerchantId(1L);
        request.setAmount(new BigDecimal("2000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(merchantRepository.findById(1L))
                .thenReturn(Optional.of(merchant));

        when(walletTransactionRepository.findByIdempotencyKey("payment-123"))
                .thenReturn(Optional.of(existing));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.payMerchant(request, "payment-123")
        );

        assertEquals(
                "Idempotency key has already been used for a different payment",
                exception.getMessage()
        );

        verify(walletRepository, never())
                .findByUserIdForUpdate(anyLong());

        verify(walletTransactionRepository, never())
                .save(any(WalletTransaction.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void payMerchant_InactiveMerchant() {

        User customer = new User();
        customer.setId(1L);

        User merchantUser = new User();
        merchantUser.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(customer, null)
        );

        Merchant merchant = new Merchant();
        merchant.setId(1L);
        merchant.setStatus("INACTIVE");
        merchant.setUser(merchantUser);

        MerchantPaymentRequest request = new MerchantPaymentRequest();
        request.setMerchantId(1L);
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(merchantRepository.findById(1L))
                .thenReturn(Optional.of(merchant));

        when(walletTransactionRepository.findByIdempotencyKey("payment-123"))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.payMerchant(request, "payment-123")
        );

        assertEquals("Merchant is not active", exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void payMerchant_CannotPayYourself() {

        User customer = new User();
        customer.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(customer, null)
        );

        Merchant merchant = new Merchant();
        merchant.setId(1L);
        merchant.setStatus("ACTIVE");
        merchant.setUser(customer);

        MerchantPaymentRequest request = new MerchantPaymentRequest();
        request.setMerchantId(1L);
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(merchantRepository.findById(1L))
                .thenReturn(Optional.of(merchant));

        when(walletTransactionRepository.findByIdempotencyKey("payment-123"))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.payMerchant(request, "payment-123")
        );

        assertEquals("Cannot pay yourself", exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void payMerchant_InsufficientBalance() {

        User customer = new User();
        customer.setId(1L);

        User merchantUser = new User();
        merchantUser.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(customer, null)
        );

        Merchant merchant = new Merchant();
        merchant.setId(1L);
        merchant.setStatus("ACTIVE");
        merchant.setUser(merchantUser);

        Wallet customerWallet = new Wallet();
        customerWallet.setBalance(new BigDecimal("500"));
        customerWallet.setCurrency("INR");
        customerWallet.setStatus("ACTIVE");

        Wallet merchantWallet = new Wallet();
        merchantWallet.setBalance(new BigDecimal("2000"));
        merchantWallet.setCurrency("INR");
        merchantWallet.setStatus("ACTIVE");

        MerchantPaymentRequest request = new MerchantPaymentRequest();
        request.setMerchantId(1L);
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(walletLimitConfig.getDailyOutgoing())
                .thenReturn(new BigDecimal("100000"));

        when(merchantRepository.findById(1L))
                .thenReturn(Optional.of(merchant));

        when(walletTransactionRepository.findByIdempotencyKey("payment-123"))
                .thenReturn(Optional.empty());

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(customerWallet));

        when(walletRepository.findByUserIdForUpdate(2L))
                .thenReturn(Optional.of(merchantWallet));

        when(walletTransactionRepository.getTotalDailyOutgoing(
                eq(1L), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.payMerchant(request, "payment-123")
        );

        assertEquals("Insufficient wallet balance", exception.getMessage());

        assertEquals(new BigDecimal("500"), customerWallet.getBalance());

        verify(walletRepository, never()).save(any(Wallet.class));

        verify(walletTransactionRepository, never())
                .save(any(WalletTransaction.class));

        // Verify insufficient balance attempt was recorded
        verify(fraudDetectionService).recordInsufficientBalanceAttempt(1L);

// No successful transaction should be created
        verify(walletTransactionRepository, never())
                .save(any(WalletTransaction.class));

        SecurityContextHolder.clearContext();
    }


    @Test
    void payMerchant_CurrencyMismatch() {

        User customer = new User();
        customer.setId(1L);

        User merchantUser = new User();
        merchantUser.setId(2L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(customer, null)
        );

        Merchant merchant = new Merchant();
        merchant.setId(1L);
        merchant.setStatus("ACTIVE");
        merchant.setUser(merchantUser);

        Wallet customerWallet = new Wallet();
        customerWallet.setBalance(new BigDecimal("5000"));
        customerWallet.setCurrency("INR");
        customerWallet.setStatus("ACTIVE");

        Wallet merchantWallet = new Wallet();
        merchantWallet.setBalance(new BigDecimal("2000"));
        merchantWallet.setCurrency("USD");
        merchantWallet.setStatus("ACTIVE");

        MerchantPaymentRequest request = new MerchantPaymentRequest();
        request.setMerchantId(1L);
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(walletLimitConfig.getDailyOutgoing())
                .thenReturn(new BigDecimal("100000"));

        when(merchantRepository.findById(1L))
                .thenReturn(Optional.of(merchant));

        when(walletTransactionRepository.findByIdempotencyKey("payment-123"))
                .thenReturn(Optional.empty());

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(customerWallet));

        when(walletRepository.findByUserIdForUpdate(2L))
                .thenReturn(Optional.of(merchantWallet));

        when(walletTransactionRepository.getTotalDailyOutgoing(
                eq(1L), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.payMerchant(request, "payment-123")
        );

        assertEquals("Currency mismatch", exception.getMessage());

        verify(walletRepository, never()).save(any(Wallet.class));

        SecurityContextHolder.clearContext();
    }

    @Test
    void getMyTransactionHistory_Success() {

        User user = new User();
        user.setId(1L);
        user.setEmail("customer@gmail.com");

        User merchantUser = new User();
        merchantUser.setId(2L);
        merchantUser.setEmail("merchant-user@gmail.com");

        User anotherUser = new User();
        anotherUser.setId(3L);
        anotherUser.setEmail("another@gmail.com");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        // Sent merchant payment
        WalletTransaction sentTransaction = new WalletTransaction();
        sentTransaction.setReferenceNumber("TXN-1");
        sentTransaction.setRecipient(merchantUser);
        sentTransaction.setAmount(new BigDecimal("1000"));
        sentTransaction.setCurrency("INR");
        sentTransaction.setStatus("SUCCESS");
        sentTransaction.setTransactionType("MERCHANT_PAYMENT");
        sentTransaction.setSender(user);
        sentTransaction.setCreatedAt(LocalDateTime.of(2026, 12, 28, 10, 0));

        // Received top-up
        WalletTransaction topUpTransaction = new WalletTransaction();
        topUpTransaction.setReferenceNumber("TXN-2");
        topUpTransaction.setAmount(new BigDecimal("2000"));
        topUpTransaction.setCurrency("INR");
        topUpTransaction.setStatus("SUCCESS");
        topUpTransaction.setTransactionType("WALLET_TOP_UP");
        topUpTransaction.setRecipient(user);
        topUpTransaction.setCreatedAt(LocalDateTime.of(2026, 12, 29, 10, 0));

        // Received wallet transfer
        WalletTransaction receivedTransaction = new WalletTransaction();
        receivedTransaction.setReferenceNumber("TXN-3");
        receivedTransaction.setSender(anotherUser);
        receivedTransaction.setAmount(new BigDecimal("500"));
        receivedTransaction.setCurrency("INR");
        receivedTransaction.setStatus("SUCCESS");
        receivedTransaction.setTransactionType("WALLET_TRANSFER");
        receivedTransaction.setRecipient(user);
        receivedTransaction.setCreatedAt(LocalDateTime.of(2026, 12, 27, 10, 0));

        Merchant merchant = new Merchant();
        merchant.setBusinessEmail("payments@abcstore.com");

        when(walletTransactionRepository.findUserTransactions(
                eq(1L), any(Pageable.class)
        )).thenReturn(new PageImpl<>(
                List.of(topUpTransaction, sentTransaction, receivedTransaction)
        ));

        when(merchantRepository.findByUserId(2L))
                .thenReturn(Optional.of(merchant));

        Page<TransactionHistoryResponse> response =
                walletService.getMyTransactionHistory(
                        PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"))
                );
        assertEquals(3, response.getContent().size());

// Newest transaction should be first
        assertEquals("TXN-2",
                response.getContent().get(0).getReferenceNumber());

// Merchant payment should show merchant business email
        assertEquals("payments@abcstore.com",
                response.getContent().get(1).getOtherPartyEmail());

// Top-up should show Finverse Platform
        assertEquals("Finverse Platform",
                response.getContent().get(0).getOtherPartyEmail());

// Received transfer should show sender email
        assertEquals("another@gmail.com",
                response.getContent().get(2).getOtherPartyEmail());

        verify(walletTransactionRepository)
                .findUserTransactions(eq(1L), any(Pageable.class));
        SecurityContextHolder.clearContext();
    }



    @Test
    void topUpWallet_PaymentProviderFailure() {

        User user = new User();
        user.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null)
        );

        Wallet wallet = new Wallet();
        wallet.setBalance(new BigDecimal("5000"));
        wallet.setCurrency("INR");
        wallet.setStatus("ACTIVE");

        WalletTopUpRequest request = new WalletTopUpRequest();
        request.setAmount(new BigDecimal("1000"));

        when(walletLimitConfig.getPerTransaction())
                .thenReturn(new BigDecimal("50000"));

        when(walletLimitConfig.getDailyTopUp())
                .thenReturn(new BigDecimal("100000"));

        when(walletLimitConfig.getMaxBalance())
                .thenReturn(new BigDecimal("500000"));

        when(walletRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(wallet));

        when(walletTransactionRepository.getTotalDailyTopUps(
                eq(1L), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        when(mockPaymentProviderService.processPayment(any(BigDecimal.class)))
                .thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.topUpWallet(request)
        );

        assertEquals(
                "Payment provider rejected the payment",
                exception.getMessage()
        );

        // Wallet balance must remain unchanged
        assertEquals(new BigDecimal("5000"), wallet.getBalance());

        // No wallet or transaction changes
        verify(walletRepository, never()).save(any(Wallet.class));

        verify(walletTransactionRepository, never())
                .save(any(WalletTransaction.class));

        // No ledger entry
        verify(ledgerService, never())
                .recordWalletTopUp(any(WalletTransaction.class), any(Wallet.class));

        SecurityContextHolder.clearContext();
    }

}

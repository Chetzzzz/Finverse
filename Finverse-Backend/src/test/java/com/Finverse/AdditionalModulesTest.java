package com.Finverse;

import com.Finverse.Ledger.Service.LedgerService;
import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Merchant.Repository.MerchantBankAccountRepository;
import com.Finverse.Merchant.Repository.MerchantRepository;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import com.Finverse.PaymentProvider.Repository.SettlementRepository;
import com.Finverse.Settlement.Service.MockBankPayoutService;
import com.Finverse.Settlement.Service.SettlementService;
import com.Finverse.Wallet.Repository.WalletRepository;
import com.Finverse.RateLimit.RateLimitFilter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.Optional;

import com.Finverse.Audit.Entity.AuditLog;
import com.Finverse.Audit.Repository.AuditLogRepository;
import com.Finverse.Audit.Service.AuditLogService;
import com.Finverse.Fraud.Service.FraudDetectionService;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import com.Finverse.RateLimit.RateLimitService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdditionalModulesTest {

    // ==========================================
    // 1. AUDIT LOGGING TESTS
    // ==========================================

    @Nested
    class AuditLoggingTests {

        @Test
        void logAction_SavesAuditLog() {

            AuditLogRepository repository =
                    mock(AuditLogRepository.class);

            AuditLogService service =
                    new AuditLogService(repository);

            service.logAction(
                    1L,
                    "WALLET_TRANSFER",
                    "Wallet Transfer Successful",
                    "TXN-123"
            );

            verify(repository).save(argThat(log ->
                    log.getUserId().equals(1L)
                            && log.getAction().equals("WALLET_TRANSFER")
                            && log.getDescription().equals("Wallet Transfer Successful")
                            && log.getReferenceNumber().equals("TXN-123")
                            && log.getCreatedAt() != null
            ));
        }
    }


    // ==========================================
    // 2. RATE LIMITING TESTS
    // ==========================================

    @Nested
    class RateLimitingTests {

        @Test
        void isAllowed_WithinLimit_ReturnsTrue() {

            StringRedisTemplate redisTemplate =
                    mock(StringRedisTemplate.class);

            ValueOperations<String, String> operations =
                    mock(ValueOperations.class);

            when(redisTemplate.opsForValue())
                    .thenReturn(operations);

            when(operations.increment("rate:user:1"))
                    .thenReturn(1L);

            RateLimitService service =
                    new RateLimitService(redisTemplate);

            boolean result =
                    service.isAllowed("rate:user:1", 60);

            assertTrue(result);

            verify(redisTemplate).expire(
                    eq("rate:user:1"),
                    eq(Duration.ofMinutes(1))
            );
        }


        @Test
        void isAllowed_ExceedsLimit_ReturnsFalse() {

            StringRedisTemplate redisTemplate =
                    mock(StringRedisTemplate.class);

            ValueOperations<String, String> operations =
                    mock(ValueOperations.class);

            when(redisTemplate.opsForValue())
                    .thenReturn(operations);

            when(operations.increment("rate:user:1"))
                    .thenReturn(61L);

            RateLimitService service =
                    new RateLimitService(redisTemplate);

            boolean result =
                    service.isAllowed("rate:user:1", 60);

            assertFalse(result);
        }
    }


    // ==========================================
    // 3. FRAUD DETECTION TESTS
    // ==========================================

    @Nested
    class FraudDetectionTests {

        @Test
        void checkRapidTransactions_BelowLimit_DoesNotThrow() {

            WalletTransactionRepository repository =
                    mock(WalletTransactionRepository.class);

            StringRedisTemplate redisTemplate =
                    mock(StringRedisTemplate.class);

            when(repository.countRecentOutgoingTransactions(
                    eq(1L), any(LocalDateTime.class)
            )).thenReturn(2L);

            FraudDetectionService service =
                    new FraudDetectionService(repository, redisTemplate);

            assertDoesNotThrow(() ->
                    service.checkRapidTransactions(1L)
            );
        }


        @Test
        void checkRapidTransactions_ReachesLimit_ThrowsException() {

            WalletTransactionRepository repository =
                    mock(WalletTransactionRepository.class);

            StringRedisTemplate redisTemplate =
                    mock(StringRedisTemplate.class);

            when(repository.countRecentOutgoingTransactions(
                    eq(1L), any(LocalDateTime.class)
            )).thenReturn(5L);

            FraudDetectionService service =
                    new FraudDetectionService(repository, redisTemplate);

            assertThrows(RuntimeException.class, () ->
                    service.checkRapidTransactions(1L)
            );
        }


        @Test
        void checkUnusualTransactionFrequency_BelowLimit_DoesNotThrow() {

            WalletTransactionRepository repository =
                    mock(WalletTransactionRepository.class);

            StringRedisTemplate redisTemplate =
                    mock(StringRedisTemplate.class);

            when(repository.countRecentOutgoingTransactions(
                    eq(1L), any(LocalDateTime.class)
            )).thenReturn(10L);

            FraudDetectionService service =
                    new FraudDetectionService(repository, redisTemplate);

            assertDoesNotThrow(() ->
                    service.checkUnusualTransactionFrequency(1L)
            );
        }


        @Test
        void checkUnusualTransactionFrequency_ReachesLimit_ThrowsException() {

            WalletTransactionRepository repository =
                    mock(WalletTransactionRepository.class);

            StringRedisTemplate redisTemplate =
                    mock(StringRedisTemplate.class);

            when(repository.countRecentOutgoingTransactions(
                    eq(1L), any(LocalDateTime.class)
            )).thenReturn(15L);

            FraudDetectionService service =
                    new FraudDetectionService(repository, redisTemplate);

            assertThrows(RuntimeException.class, () ->
                    service.checkUnusualTransactionFrequency(1L)
            );
        }
    }


    // ==========================================
    // 4. SETTLEMENT VALIDATION TESTS
    // ==========================================
    @Nested
    class SettlementValidationTests {

        @Test
        void processSettlement_InvalidDateRange_ThrowsException() {

            SettlementRepository settlementRepository = mock(SettlementRepository.class);
            MerchantRepository merchantRepository = mock(MerchantRepository.class);
            MerchantBankAccountRepository bankAccountRepository =
                    mock(MerchantBankAccountRepository.class);
            WalletRepository walletRepository = mock(WalletRepository.class);
            WalletTransactionRepository transactionRepository =
                    mock(WalletTransactionRepository.class);
            MockBankPayoutService payoutService = mock(MockBankPayoutService.class);
            LedgerService ledgerService = mock(LedgerService.class);

            Merchant merchant = mock(Merchant.class);

            when(merchantRepository.findById(1L))
                    .thenReturn(Optional.of(merchant));

            SettlementService service = new SettlementService(
                    settlementRepository,
                    merchantRepository,
                    bankAccountRepository,
                    walletRepository,
                    transactionRepository,
                    payoutService,
                    ledgerService
            );

            RuntimeException exception = assertThrows(
                    RuntimeException.class,
                    () -> service.processSettlement(
                            1L,
                            LocalDate.of(2026, 12, 30),
                            LocalDate.of(2026, 12, 1)
                    )
            );

            assertEquals("Invalid settlement date range", exception.getMessage());

            verifyNoInteractions(bankAccountRepository, walletRepository,
                    transactionRepository, payoutService, ledgerService);
        }

        @Test
        void processSettlement_DuplicatePeriod_ThrowsException() {

            SettlementRepository settlementRepository = mock(SettlementRepository.class);
            MerchantRepository merchantRepository = mock(MerchantRepository.class);
            MerchantBankAccountRepository bankAccountRepository =
                    mock(MerchantBankAccountRepository.class);
            WalletRepository walletRepository = mock(WalletRepository.class);
            WalletTransactionRepository transactionRepository =
                    mock(WalletTransactionRepository.class);
            MockBankPayoutService payoutService = mock(MockBankPayoutService.class);
            LedgerService ledgerService = mock(LedgerService.class);

            Merchant merchant = mock(Merchant.class);

            when(merchantRepository.findById(1L))
                    .thenReturn(Optional.of(merchant));

            when(settlementRepository.existsByMerchant_IdAndPeriodStartAndPeriodEnd(
                    1L,
                    LocalDate.of(2026, 12, 1),
                    LocalDate.of(2026, 12, 30)
            )).thenReturn(true);

            SettlementService service = new SettlementService(
                    settlementRepository,
                    merchantRepository,
                    bankAccountRepository,
                    walletRepository,
                    transactionRepository,
                    payoutService,
                    ledgerService
            );

            RuntimeException exception = assertThrows(
                    RuntimeException.class,
                    () -> service.processSettlement(
                            1L,
                            LocalDate.of(2026, 12, 1),
                            LocalDate.of(2026, 12, 30)
                    )
            );

            assertEquals("Settlement already exists for this period",
                    exception.getMessage());

            verifyNoInteractions(bankAccountRepository, walletRepository,
                    transactionRepository, payoutService, ledgerService);
        }
    }
    @Test
    void recordInsufficientBalanceAttempt_IncrementsRedisCounter() {

        WalletTransactionRepository walletTransactionRepository =
                mock(WalletTransactionRepository.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);

        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations =
                mock(ValueOperations.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("fraud:insufficient:1")).thenReturn(1L);

        FraudDetectionService service =
                new FraudDetectionService(
                        walletTransactionRepository,
                        redisTemplate
                );

        service.recordInsufficientBalanceAttempt(1L);

        verify(valueOperations).increment("fraud:insufficient:1");
        verify(redisTemplate).expire(
                "fraud:insufficient:1",
                Duration.ofMinutes(2)
        );
    }
    @Test
    void recordInsufficientBalanceAttempt_FifthAttempt_TriggersFraudRule() {

        WalletTransactionRepository walletTransactionRepository =
                mock(WalletTransactionRepository.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);

        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations =
                mock(ValueOperations.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("fraud:insufficient:1")).thenReturn(5L);

        FraudDetectionService service =
                new FraudDetectionService(
                        walletTransactionRepository,
                        redisTemplate
                );

        assertThrows(
                RuntimeException.class,
                () -> service.recordInsufficientBalanceAttempt(1L)
        );

        verify(valueOperations).increment("fraud:insufficient:1");
        verify(redisTemplate, never()).expire(
                "fraud:insufficient:1",
                Duration.ofMinutes(2)
        );
    }


    // ==========================================
// RATE LIMIT FILTER TESTS
// ==========================================

    @Nested
    class RateLimitFilterTests {

        @Test
        void authRequest_WithinLimit_ContinuesFilterChain() throws Exception {

            RateLimitService service = mock(RateLimitService.class);

            when(service.isAllowed("rate:auth:127.0.0.1", 10))
                    .thenReturn(true);

            RateLimitFilter filter = new RateLimitFilter(service);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRequestURI("/api/v1/auth/login");
            request.setRemoteAddr("127.0.0.1");

            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilter(request, response, chain);

            verify(service).isAllowed("rate:auth:127.0.0.1", 10);
            assertNotNull(chain.getRequest());
        }

        @Test
        void authRequest_LimitExceeded_Returns429() throws Exception {

            RateLimitService service = mock(RateLimitService.class);

            when(service.isAllowed("rate:auth:127.0.0.1", 10))
                    .thenReturn(false);

            RateLimitFilter filter = new RateLimitFilter(service);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRequestURI("/api/v1/auth/login");
            request.setRemoteAddr("127.0.0.1");

            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilter(request, response, chain);

            assertEquals(429, response.getStatus());
            assertEquals("application/json", response.getContentType());
            assertNull(chain.getRequest());
        }

        @Test
        void NonApiRequest_BypassesRateLimiting() throws Exception {

            RateLimitService service = mock(RateLimitService.class);

            RateLimitFilter filter = new RateLimitFilter(service);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRequestURI("/swagger-ui/index.html");

            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilter(request, response, chain);

            verifyNoInteractions(service);
            assertNotNull(chain.getRequest());
        }

        @Test
        void UnauthenticatedApiRequest_BypassesUserRateLimit() throws Exception {

            SecurityContextHolder.clearContext();

            RateLimitService service = mock(RateLimitService.class);

            RateLimitFilter filter = new RateLimitFilter(service);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRequestURI("/api/v1/wallet/balance");

            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilter(request, response, chain);

            verifyNoInteractions(service);
            assertNotNull(chain.getRequest());

            SecurityContextHolder.clearContext();
        }
    }
}
package com.Finverse.Fraud.Service;

import com.Finverse.Exception.BusinessException;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FraudDetectionServiceTest {

    @Mock
    private WalletTransactionRepository walletTransactionRepository;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private FraudDetectionService fraudDetectionService;


    // 1. Insufficient balance attempt counter increments successfully

    @Test
    void recordInsufficientBalanceAttempt_IncrementsCounter() {

        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("fraud:insufficient:1")).thenReturn(1L);

        fraudDetectionService.recordInsufficientBalanceAttempt(1L);

        verify(valueOperations).increment("fraud:insufficient:1");

        verify(stringRedisTemplate).expire(
                "fraud:insufficient:1",
                Duration.ofMinutes(2)
        );
    }


    // 2. Blocks when insufficient balance attempts reach five

    @Test
    void recordInsufficientBalanceAttempt_BlocksAtFiveAttempts() {

        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("fraud:insufficient:1")).thenReturn(5L);

        assertThrows(
                BusinessException.class,
                () -> fraudDetectionService.recordInsufficientBalanceAttempt(1L)
        );
    }


    // 3. Blocks when five or more attempts are already recorded

    @Test
    void checkRepeatedInsufficientBalanceAttempts_BlocksAtFive() {

        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("fraud:insufficient:1")).thenReturn("5");

        assertThrows(
                BusinessException.class,
                () -> fraudDetectionService.checkRepeatedInsufficientBalanceAttempts(1L)
        );
    }


    // 4. Allows transaction when attempts are below five

    @Test
    void checkRepeatedInsufficientBalanceAttempts_AllowsBelowFive() {

        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("fraud:insufficient:1")).thenReturn("3");

        assertDoesNotThrow(
                () -> fraudDetectionService.checkRepeatedInsufficientBalanceAttempts(1L)
        );
    }


    // 5. Blocks when five recent outgoing transactions exist

    @Test
    void checkRapidTransactions_BlocksAtFive() {

        when(walletTransactionRepository.countRecentOutgoingTransactions(
                eq(1L), any()
        )).thenReturn(5L);

        assertThrows(
                BusinessException.class,
                () -> fraudDetectionService.checkRapidTransactions(1L)
        );
    }


    // 6. Allows transaction when recent outgoing transactions are below five

    @Test
    void checkRapidTransactions_AllowsBelowFive() {

        when(walletTransactionRepository.countRecentOutgoingTransactions(
                eq(1L), any()
        )).thenReturn(4L);

        assertDoesNotThrow(
                () -> fraudDetectionService.checkRapidTransactions(1L)
        );
    }


    // 7. Blocks when fifteen recent outgoing transactions exist

    @Test
    void checkUnusualTransactionFrequency_BlocksAtFifteen() {

        when(walletTransactionRepository.countRecentOutgoingTransactions(
                eq(1L), any()
        )).thenReturn(15L);

        assertThrows(
                BusinessException.class,
                () -> fraudDetectionService.checkUnusualTransactionFrequency(1L)
        );
    }


    // 8. Allows transaction when recent outgoing transactions are below fifteen

    @Test
    void checkUnusualTransactionFrequency_AllowsBelowFifteen() {

        when(walletTransactionRepository.countRecentOutgoingTransactions(
                eq(1L), any()
        )).thenReturn(14L);

        assertDoesNotThrow(
                () -> fraudDetectionService.checkUnusualTransactionFrequency(1L)
        );
    }
}
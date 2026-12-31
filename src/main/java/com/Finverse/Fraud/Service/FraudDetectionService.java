package com.Finverse.Fraud.Service;

import com.Finverse.Exception.BusinessException;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class FraudDetectionService {


    private final WalletTransactionRepository walletTransactionRepository;
    private final StringRedisTemplate stringRedisTemplate;


    public FraudDetectionService(WalletTransactionRepository walletTransactionRepository, StringRedisTemplate stringRedisTemplate) {

        this.walletTransactionRepository = walletTransactionRepository;
        this.stringRedisTemplate=stringRedisTemplate;
    }


    public void checkRapidTransactions(Long userId) {


        LocalDateTime oneMinuteAgo = LocalDateTime.now().minusMinutes(1);


        Long recentTransactions = walletTransactionRepository.countRecentOutgoingTransactions(userId, oneMinuteAgo);


        if (recentTransactions >= 5) {
            throw new BusinessException(
                    "Transaction Blocked Due to Suspicious Activity"
            );

        }


    }


    // RULE 2: Check whether user has reached the failed-attempt threshold
    public void checkRepeatedInsufficientBalanceAttempts(Long userId) {

        String key = "fraud:insufficient:" + userId;

        String count = stringRedisTemplate.opsForValue().get(key);

        if (count != null && Long.parseLong(count) >= 5) {
            throw new BusinessException(
                    "Transaction Blocked Due to Repeated Insufficient Balance Attempts"
            );
        }
    }

    // Record an insufficient-balance attempt
    public void recordInsufficientBalanceAttempt(Long userId) {

        String key = "fraud:insufficient:" + userId;

        Long count = stringRedisTemplate.opsForValue().increment(key);

        if (count == 1) {
            stringRedisTemplate.expire(key, Duration.ofMinutes(2));
        }

        if (count >= 5) {
            throw new BusinessException(
                    "Transaction Blocked Due to Repeated Insufficient Balance Attempts"
            );
        }
    }


    // RULE 3: Unusual transaction frequency
    public void checkUnusualTransactionFrequency(Long userId) {

        LocalDateTime tenMinutesAgo = LocalDateTime.now().minusMinutes(10);

        Long recentTransactions =
                walletTransactionRepository.countRecentOutgoingTransactions(
                        userId, tenMinutesAgo
                );

        if (recentTransactions >= 15) {
            throw new BusinessException(
                    "Transaction Blocked Due to Unusual Transaction Frequency"
            );
        }
    }


}
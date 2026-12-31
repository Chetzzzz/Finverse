package com.Finverse.Merchant.Service;

import com.Finverse.Merchant.Entity.Merchant;
import com.Finverse.Merchant.Repository.MerchantBankAccountRepository;
import com.Finverse.Merchant.Repository.MerchantRepository;
import com.Finverse.Payment.Entity.WalletTransaction;
import com.Finverse.Payment.Repository.WalletTransactionRepository;
import com.Finverse.User.Entity.User;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MerchantServiceTest {

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private WalletTransactionRepository walletTransactionRepository;

    @Mock
    private MerchantBankAccountRepository merchantBankAccountRepository;

    @InjectMocks
    private MerchantService merchantService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getMerchantStatement_Success() {

        User user = mock(User.class);
        when(user.getId()).thenReturn(4L);

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(user, null);

        SecurityContextHolder.getContext().setAuthentication(authentication);

        Merchant merchant = mock(Merchant.class);
        when(merchant.getBusinessName()).thenReturn("Manju Electronics");

        when(merchantRepository.findByUserId(4L))
                .thenReturn(Optional.of(merchant));

        WalletTransaction transaction = mock(WalletTransaction.class);

        User sender = mock(User.class);
        when(sender.getEmail()).thenReturn("customer@gmail.com");

        when(transaction.getReferenceNumber()).thenReturn("TXN-123");
        when(transaction.getSender()).thenReturn(sender);
        when(transaction.getAmount()).thenReturn(new BigDecimal("1000"));
        when(transaction.getCurrency()).thenReturn("INR");
        when(transaction.getStatus()).thenReturn(null);
        when(transaction.getCreatedAt()).thenReturn(LocalDateTime.now());

        Pageable pageable = PageRequest.of(0, 10);

        Page<WalletTransaction> transactionPage =
                new PageImpl<>(List.of(transaction), pageable, 1);

        when(walletTransactionRepository.getMerchantStatement(
                eq(4L), any(LocalDateTime.class),
                any(LocalDateTime.class), eq(pageable)))
                .thenReturn(transactionPage);

        Page<?> result = merchantService.getMerchantStatement(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 30),
                pageable
        );

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());

        verify(merchantRepository).findByUserId(4L);
        verify(walletTransactionRepository).getMerchantStatement(
                eq(4L), any(LocalDateTime.class),
                any(LocalDateTime.class), eq(pageable));
    }

    @Test
    void getMerchantStatement_MerchantNotFound() {

        User user = mock(User.class);
        when(user.getId()).thenReturn(4L);

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(user, null);

        SecurityContextHolder.getContext().setAuthentication(authentication);

        when(merchantRepository.findByUserId(4L))
                .thenReturn(Optional.empty());

        Pageable pageable = PageRequest.of(0, 10);

        assertThrows(RuntimeException.class, () ->
                merchantService.getMerchantStatement(
                        LocalDate.of(2026, 12, 1),
                        LocalDate.of(2026, 12, 30),
                        pageable
                )
        );

        verifyNoInteractions(walletTransactionRepository);
    }
}
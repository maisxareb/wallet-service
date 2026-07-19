package com.walletservice.service;

import com.walletservice.dto.WalletOperationRequest;
import com.walletservice.dto.WalletResponse;
import com.walletservice.entity.Wallet;
import com.walletservice.exception.InsufficientFundsException;
import com.walletservice.repository.WalletRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private WalletService walletService;

    @Test
    void processOperation_Deposit_Success() {
        UUID walletId = UUID.randomUUID();
        Wallet wallet = Wallet.builder()
                .walletId(walletId)
                .balance(new BigDecimal("1000.00"))
                .version(0L)
                .build();

        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(WalletOperationRequest.OperationType.DEPOSIT)
                .amount(new BigDecimal("500.00"))
                .build();

        when(walletRepository.findByWalletIdWithLock(walletId))
                .thenReturn(Optional.of(wallet));
        when(walletRepository.saveAndFlush(any(Wallet.class)))
                .thenReturn(wallet);
        doNothing().when(entityManager).refresh(any(Wallet.class));

        WalletResponse response = walletService.processOperation(request);

        assertEquals(walletId, response.getWalletId());
        assertEquals(new BigDecimal("1500.00"), response.getBalance());
        assertEquals("SUCCESS", response.getStatus());
        verify(walletRepository).saveAndFlush(any(Wallet.class));
        verify(entityManager).refresh(any(Wallet.class));
    }

    @Test
    void processOperation_WalletNotFound_ThrowsException() {
        UUID walletId = UUID.randomUUID();
        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(WalletOperationRequest.OperationType.DEPOSIT)
                .amount(new BigDecimal("100.00"))
                .build();

        when(walletRepository.findByWalletIdWithLock(walletId))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> walletService.processOperation(request));

        verify(entityManager, never()).refresh(any(Wallet.class));
    }

    @Test
    void processOperation_Withdraw_InsufficientFunds_ThrowsException() {
        UUID walletId = UUID.randomUUID();
        Wallet wallet = Wallet.builder()
                .walletId(walletId)
                .balance(new BigDecimal("100.00"))
                .version(0L)
                .build();

        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(WalletOperationRequest.OperationType.WITHDRAW)
                .amount(new BigDecimal("200.00"))
                .build();

        when(walletRepository.findByWalletIdWithLock(walletId))
                .thenReturn(Optional.of(wallet));

        assertThrows(InsufficientFundsException.class,
                () -> walletService.processOperation(request));

        verify(entityManager, never()).refresh(any(Wallet.class));
    }

    @Test
    void processOperation_Withdraw_Success() {
        UUID walletId = UUID.randomUUID();
        Wallet wallet = Wallet.builder()
                .walletId(walletId)
                .balance(new BigDecimal("1000.00"))
                .version(0L)
                .build();

        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(WalletOperationRequest.OperationType.WITHDRAW)
                .amount(new BigDecimal("300.00"))
                .build();

        when(walletRepository.findByWalletIdWithLock(walletId))
                .thenReturn(Optional.of(wallet));
        when(walletRepository.saveAndFlush(any(Wallet.class)))
                .thenReturn(wallet);
        doNothing().when(entityManager).refresh(any(Wallet.class));

        WalletResponse response = walletService.processOperation(request);

        assertEquals(walletId, response.getWalletId());
        assertEquals(new BigDecimal("700.00"), response.getBalance());
        assertEquals("SUCCESS", response.getStatus());
        verify(walletRepository).saveAndFlush(any(Wallet.class));
        verify(entityManager).refresh(any(Wallet.class));
    }

    @Test
    void processOperation_WithOptimisticLockingFailure_ThrowsException() {
        UUID walletId = UUID.randomUUID();
        Wallet wallet = Wallet.builder()
                .walletId(walletId)
                .balance(new BigDecimal("1000.00"))
                .version(0L)
                .build();

        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(WalletOperationRequest.OperationType.DEPOSIT)
                .amount(new BigDecimal("100.00"))
                .build();

        when(walletRepository.findByWalletIdWithLock(walletId))
                .thenReturn(Optional.of(wallet));
        when(walletRepository.saveAndFlush(any(Wallet.class)))
                .thenThrow(new OptimisticLockingFailureException("Optimistic lock exception"));

        assertThrows(OptimisticLockingFailureException.class,
                () -> walletService.processOperation(request));

        verify(entityManager, never()).refresh(any(Wallet.class));
    }

    @Test
    void getBalance_Success() {
        UUID walletId = UUID.randomUUID();
        Wallet wallet = Wallet.builder()
                .walletId(walletId)
                .balance(new BigDecimal("1500.00"))
                .version(0L)
                .build();

        when(walletRepository.findByWalletId(walletId))
                .thenReturn(Optional.of(wallet));

        WalletResponse response = walletService.getBalance(walletId);

        assertEquals(walletId, response.getWalletId());
        assertEquals(new BigDecimal("1500.00"), response.getBalance());
        assertEquals("SUCCESS", response.getStatus());
        verify(walletRepository).findByWalletId(walletId);
    }

    @Test
    void getBalance_WalletNotFound_ThrowsException() {
        UUID walletId = UUID.randomUUID();

        when(walletRepository.findByWalletId(walletId))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> walletService.getBalance(walletId));
    }
}
package com.walletservice.service;

import com.walletservice.dto.WalletOperationRequest;
import com.walletservice.dto.WalletResponse;
import com.walletservice.entity.Wallet;
import com.walletservice.exception.InsufficientFundsException;
import com.walletservice.repository.WalletRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.StaleStateException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final EntityManager entityManager;

    @Transactional(
            isolation = Isolation.READ_COMMITTED,
            propagation = Propagation.REQUIRES_NEW,
            timeout = 10
    )
    @Retryable(
            retryFor = {
                    OptimisticLockingFailureException.class,
                    StaleStateException.class
            },
            maxAttempts = 3,
            backoff = @Backoff(
                    delay = 50,
                    multiplier = 2,
                    maxDelay = 200
            )
    )
    public WalletResponse processOperation(WalletOperationRequest request) {
        log.debug("Обработка операции {} для кошелька: {}, сумма: {}",
                request.getOperationType(), request.getWalletId(), request.getAmount());

        Wallet wallet = walletRepository
                .findByWalletIdWithLock(request.getWalletId())
                .orElseThrow(() -> {
                    log.error("Кошелек не найден: {}", request.getWalletId());
                    return new EntityNotFoundException(
                            "Кошелек не найден с ID: " + request.getWalletId());
                });

        BigDecimal currentBalance = wallet.getBalance();
        BigDecimal operationAmount = request.getAmount();

        switch (request.getOperationType()) {
            case DEPOSIT:
                BigDecimal newBalanceAfterDeposit = currentBalance.add(operationAmount);
                wallet.setBalance(newBalanceAfterDeposit);
                log.info("Пополнение кошелька {} на сумму {}. Баланс изменен: {} -> {}",
                        request.getWalletId(), operationAmount,
                        currentBalance, newBalanceAfterDeposit);
                break;

            case WITHDRAW:
                validateSufficientFunds(wallet, operationAmount);
                BigDecimal newBalanceAfterWithdraw = currentBalance.subtract(operationAmount);
                wallet.setBalance(newBalanceAfterWithdraw);
                log.info("Снятие {} с кошелька {}. Баланс изменен: {} -> {}",
                        operationAmount, request.getWalletId(),
                        currentBalance, newBalanceAfterWithdraw);
                break;

            default:
                throw new IllegalArgumentException(
                        "Неподдерживаемый тип операции: " + request.getOperationType());
        }

        try {
            wallet = walletRepository.saveAndFlush(wallet);
            entityManager.refresh(wallet);
        } catch (OptimisticLockingFailureException e) {
            log.warn("Исключение оптимистичной блокировки для кошелька: {}, повторная попытка...",
                    request.getWalletId());
            throw e;
        }

        return WalletResponse.success(
                wallet.getWalletId(),
                wallet.getBalance(),
                String.format("Операция %s успешно выполнена",
                        request.getOperationType())
        );
    }

    @Transactional(readOnly = true, timeout = 5)
    public WalletResponse getBalance(UUID walletId) {
        log.debug("Получение баланса для кошелька: {}", walletId);

        Wallet wallet = walletRepository
                .findByWalletId(walletId)
                .orElseThrow(() -> {
                    log.error("Кошелек не найден: {}", walletId);
                    return new EntityNotFoundException("Кошелек не найден с ID: " + walletId);
                });

        return WalletResponse.success(
                wallet.getWalletId(),
                wallet.getBalance(),
                "Баланс успешно получен"
        );
    }

    private void validateSufficientFunds(Wallet wallet, BigDecimal amount) {
        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(
                    wallet.getWalletId(),
                    amount,
                    wallet.getBalance()
            );
        }
    }
}
package com.walletservice.exception;

import java.math.BigDecimal;
import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {

    private final UUID walletId;
    private final BigDecimal required;
    private final BigDecimal available;

    public InsufficientFundsException(UUID walletId, BigDecimal required, BigDecimal available) {
        super(String.format("Недостаточно средств в кошельке %s. Требуется: %s, Доступно: %s",
                walletId, required, available));
        this.walletId = walletId;
        this.required = required;
        this.available = available;
    }

    public InsufficientFundsException(String message) {
        super(message);
        this.walletId = null;
        this.required = null;
        this.available = null;
    }

    public UUID getWalletId() {
        return walletId;
    }

    public BigDecimal getRequired() {
        return required;
    }

    public BigDecimal getAvailable() {
        return available;
    }
}
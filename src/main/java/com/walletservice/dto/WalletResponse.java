package com.walletservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WalletResponse {

    private UUID walletId;
    private BigDecimal balance;
    private String message;
    private String operationType;
    private BigDecimal amount;
    private LocalDateTime timestamp;
    private String status;

    public WalletResponse(UUID walletId, BigDecimal balance, String message) {
        this.walletId = walletId;
        this.balance = balance;
        this.message = message;
        this.timestamp = LocalDateTime.now();
        this.status = "SUCCESS";
    }

    public static WalletResponse success(UUID walletId, BigDecimal balance, String message) {
        return WalletResponse.builder()
                .walletId(walletId)
                .balance(balance)
                .message(message)
                .timestamp(LocalDateTime.now())
                .status("SUCCESS")
                .build();
    }

    public static WalletResponse error(UUID walletId, String message) {
        return WalletResponse.builder()
                .walletId(walletId)
                .message(message)
                .timestamp(LocalDateTime.now())
                .status("ERROR")
                .build();
    }
}
package com.walletservice.controller;

import com.walletservice.dto.WalletOperationRequest;
import com.walletservice.dto.WalletResponse;
import com.walletservice.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class WalletController {

    private final WalletService walletService;

    @PostMapping(
            value = "/wallet",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<WalletResponse> processWalletOperation(
            @Valid @RequestBody WalletOperationRequest request) {

        log.info("Получен запрос на операцию с кошельком: walletId={}, операция={}, сумма={}",
                request.getWalletId(), request.getOperationType(), request.getAmount());

        WalletResponse response = walletService.processOperation(request);

        log.info("Операция с кошельком успешно выполнена: walletId={}, новый баланс={}",
                response.getWalletId(), response.getBalance());

        return ResponseEntity.ok(response);
    }

    @GetMapping(
            value = "/wallets/{walletId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<WalletResponse> getWalletBalance(
            @PathVariable UUID walletId) {

        log.info("Получен запрос баланса для кошелька: {}", walletId);

        WalletResponse response = walletService.getBalance(walletId);

        log.info("Баланс получен для кошелька: {}, баланс={}",
                response.getWalletId(), response.getBalance());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Сервис кошельков работает");
    }
}
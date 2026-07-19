package com.walletservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.walletservice.dto.WalletOperationRequest;
import com.walletservice.dto.WalletResponse;
import com.walletservice.service.WalletService;
import org.junit.jupiter.api.Test;
import com.walletservice.exception.InsufficientFundsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WalletController.class)
class WalletControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private WalletService walletService;

    @Test
    void processDeposit_ShouldReturnSuccess() throws Exception {
        UUID walletId = UUID.randomUUID();
        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(WalletOperationRequest.OperationType.DEPOSIT)
                .amount(new BigDecimal("100.00"))
                .build();

        WalletResponse response = WalletResponse.success(
                walletId,
                new BigDecimal("1100.00"),
                "DEPOSIT operation completed successfully"
        );

        when(walletService.processOperation(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(walletId.toString()))
                .andExpect(jsonPath("$.balance").value(1100.00))
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    void processWithdraw_InsufficientFunds_ShouldReturnBadRequest() throws Exception {
        UUID walletId = UUID.randomUUID();
        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(WalletOperationRequest.OperationType.WITHDRAW)
                .amount(new BigDecimal("999999.00"))
                .build();

        when(walletService.processOperation(any()))
                .thenThrow(new InsufficientFundsException(walletId,
                        new BigDecimal("999999.00"),
                        new BigDecimal("1000.00")));

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERROR"));
    }
}
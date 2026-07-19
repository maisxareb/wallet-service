package com.walletservice.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletOperationRequest {

    @NotNull(message = "Wallet ID is required")
    @JsonProperty("walletId")
    private UUID walletId;

    @NotNull(message = "Operation type is required")
    @JsonProperty("operationType")
    private OperationType operationType;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    @Digits(integer = 17, fraction = 2, message = "Amount must have up to 2 decimal places")
    @JsonProperty("amount")
    private BigDecimal amount;

    public enum OperationType {
        DEPOSIT("DEPOSIT"),
        WITHDRAW("WITHDRAW");

        private final String value;

        OperationType(String value) {
            this.value = value;
        }

        @JsonValue
        public String getValue() {
            return value;
        }

        @JsonCreator
        public static OperationType fromValue(String value) {
            for (OperationType type : OperationType.values()) {
                if (type.value.equalsIgnoreCase(value)) {
                    return type;
                }
            }
            throw new IllegalArgumentException("Invalid operation type: " + value +
                    ". Allowed values: DEPOSIT, WITHDRAW");
        }
    }
}
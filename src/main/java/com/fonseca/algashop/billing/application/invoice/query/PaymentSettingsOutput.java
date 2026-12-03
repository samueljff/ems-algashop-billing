package com.fonseca.algashop.billing.application.invoice.query;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fonseca.algashop.billing.domain.model.invoice.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PaymentSettingsOutput {
    private UUID id;
    private UUID creditCardId;
    private String gatewayCode;
    @JsonProperty("method")
    private PaymentMethod paymentMethod;
}

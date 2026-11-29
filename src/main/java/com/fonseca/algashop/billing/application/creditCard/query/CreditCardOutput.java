package com.fonseca.algashop.billing.application.creditCard.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditCardOutput {
    private UUID id;
    private OffsetDateTime createdAt;
    private String lastNumbers;
    private Integer expMonth;
    private Integer expYear;
    private String brand;
}

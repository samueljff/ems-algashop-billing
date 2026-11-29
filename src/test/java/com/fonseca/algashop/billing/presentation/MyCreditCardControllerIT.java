package com.fonseca.algashop.billing.presentation;

import com.fonseca.algashop.billing.application.creditCard.management.CreditCardManagementService;
import com.fonseca.algashop.billing.application.creditCard.management.TokenizedCreditCardInput;
import com.fonseca.algashop.billing.application.creditCard.query.CreditCardOutput;
import com.fonseca.algashop.billing.application.creditCard.query.CreditCardQueryService;
import com.fonseca.algashop.billing.domain.model.creditcard.CreditCard;
import com.fonseca.algashop.billing.domain.model.creditcard.CreditCardNotFoundException;
import com.fonseca.algashop.billing.domain.model.creditcard.CreditCardTestDataBuilder;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MyCreditCardControllerIT extends AbstractPresentationIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreditCardManagementService creditCardManagementService;

    @MockitoBean
    private CreditCardQueryService creditCardQueryService;

    @Test
    void shouldRegisterCreditCardWhenAuthenticatedCustomer() throws Exception {
        UUID customerId = UUID.randomUUID();
        CreditCard creditCard = CreditCardTestDataBuilder.aCreditCard()
            .customerId(customerId)
            .build();

        Mockito.when(creditCardManagementService.register(any(TokenizedCreditCardInput.class)))
            .thenReturn(creditCard.getId());
        Mockito.when(creditCardQueryService.findOne(customerId, creditCard.getId()))
            .thenReturn(toOutput(creditCard));

        String json = """
            {
              "tokenizedCard": "tok_visa_123456"
            }
            """;

        mockMvc.perform(post("/api/v1/customers/me/credit-cards")
                .with(authenticatedAs(
                    customerId,
                    ROLE_CUSTOMER,
                    SCOPE_CREDIT_CARDS_WRITE
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(creditCard.getId().toString()))
            .andExpect(jsonPath("$.lastNumbers").value(creditCard.getLastNumbers()))
            .andExpect(jsonPath("$.brand").value(creditCard.getBrand()));
    }

    @Test
    void shouldReturnForbiddenWhenNonCustomerTriesToRegisterCreditCard() throws Exception {
        UUID managerId = UUID.randomUUID();

        String json = """
            {
              "tokenizedCard": "tok_visa_123456"
            }
            """;

        mockMvc.perform(post("/api/v1/customers/me/credit-cards")
                .with(authenticatedAs(
                    managerId,
                    ROLE_MANAGER,
                    SCOPE_CREDIT_CARDS_WRITE
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnBadRequestWhenRegisteringCreditCardWithInvalidData() throws Exception {
        UUID customerId = UUID.randomUUID();

        String json = """
            {
              "tokenizedCard": ""
            }
            """;

        mockMvc.perform(post("/api/v1/customers/me/credit-cards")
                .with(authenticatedAs(
                    customerId,
                    ROLE_CUSTOMER,
                    SCOPE_CREDIT_CARDS_WRITE
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldFindAllCreditCardsWhenAuthenticatedCustomer() throws Exception {
        UUID customerId = UUID.randomUUID();

        CreditCard card1 = CreditCardTestDataBuilder.aCreditCard()
            .customerId(customerId)
            .build();

        CreditCard card2 = CreditCardTestDataBuilder.aCreditCard()
            .customerId(customerId)
            .lastNumbers("5678")
            .brand("Mastercard")
            .build();

        Mockito.when(creditCardQueryService.findByCustomer(customerId))
            .thenReturn(List.of(toOutput(card1), toOutput(card2)));

        mockMvc.perform(get("/api/v1/customers/me/credit-cards")
                .with(authenticatedAs(
                    customerId,
                    ROLE_CUSTOMER,
                    SCOPE_CREDIT_CARDS_READ
                )))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void shouldFindCreditCardByIdWhenAuthenticatedCustomer() throws Exception {
        UUID customerId = UUID.randomUUID();
        CreditCard creditCard = CreditCardTestDataBuilder.aCreditCard()
            .customerId(customerId)
            .build();

        Mockito.when(creditCardQueryService.findOne(customerId, creditCard.getId()))
            .thenReturn(toOutput(creditCard));

        mockMvc.perform(get("/api/v1/customers/me/credit-cards/{creditCardId}", creditCard.getId())
                .with(authenticatedAs(
                    customerId,
                    ROLE_CUSTOMER,
                    SCOPE_CREDIT_CARDS_READ
                )))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(creditCard.getId().toString()))
            .andExpect(jsonPath("$.lastNumbers").value(creditCard.getLastNumbers()))
            .andExpect(jsonPath("$.brand").value(creditCard.getBrand()));
    }

    @Test
    void shouldReturnUnprocessableEntityWhenCreditCardDoesNotExist() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID creditCardId = UUID.randomUUID();

        Mockito.when(creditCardQueryService.findOne(customerId, creditCardId))
            .thenThrow(new CreditCardNotFoundException(customerId.toString()));

        mockMvc.perform(get("/api/v1/customers/me/credit-cards/{creditCardId}", creditCardId)
                .with(authenticatedAs(
                    customerId,
                    ROLE_CUSTOMER,
                    SCOPE_CREDIT_CARDS_READ
                )))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shouldReturnForbiddenWhenNonCustomerTriesToFindCreditCards() throws Exception {
        UUID managerId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/customers/me/credit-cards")
                .with(authenticatedAs(
                    managerId,
                    ROLE_MANAGER,
                    SCOPE_CREDIT_CARDS_READ
                )))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldDeleteCreditCardWhenAuthenticatedCustomer() throws Exception {
        UUID customerId = UUID.randomUUID();
        CreditCard creditCard = CreditCardTestDataBuilder.aCreditCard()
            .customerId(customerId)
            .build();

        mockMvc.perform(delete("/api/v1/customers/me/credit-cards/{creditCardId}", creditCard.getId())
                .with(authenticatedAs(
                    customerId,
                    ROLE_CUSTOMER,
                    SCOPE_CREDIT_CARDS_WRITE
                )))
            .andExpect(status().isNoContent());

        Mockito.verify(creditCardManagementService).delete(customerId, creditCard.getId());
    }

    @Test
    void shouldReturnUnprocessableEntityWhenTryingToDeleteNonExistentCreditCard() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID creditCardId = UUID.randomUUID();

        Mockito.doThrow(new CreditCardNotFoundException(customerId.toString()))
            .when(creditCardManagementService).delete(customerId, creditCardId);

        mockMvc.perform(delete("/api/v1/customers/me/credit-cards/{creditCardId}", creditCardId)
                .with(authenticatedAs(
                    customerId,
                    ROLE_CUSTOMER,
                    SCOPE_CREDIT_CARDS_WRITE
                )))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/customers/me/credit-cards"))
            .andExpect(status().isUnauthorized());
    }

    private CreditCardOutput toOutput(CreditCard creditCard) {
        return CreditCardOutput.builder()
            .id(creditCard.getId())
            .lastNumbers(creditCard.getLastNumbers())
            .brand(creditCard.getBrand())
            .expMonth(creditCard.getExpMonth())
            .expYear(creditCard.getExpYear())
            .build();
    }
}

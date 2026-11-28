package com.fonseca.algashop.billing.presentation;

import com.fonseca.algashop.billing.domain.model.InvoiceTestDataBuilder;
import com.fonseca.algashop.billing.domain.model.invoice.Invoice;
import com.fonseca.algashop.billing.domain.model.invoice.InvoiceRepository;
import com.fonseca.algashop.billing.domain.model.invoice.PaymentMethod;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MyInvoiceControllerIT extends AbstractPresentationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Test
    void shouldFindInvoiceByOrderWhenAuthenticatedCustomer() throws Exception {
        UUID customerId = UUID.randomUUID();
        Invoice invoice = createInvoice(customerId);

        mockMvc.perform(get("/api/v1/customers/me/orders/{orderId}/invoice", invoice.getOrderId())
                .with(authenticatedAs(
                    customerId,
                    ROLE_CUSTOMER,
                    SCOPE_INVOICES_READ
                )))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(invoice.getId().toString()))
            .andExpect(jsonPath("$.orderId").value(invoice.getOrderId()))
            .andExpect(jsonPath("$.status").value(invoice.getStatus().name()));
    }

    @Test
    void shouldReturnUnprocessableEntityWhenInvoiceBelongsToAnotherCustomer() throws Exception {
        UUID ownerCustomerId = UUID.randomUUID();
        UUID anotherCustomerId = UUID.randomUUID();
        Invoice invoice = createInvoice(ownerCustomerId);

        mockMvc.perform(get("/api/v1/customers/me/orders/{orderId}/invoice", invoice.getOrderId())
                .with(authenticatedAs(
                    anotherCustomerId,
                    ROLE_CUSTOMER,
                    SCOPE_INVOICES_READ
                )))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shouldReturnForbiddenWhenNonCustomerTriesToFindOwnInvoice() throws Exception {
        UUID managerId = UUID.randomUUID();
        Invoice invoice = createInvoice(managerId);

        mockMvc.perform(get("/api/v1/customers/me/orders/{orderId}/invoice", invoice.getOrderId())
                .with(authenticatedAs(
                    managerId,
                    ROLE_MANAGER,
                    SCOPE_INVOICES_READ
                )))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerWithoutReadScopeTriesToFindOwnInvoice() throws Exception {
        UUID customerId = UUID.randomUUID();
        Invoice invoice = createInvoice(customerId);

        mockMvc.perform(get("/api/v1/customers/me/orders/{orderId}/invoice", invoice.getOrderId())
                .with(authenticatedAs(
                    customerId,
                    ROLE_CUSTOMER
                )))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/customers/me/orders/{orderId}/invoice", "order-123"))
            .andExpect(status().isUnauthorized());
    }

    private Invoice createInvoice(UUID customerId) {
        Invoice invoice = InvoiceTestDataBuilder.anInvoice()
            .customerId(customerId)
            .build();
        invoice.changePaymentSettings(PaymentMethod.GATEWAY_BALANCE, null);
        return invoiceRepository.saveAndFlush(invoice);
    }
}

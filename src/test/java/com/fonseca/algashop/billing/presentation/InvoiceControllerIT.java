package com.fonseca.algashop.billing.presentation;

import com.fonseca.algashop.billing.application.invoice.management.GenerateInvoiceInput;
import com.fonseca.algashop.billing.application.invoice.management.GenerateInvoiceInputTestDataBuilder;
import com.fonseca.algashop.billing.application.invoice.management.PaymentSettingsInput;
import com.fonseca.algashop.billing.domain.model.InvoiceTestDataBuilder;
import com.fonseca.algashop.billing.domain.model.invoice.Invoice;
import com.fonseca.algashop.billing.domain.model.invoice.InvoiceRepository;
import com.fonseca.algashop.billing.domain.model.invoice.PaymentMethod;
import com.fonseca.algashop.billing.domain.model.invoice.payment.Payment;
import com.fonseca.algashop.billing.domain.model.invoice.payment.PaymentGatewayService;
import com.fonseca.algashop.billing.domain.model.invoice.payment.PaymentRequest;
import com.fonseca.algashop.billing.domain.model.invoice.payment.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class InvoiceControllerIT extends AbstractPresentationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @MockitoBean
    private PaymentGatewayService paymentGatewayService;

    @Test
    void shouldGenerateInvoiceWhenAuthenticatedAsMachine() throws Exception {
        String orderId = "01226N0693HDA";

        GenerateInvoiceInput input = GenerateInvoiceInputTestDataBuilder.anInput()
            .orderId(orderId)
            .paymentSettings(
                PaymentSettingsInput.builder()
                    .method(PaymentMethod.GATEWAY_BALANCE)
                    .build()
            )
            .build();

        Mockito.when(paymentGatewayService.capture(any(PaymentRequest.class)))
            .thenAnswer(invocation -> {
                PaymentRequest request = invocation.getArgument(0);
                return Payment.builder()
                    .gateWayCode("gw-12345")
                    .invoiceId(request.getInvoiceId())
                    .method(PaymentMethod.GATEWAY_BALANCE)
                    .status(PaymentStatus.PAID)
                    .build();
            });

        mockMvc.perform(post("/api/v1/orders/{orderId}/invoice", orderId)
                .with(authenticatedAsMachine(
                    "algashop-web-app",
                    SCOPE_INVOICES_WRITE
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isCreated())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.orderId").value(orderId))
            .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void shouldReturnForbiddenWhenHumanUserTriesToGenerateInvoice() throws Exception {
        UUID managerId = UUID.randomUUID();
        String orderId = "01226N0693HDA";

        GenerateInvoiceInput input = GenerateInvoiceInputTestDataBuilder.anInput()
            .orderId(orderId)
            .paymentSettings(
                PaymentSettingsInput.builder()
                    .method(PaymentMethod.GATEWAY_BALANCE)
                    .build()
            )
            .build();

        mockMvc.perform(post("/api/v1/orders/{orderId}/invoice", orderId)
                .with(authenticatedAs(
                    managerId,
                    ROLE_MANAGER,
                    SCOPE_INVOICES_WRITE
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnBadRequestWhenGeneratingInvoiceWithInvalidData() throws Exception {
        GenerateInvoiceInput invalidInput = GenerateInvoiceInput.builder().build();

        mockMvc.perform(post("/api/v1/orders/{orderId}/invoice", "01226N0693HDA")
                .with(authenticatedAsMachine(
                    "algashop-orders-service",
                    SCOPE_INVOICES_WRITE
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidInput)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldFindInvoiceByOrderWhenManagerOnAdminRoute() throws Exception {
        UUID managerId = UUID.randomUUID();
        Invoice invoice = createInvoice(UUID.randomUUID());

        mockMvc.perform(get("/api/v1/orders/{orderId}/invoice", invoice.getOrderId())
                .with(authenticatedAs(
                    managerId,
                    ROLE_MANAGER,
                    SCOPE_INVOICES_READ
                )))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(invoice.getId().toString()))
            .andExpect(jsonPath("$.orderId").value(invoice.getOrderId()))
            .andExpect(jsonPath("$.status").value(invoice.getStatus().name()));
    }

    @Test
    void shouldFindInvoiceByOrderWhenOperatorOnAdminRoute() throws Exception {
        UUID managerId = UUID.randomUUID();
        Invoice invoice = createInvoice(UUID.randomUUID());

        mockMvc.perform(get("/api/v1/orders/{orderId}/invoice", invoice.getOrderId())
                .with(authenticatedAs(
                    managerId,
                    ROLE_OPERATOR,
                    SCOPE_INVOICES_READ
                )))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(invoice.getId().toString()))
            .andExpect(jsonPath("$.orderId").value(invoice.getOrderId()))
            .andExpect(jsonPath("$.status").value(invoice.getStatus().name()));
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToFindInvoiceOnAdminRoute() throws Exception {
        UUID customerId = UUID.randomUUID();
        Invoice invoice = createInvoice(customerId);

        mockMvc.perform(get("/api/v1/orders/{orderId}/invoice", invoice.getOrderId())
                .with(authenticatedAs(
                    customerId,
                    ROLE_CUSTOMER,
                    SCOPE_INVOICES_READ
                )))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnUnprocessableEntityWhenInvoiceDoesNotExist() throws Exception {
        UUID managerId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/orders/{orderId}/invoice", "non-existent-order")
                .with(authenticatedAs(
                    managerId,
                    ROLE_MANAGER,
                    SCOPE_INVOICES_READ
                )))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/orders/{orderId}/invoice", "01226N0693HDA"))
            .andExpect(status().isUnauthorized());
    }

    private Invoice createInvoice(UUID customerId) {
        Invoice invoice = InvoiceTestDataBuilder.anInvoice()
            .customerId(customerId)
            .paymentSettings(PaymentMethod.GATEWAY_BALANCE, null)
            .build();
        return invoiceRepository.saveAndFlush(invoice);
    }
}

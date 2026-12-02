package com.ecommerce.payment.payment.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.common.security.SecuritySupportAutoConfiguration;
import com.ecommerce.common.security.servlet.ServletSecuritySupportAutoConfiguration;
import com.ecommerce.common.security.test.TestJwtFactory;
import com.ecommerce.payment.payment.application.PaymentApplicationService;
import com.ecommerce.payment.payment.domain.PaymentIntent;
import com.ecommerce.payment.shared.configuration.SecurityConfig;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PaymentController.class)
@Import(SecurityConfig.class)
@ImportAutoConfiguration({SecuritySupportAutoConfiguration.class, ServletSecuritySupportAutoConfiguration.class})
@ActiveProfiles("test")
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentApplicationService paymentService;

    @Test
    void rejectsUnauthenticatedPaymentLookupWithRfc9457() throws Exception {
        mockMvc.perform(get("/api/v1/payments/pay-1"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    void allowsCustomerRoleToFetchPaymentSummary() throws Exception {
        PaymentIntent intent = new PaymentIntent("pay-1", "ord-1", new BigDecimal("75.00"), "USD");
        when(paymentService.findPayment("pay-1")).thenReturn(Optional.of(intent));

        mockMvc.perform(get("/api/v1/payments/pay-1")
                        .with(TestJwtFactory.customerRequest("cust-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value("pay-1"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }
}

package com.ecommerce.order.checkout.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.common.security.test.TestJwtFactory;
import com.ecommerce.order.checkout.application.OrderCheckoutService;
import com.ecommerce.order.checkout.domain.OrderAggregate;
import com.ecommerce.order.shared.configuration.SecurityConfig;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderCheckoutService orderService;

    @Test
    void deniesCustomerAccessingAnotherCustomersOrder() throws Exception {
        OrderAggregate otherOrder = new OrderAggregate("ord-9", "cust-owner", new BigDecimal("25.00"), "USD");
        when(orderService.findOrder("ord-9")).thenReturn(Optional.of(otherOrder));

        mockMvc.perform(get("/api/v1/orders/ord-9")
                        .with(TestJwtFactory.customerRequest("cust-other")))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsCustomerAccessingOwnOrder() throws Exception {
        OrderAggregate ownOrder = new OrderAggregate("ord-9", "cust-owner", new BigDecimal("25.00"), "USD");
        when(orderService.findOrder("ord-9")).thenReturn(Optional.of(ownOrder));

        mockMvc.perform(get("/api/v1/orders/ord-9")
                        .with(TestJwtFactory.customerRequest("cust-owner")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value("ord-9"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }
}

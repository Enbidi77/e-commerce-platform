package com.ecommerce.catalog.product.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.catalog.product.application.ProductCatalogService;
import com.ecommerce.catalog.shared.configuration.SecurityConfig;
import com.ecommerce.common.security.SecuritySupportAutoConfiguration;
import com.ecommerce.common.security.servlet.ServletSecuritySupportAutoConfiguration;
import com.ecommerce.common.security.test.TestJwtFactory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
@ImportAutoConfiguration({SecuritySupportAutoConfiguration.class, ServletSecuritySupportAutoConfiguration.class})
@ActiveProfiles("test")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductCatalogService catalogService;

    @Test
    void allowsPublicProductReads() throws Exception {
        when(catalogService.listProducts()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsUnauthenticatedSellerWriteActionWithRfc9457() throws Exception {
        mockMvc.perform(post("/api/v1/products/validate-access"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    void deniesCustomerFromSellerWriteAction() throws Exception {
        mockMvc.perform(post("/api/v1/products/validate-access")
                        .with(TestJwtFactory.customerRequest("cust-1")))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsSellerWriteAction() throws Exception {
        mockMvc.perform(post("/api/v1/products/validate-access")
                        .with(TestJwtFactory.sellerRequest("seller-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("seller-write-authorized"));
    }
}

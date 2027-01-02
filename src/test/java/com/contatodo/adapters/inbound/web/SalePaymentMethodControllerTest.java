package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.response.PaymentMethodResponse;
import com.contatodo.application.services.PaymentMethodService;
import com.contatodo.infrastructure.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice tests for {@link SalePaymentMethodController} verifying routing and payload shape.
 */
@WebMvcTest(SalePaymentMethodController.class)
@AutoConfigureMockMvc(addFilters = false)
class SalePaymentMethodControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentMethodService paymentMethodService;

    @MockBean
    private JwtService jwtService;

    @Test
    void getActivePaymentMethodsReturnsOkWithEnvelope() throws Exception {
        when(paymentMethodService.getActivePaymentMethods(any())).thenReturn(List.of(paymentMethodResponse()));

        mockMvc.perform(get("/payment-methods/active").param("companyOid", "c1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Success."))
                .andExpect(jsonPath("$.data[0].id").value("pm1"))
                .andExpect(jsonPath("$.data[0].name").value("Cash"))
                .andExpect(jsonPath("$.data[0].isActive").value(true))
                .andExpect(jsonPath("$.data[0].isDeleted").value(false));
    }

    private PaymentMethodResponse paymentMethodResponse() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        PaymentMethodResponse response = new PaymentMethodResponse();
        response.setId("pm1");
        response.setName("Cash");
        response.setDescription("Cash payment");
        response.setCompanyOid("c1");
        response.setCreatedDate(createdDate);
        response.setUpdatedDate(createdDate);
        response.setByUserOid("u1");
        response.setIsDeleted(false);
        response.setIsActive(true);
        response.setIsDefault(false);
        return response;
    }
}

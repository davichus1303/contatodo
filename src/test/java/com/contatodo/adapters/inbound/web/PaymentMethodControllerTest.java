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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice tests for {@link PaymentMethodController} verifying routing and payload shape.
 */
@WebMvcTest(PaymentMethodController.class)
@AutoConfigureMockMvc(addFilters = false)
class PaymentMethodControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentMethodService paymentMethodService;

    @MockBean
    private JwtService jwtService;

    @Test
    void getPaymentMethodsReturnsOkWithEnvelope() throws Exception {
        when(paymentMethodService.getPaymentMethods(any())).thenReturn(List.of(paymentMethodResponse()));

        mockMvc.perform(get("/payment-methods").param("companyOid", "c1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Success."))
                .andExpect(jsonPath("$.data[0].id").value("pm1"))
                .andExpect(jsonPath("$.data[0].name").value("Cash"))
                .andExpect(jsonPath("$.data[0].description").value("Cash payment"))
                .andExpect(jsonPath("$.data[0].companyOid").value("c1"))
                .andExpect(jsonPath("$.data[0].byUserOid").value("u1"))
                .andExpect(jsonPath("$.data[0].isDeleted").value(false))
                .andExpect(jsonPath("$.data[0].isActive").value(true))
                .andExpect(jsonPath("$.data[0].isDefault").value(true));
    }

    @Test
    void createPaymentMethodReturnsOkWithEnvelope() throws Exception {
        when(paymentMethodService.createPaymentMethod(any())).thenReturn(paymentMethodResponse());

        mockMvc.perform(post("/payment-method")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cash\",\"description\":\"Cash payment\",\"companyOid\":\"c1\",\"isDefault\":true}")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Payment method created successfully."))
                .andExpect(jsonPath("$.data.name").value("Cash"))
                .andExpect(jsonPath("$.data.companyOid").value("c1"))
                .andExpect(jsonPath("$.data.isDefault").value(true));
    }

    @Test
    void updatePaymentMethodReturnsOkWithEnvelope() throws Exception {
        when(paymentMethodService.updatePaymentMethod(anyString(), any(), any())).thenReturn(paymentMethodResponse());

        mockMvc.perform(put("/payment-method/pm1")
                        .param("companyOid", "c1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cash\",\"description\":\"Cash payment\",\"companyOid\":\"c1\",\"isActive\":true}")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Payment method updated successfully."))
                .andExpect(jsonPath("$.data.id").value("pm1"))
                .andExpect(jsonPath("$.data.name").value("Cash"));
    }

    @Test
    void deletePaymentMethodReturnsOkWithoutData() throws Exception {
        mockMvc.perform(delete("/payment-method/pm1")
                        .param("companyOid", "c1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Payment method deleted successfully."))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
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
        response.setIsDefault(true);
        return response;
    }
}

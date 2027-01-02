package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.response.PageResponse;
import com.contatodo.application.dto.response.ProductResponse;
import com.contatodo.application.dto.response.UnitOfMeasureDetailResponse;
import com.contatodo.application.services.ProductService;
import com.contatodo.infrastructure.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice tests for {@link ProductController} verifying routing and payload shape.
 */
@WebMvcTest(ProductController.class)
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @MockBean
    private JwtService jwtService;

    private ProductResponse productResponse() {
        ProductResponse response = new ProductResponse();
        response.setId("p1");
        response.setName("Cafe");
        response.setUnitOfMeasures(List.of("uom-1"));
        response.setStock(10);
        response.setCode("1");
        response.setRealCost(100.0);
        response.setUnitRealCost(10.0);
        response.setUnitPublicCost(15.0);
        response.setIsActive(true);
        return response;
    }

    @Test
    void getAllProductsReturnsOkWithEnvelope() throws Exception {
        when(productService.getAllProducts(any())).thenReturn(List.of(productResponse()));

        mockMvc.perform(get("/products").param("companyOid", "c1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Success."))
                .andExpect(jsonPath("$.data[0].id").value("p1"))
                .andExpect(jsonPath("$.data[0].name").value("Cafe"))
                .andExpect(jsonPath("$.data[0].unitOfMeasures[0]").value("uom-1"));
    }

    @Test
    void getProductsPageReturnsOkWithPageEnvelope() throws Exception {
        when(productService.getProductsPage(any(), any(), any(), any(), eq(0), eq(10)))
                .thenReturn(new PageResponse<>(List.of(productResponse()), 0, 10, 1, 1));

        mockMvc.perform(get("/products/page")
                        .param("companyOid", "c1")
                        .param("name", "cafe")
                        .param("sortBy", "price")
                        .param("sortDirection", "desc")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.content[0].id").value("p1"))
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(10))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.totalPages").value(1));
    }

    @Test
    void getProductByCodeReturnsOk() throws Exception {
        when(productService.getProductByCode(any(), eq("b1"), eq("1"), eq(false))).thenReturn(productResponse());

        mockMvc.perform(get("/products/code/1")
                        .param("companyOid", "c1")
                        .param("branchOid", "b1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("1"));
    }

    @Test
    void getProductByBarcodeReturnsOk() throws Exception {
        ProductResponse response = productResponse();
        response.setBarcode("7501234567890");
        when(productService.getProductByBarcode(any(), eq("b1"), eq("7501234567890"), eq(false))).thenReturn(response);

        mockMvc.perform(get("/products/barcode/7501234567890")
                        .param("companyOid", "c1")
                        .param("branchOid", "b1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.barcode").value("7501234567890"));
    }

    @Test
    void getProductByCodeForwardsOnlyWithStock() throws Exception {
        when(productService.getProductByCode(any(), eq("b1"), eq("1"), eq(true))).thenReturn(productResponse());

        mockMvc.perform(get("/products/code/1")
                        .param("companyOid", "c1")
                        .param("branchOid", "b1")
                        .param("onlyWithStock", "true")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("1"));
    }

    @Test
    void getProductByBarcodeForwardsOnlyWithStock() throws Exception {
        ProductResponse response = productResponse();
        response.setBarcode("7501234567890");
        when(productService.getProductByBarcode(any(), eq("b1"), eq("7501234567890"), eq(true)))
                .thenReturn(response);

        mockMvc.perform(get("/products/barcode/7501234567890")
                        .param("companyOid", "c1")
                        .param("branchOid", "b1")
                        .param("onlyWithStock", "true")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.barcode").value("7501234567890"));
    }

    @Test
    void getProductsByNameForwardsOnlyWithStock() throws Exception {
        when(productService.getProductsByName(any(), eq("b1"), eq("Cafe"), eq(3), eq(true)))
                .thenReturn(List.of(productResponse()));

        mockMvc.perform(get("/products/name/Cafe")
                        .param("companyOid", "c1")
                        .param("branchOid", "b1")
                        .param("limit", "3")
                        .param("onlyWithStock", "true")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Cafe"));
    }

    @Test
    void getAvailableProductsReturnsJoinedUnitOfMeasureDetails() throws Exception {
        ProductResponse response = productResponse();
        response.setUnitOfMeasureDetails(List.of(new UnitOfMeasureDetailResponse("uom-1", "Kilogramo", false)));
        when(productService.getAvailableProducts(any())).thenReturn(List.of(response));

        mockMvc.perform(get("/products/available").param("companyOid", "c1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].unitOfMeasureDetails[0].oid").value("uom-1"))
                .andExpect(jsonPath("$.data[0].unitOfMeasureDetails[0].name").value("Kilogramo"))
                .andExpect(jsonPath("$.data[0].unitOfMeasureDetails[0].isPack").value(false));
    }
}

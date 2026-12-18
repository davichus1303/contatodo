package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.response.BranchResponse;
import com.contatodo.application.services.BranchService;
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
 * Web slice tests for {@link BranchController} verifying routing and payload shape.
 */
@WebMvcTest(BranchController.class)
@AutoConfigureMockMvc(addFilters = false)
class BranchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BranchService branchService;

    @MockBean
    private JwtService jwtService;

    @Test
    void getBranchesReturnsOkWithEnvelope() throws Exception {
        when(branchService.getBranches(any())).thenReturn(List.of(branchResponse()));

        mockMvc.perform(get("/branch").param("companyOid", "c1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Success."))
                .andExpect(jsonPath("$.data[0].id").value("b1"))
                .andExpect(jsonPath("$.data[0].name").value("Downtown"))
                .andExpect(jsonPath("$.data[0].ubication").value("Main street 100"))
                .andExpect(jsonPath("$.data[0].phoneNumber").value("555-0100"))
                .andExpect(jsonPath("$.data[0].companyOid").value("c1"))
                .andExpect(jsonPath("$.data[0].byUserOid").value("u1"))
                .andExpect(jsonPath("$.data[0].isDeleted").value(false))
                .andExpect(jsonPath("$.data[0].isActive").value(true));
    }

    @Test
    void getActiveBranchesReturnsOkWithEnvelope() throws Exception {
        when(branchService.getActiveBranches(any())).thenReturn(List.of(branchResponse()));

        mockMvc.perform(get("/branch/active").param("companyOid", "c1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data[0].id").value("b1"))
                .andExpect(jsonPath("$.data[0].isActive").value(true));
    }

    @Test
    void createBranchReturnsOkWithEnvelope() throws Exception {
        when(branchService.createBranch(any())).thenReturn(branchResponse());

        mockMvc.perform(post("/branch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Downtown\",\"ubication\":\"Main street 100\","
                                + "\"phoneNumber\":\"555-0100\",\"companyOid\":\"c1\"}")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Branch created successfully."))
                .andExpect(jsonPath("$.data.name").value("Downtown"))
                .andExpect(jsonPath("$.data.companyOid").value("c1"));
    }

    @Test
    void updateBranchReturnsOkWithEnvelope() throws Exception {
        when(branchService.updateBranch(anyString(), any(), any())).thenReturn(branchResponse());

        mockMvc.perform(put("/branch/b1")
                        .param("companyOid", "c1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Downtown\",\"ubication\":\"Main street 100\","
                                + "\"phoneNumber\":\"555-0100\",\"companyOid\":\"c1\",\"isActive\":true}")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Branch updated successfully."))
                .andExpect(jsonPath("$.data.id").value("b1"))
                .andExpect(jsonPath("$.data.name").value("Downtown"));
    }

    @Test
    void deleteBranchReturnsOkWithoutData() throws Exception {
        mockMvc.perform(delete("/branch/b1")
                        .param("companyOid", "c1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Branch deleted successfully."))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    private BranchResponse branchResponse() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        BranchResponse response = new BranchResponse();
        response.setId("b1");
        response.setName("Downtown");
        response.setUbication("Main street 100");
        response.setPhoneNumber("555-0100");
        response.setCompanyOid("c1");
        response.setCreatedDate(createdDate);
        response.setUpdatedDate(createdDate);
        response.setByUserOid("u1");
        response.setIsDeleted(false);
        response.setIsActive(true);
        return response;
    }
}

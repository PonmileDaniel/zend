package com.fintech.zend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fintech.zend.dto.transfer.TransferResponse;
import com.fintech.zend.security.SessionPrincipal;
import com.fintech.zend.service.TransferResult;
import com.fintech.zend.service.TransferService;

class TransferControllerTest {

    private final TransferService transferService = mock(TransferService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TransferController(transferService))
                .build();

        SessionPrincipal principal = new SessionPrincipal(
                1L,
                "lab.sender@zend.lab",
                "LAB-0001");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        principal.getAuthorities()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void marksFirstSuccessfulTransferAsNotReplayed() throws Exception {
        when(transferService.transfer(
                eq("LAB-0001"),
                eq("LAB-0002"),
                any(BigDecimal.class),
                eq("experiment"),
                eq("1234"),
                eq("key-1")))
                .thenReturn(new TransferResult(
                        new TransferResponse("Transfer successful", "TXN-1", "SUCCESS"),
                        false));

        mockMvc.perform(post("/api/transfers/transfer")
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "to": "LAB-0002",
                          "amount": 10.00,
                          "description": "experiment",
                          "pin": "1234"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotency-Replayed", "false"))
                .andExpect(jsonPath("$.transactionReference").value("TXN-1"));
    }

    @Test
    void marksCompletedDuplicateAsReplayed() throws Exception {
        when(transferService.transfer(
                eq("LAB-0001"),
                eq("LAB-0002"),
                any(BigDecimal.class),
                eq("experiment"),
                eq("1234"),
                eq("key-1")))
                .thenReturn(new TransferResult(
                        new TransferResponse("Transfer successful", "TXN-1", "SUCCESS"),
                        true));

        mockMvc.perform(post("/api/transfers/transfer")
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "to": "LAB-0002",
                          "amount": 10.00,
                          "description": "experiment",
                          "pin": "1234"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotency-Replayed", "true"))
                .andExpect(jsonPath("$.transactionReference").value("TXN-1"));
    }
}

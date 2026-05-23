package com.task.wex.transaction;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired MockMvc mockMvc;
    @MockBean TransactionService service;

    @Test
    void createTransaction_returns201() throws Exception {
        Transaction saved = new Transaction();
        saved.setDescription("Office supplies");
        saved.setTransactionDate(LocalDate.of(2024, 3, 15));
        saved.setAmount(new BigDecimal("49.99"));

        when(service.save(any())).thenReturn(saved);

        String body = """
                {
                  "description": "Office supplies",
                  "transactionDate": "2024-03-15",
                  "amount": 49.99
                }
                """;

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Office supplies"))
                .andExpect(jsonPath("$.amount").value(49.99));
    }

    @Test
    void createTransaction_invalidDescription_returns400() throws Exception {
        String body = """
                {
                  "description": "This description is way too long and exceeds the fifty character limit set",
                  "transactionDate": "2024-03-15",
                  "amount": 10.00
                }
                """;

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTransaction_negativeAmount_returns400() throws Exception {
        String body = """
                {
                  "description": "Refund",
                  "transactionDate": "2024-03-15",
                  "amount": -5.00
                }
                """;

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTransaction_returnsConvertedResponse() throws Exception {
        UUID id = UUID.randomUUID();
        TransactionResponse response = new TransactionResponse(
                id, "Office supplies", LocalDate.of(2024, 3, 15),
                new BigDecimal("49.99"), new BigDecimal("1.35"),
                new BigDecimal("67.49"), "Canada"
        );

        when(service.getWithConversion(id, "Canada")).thenReturn(response);

        mockMvc.perform(get("/transactions/" + id)
                        .param("currency", "Canada"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exchangeRate").value(1.35))
                .andExpect(jsonPath("$.convertedAmount").value(67.49))
                .andExpect(jsonPath("$.currency").value("Canada"));
    }
}

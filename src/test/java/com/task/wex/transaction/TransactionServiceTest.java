package com.task.wex.transaction;

import com.task.wex.treasury.TreasuryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransactionServiceTest {

    TransactionRepository repository;
    TreasuryService treasuryService;
    TransactionService service;

    @BeforeEach
    void setUp() {
        repository = mock(TransactionRepository.class);
        treasuryService = mock(TreasuryService.class);
        service = new TransactionService(repository, treasuryService);
    }

    @Test
    void save_roundsAmountToTwoDecimalPlaces() {
        TransactionRequest req = new TransactionRequest();
        req.setDescription("Test");
        req.setTransactionDate(LocalDate.of(2024, 1, 10));
        req.setAmount(new BigDecimal("10.999"));

        Transaction saved = new Transaction();
        saved.setDescription("Test");
        saved.setTransactionDate(req.getTransactionDate());
        saved.setAmount(new BigDecimal("11.00"));

        when(repository.save(any())).thenReturn(saved);

        Transaction result = service.save(req);
        assertThat(result.getAmount()).isEqualByComparingTo("11.00");
    }

    @Test
    void getWithConversion_convertsCorrectly() {
        UUID id = UUID.randomUUID();
        Transaction t = new Transaction();
        t.setDescription("Lunch");
        t.setTransactionDate(LocalDate.of(2024, 3, 1));
        t.setAmount(new BigDecimal("100.00"));

        when(repository.findById(id)).thenReturn(Optional.of(t));
        when(treasuryService.getExchangeRate("Brazil-Real", LocalDate.of(2024, 3, 1)))
                .thenReturn(Optional.of(new BigDecimal("5.00")));

        TransactionResponse response = service.getWithConversion(id, "Brazil-Real");

        assertThat(response.getConvertedAmount()).isEqualByComparingTo("500.00");
        assertThat(response.getExchangeRate()).isEqualByComparingTo("5.00");
    }

    @Test
    void getWithConversion_noRate_throwsUnprocessableEntity() {
        UUID id = UUID.randomUUID();
        Transaction t = new Transaction();
        t.setDescription("Trip");
        t.setTransactionDate(LocalDate.of(2024, 3, 1));
        t.setAmount(new BigDecimal("50.00"));

        when(repository.findById(id)).thenReturn(Optional.of(t));
        when(treasuryService.getExchangeRate(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getWithConversion(id, "Elbonia-Zorkmid"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("cannot be converted");
    }

    @Test
    void getWithConversion_notFound_throws404() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getWithConversion(id, "Canada"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("not found");
    }
}

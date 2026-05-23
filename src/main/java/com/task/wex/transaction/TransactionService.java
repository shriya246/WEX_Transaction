package com.task.wex.transaction;

import com.task.wex.treasury.TreasuryService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
public class TransactionService {

    private final TransactionRepository repository;
    private final TreasuryService treasuryService;

    public TransactionService(TransactionRepository repository, TreasuryService treasuryService) {
        this.repository = repository;
        this.treasuryService = treasuryService;
    }

    public Transaction save(TransactionRequest req) {
        Transaction t = new Transaction();
        t.setDescription(req.getDescription());
        t.setTransactionDate(req.getTransactionDate());
        t.setAmount(req.getAmount().setScale(2, RoundingMode.HALF_UP));
        return repository.save(t);
    }

    public TransactionResponse getWithConversion(UUID id, String currency) {
        Transaction t = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        BigDecimal rate = treasuryService.getExchangeRate(currency, t.getTransactionDate())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Purchase cannot be converted to the target currency"));

        BigDecimal converted = t.getAmount().multiply(rate).setScale(2, RoundingMode.HALF_UP);

        return new TransactionResponse(t.getId(), t.getDescription(), t.getTransactionDate(),
                t.getAmount(), rate, converted, currency);
    }
}

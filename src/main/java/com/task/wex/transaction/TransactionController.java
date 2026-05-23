package com.task.wex.transaction;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Transaction create(@Valid @RequestBody TransactionRequest request) {
        return service.save(request);
    }

    @GetMapping("/{id}")
    public TransactionResponse get(@PathVariable UUID id,
                                   @RequestParam String currency) {
        return service.getWithConversion(id, currency);
    }
}

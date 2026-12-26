package ru.netology.transfer;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = {"http://localhost:3000", "https://serp-ya.github.io"})
public class TransferController {
    private final TransferService service;

    public TransferController(TransferService service) {
        this.service = service;
    }

    @PostMapping("/transfer")
    Result transfer(@Valid @RequestBody Transfer request) {
        return new Result(service.create(request));
    }

    @PostMapping("/confirmOperation")
    Result confirm(@Valid @RequestBody Confirmation request) {
        service.confirm(request);
        return new Result(request.operationId());
    }
}

record Transfer(@NotNull @Pattern(regexp = "[0-9]{16}") String cardFromNumber,
                @NotBlank String cardFromValidTill,
                @NotNull @Pattern(regexp = "[0-9]{3}") String cardFromCVV,
                @NotNull @Pattern(regexp = "[0-9]{16}") String cardToNumber,
                @Valid @NotNull Amount amount) {}

record Amount(@Positive long value, @NotNull @Pattern(regexp = "RUR|RUB") String currency) {}
record Confirmation(@NotBlank String operationId, @NotBlank String code) {}
record Result(String operationId) {}

package ru.netology.transfer;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
class Errors {
    record Failure(String message, int id) {}

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Failure rejected(IllegalArgumentException ex) {
        return new Failure(ex.getMessage(), 1);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Failure invalid() {
        return new Failure("Проверьте поля запроса", 2);
    }

    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    Failure unavailable() {
        return new Failure("Ошибка обработки перевода", 3);
    }
}

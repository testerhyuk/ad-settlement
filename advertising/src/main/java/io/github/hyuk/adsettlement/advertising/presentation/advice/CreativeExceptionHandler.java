package io.github.hyuk.adsettlement.advertising.presentation.advice;

import io.github.hyuk.adsettlement.advertising.exception.InvalidCreativeSizeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class CreativeExceptionHandler {
    @ExceptionHandler(InvalidCreativeSizeException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCreativeSize(
            InvalidCreativeSizeException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }
}

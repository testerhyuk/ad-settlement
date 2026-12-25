package io.github.hyuk.adsettlement.account.presentation.advice;

import io.github.hyuk.adsettlement.account.presentation.AuthController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * 회원가입, 로그인 요청 값 검증 실패 처리
 * - 스프링 기본 처리는 입력값을 로그에 남겨 비밀번호가 노출될 수 있으므로 직접 처리한다
 */
@RestControllerAdvice(assignableTypes = AuthController.class)
public class AuthRequestExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleInvalidRequest(
            MethodArgumentNotValidException exception
    ) {
        FieldError fieldError = exception.getBindingResult().getFieldError();

        String message = fieldError == null
                ? "잘못된 요청입니다."
                : fieldError.getField() + ": " + fieldError.getDefaultMessage();

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", message));
    }
}

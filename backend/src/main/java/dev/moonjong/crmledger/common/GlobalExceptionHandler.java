package dev.moonjong.crmledger.common;

import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** 모든 오류를 같은 봉투로 돌려준다(계획서 7.7). 내부 메시지·키·원문은 노출하지 않는다. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final Envelopes envelopes;

    public GlobalExceptionHandler(Envelopes envelopes) {
        this.envelopes = envelopes;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorEnvelope> handleApi(ApiException ex) {
        return build(ex.code(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorEnvelope> handleBodyValidation(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return build(StatusCode.INVALID_INPUT, "입력값을 확인해 주세요. " + detail);
    }

    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class,
            MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class})
    public ResponseEntity<ErrorEnvelope> handleParamValidation(Exception ex) {
        String message = switch (ex) {
            case MissingServletRequestParameterException m -> "필수 파라미터가 없습니다: " + m.getParameterName();
            case MethodArgumentTypeMismatchException m -> "파라미터 형식이 올바르지 않습니다: " + m.getName();
            case HttpMessageNotReadableException m -> "요청 본문(JSON)을 읽을 수 없습니다.";
            default -> StatusCode.INVALID_INPUT.defaultMessage();
        };
        return build(StatusCode.INVALID_INPUT, message);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorEnvelope> handleMethod(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(405).body(envelopes.error(StatusCode.INVALID_INPUT, "지원하지 않는 HTTP 메서드입니다."));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorEnvelope> handleNoResource(NoResourceFoundException ex) {
        return build(StatusCode.NOT_FOUND, "요청한 경로가 없습니다.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorEnvelope> handleUnexpected(Exception ex) {
        log.error("unhandled_error requestId={}", RequestIds.current(), ex);
        return build(StatusCode.INTERNAL_ERROR, null);
    }

    private ResponseEntity<ErrorEnvelope> build(StatusCode code, String message) {
        return ResponseEntity.status(code.httpStatus()).body(envelopes.error(code, message));
    }
}

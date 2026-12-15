package dev.nexora.customers.infrastructure.web.exception;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import dev.nexora.customers.domain.exception.CustomerAlreadyRegisteredException;
import dev.nexora.customers.domain.exception.CustomerNotFoundException;
import dev.nexora.customers.domain.exception.DocumentOrEmailInUseException;
import dev.nexora.customers.domain.exception.InvalidCustomerDataException;
import dev.nexora.customers.infrastructure.web.security.UnusableTokenException;
import tools.jackson.core.JacksonException;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    static final String CUSTOMER_ALREADY_REGISTERED = "CUSTOMER_ALREADY_REGISTERED";
    static final String DOCUMENT_OR_EMAIL_IN_USE = "DOCUMENT_OR_EMAIL_IN_USE";
    private static final String CODE = "code";
    private static final String ERRORS = "errors";
    private static final String INVALID_DATA = "Dados invalidos";
    private static final String UNREADABLE_VALUE = "valor em formato invalido";
    private static final String PATH_SEPARATOR = ".";

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<InvalidField> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new InvalidField(error.getField(), error.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest().body(invalidData(errors));
    }

    /** JSON que nem vira objeto (data impossivel, texto no lugar de numero): o erro aponta o campo quando da. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<InvalidField> errors = fieldPathOf(exception).stream()
                .map(field -> new InvalidField(field, UNREADABLE_VALUE))
                .toList();
        return ResponseEntity.badRequest().body(invalidData(errors));
    }

    @ExceptionHandler(InvalidCustomerDataException.class)
    ProblemDetail invalidCustomerData(InvalidCustomerDataException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(CustomerAlreadyRegisteredException.class)
    ProblemDetail customerAlreadyRegistered(CustomerAlreadyRegisteredException exception) {
        return conflict(CUSTOMER_ALREADY_REGISTERED, exception.getMessage());
    }

    @ExceptionHandler(DocumentOrEmailInUseException.class)
    ProblemDetail documentOrEmailInUse(DocumentOrEmailInUseException exception) {
        return conflict(DOCUMENT_OR_EMAIL_IN_USE, exception.getMessage());
    }

    @ExceptionHandler(CustomerNotFoundException.class)
    ProblemDetail customerNotFound(CustomerNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(UnusableTokenException.class)
    ResponseEntity<ProblemDetail> unusableToken(UnusableTokenException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE,
                        "Bearer error=\"invalid_token\", error_description=\"" + exception.getMessage() + "\"")
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage()));
    }

    private static ProblemDetail invalidData(List<InvalidField> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, INVALID_DATA);
        problem.setProperty(ERRORS, errors);
        return problem;
    }

    private static ProblemDetail conflict(String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, detail);
        problem.setProperty(CODE, code);
        return problem;
    }

    private static List<String> fieldPathOf(HttpMessageNotReadableException exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
                return List.of(jackson.getPath().stream()
                        .map(JacksonException.Reference::getPropertyName)
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining(PATH_SEPARATOR)));
            }
        }
        return List.of();
    }
}

package market.cosmocats.web;

import java.sql.SQLException;
import org.springframework.dao.DataIntegrityViolationException;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;
import jakarta.servlet.http.HttpServletRequest;
import market.cosmocats.catalog.ProductNotFoundException;
import market.cosmocats.exchange.ExchangeUnavailableException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiErrors extends ResponseEntityExceptionHandler {
    private static ProblemDetail problem(HttpStatus status, String type, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("https://cosmo-cats.market/errors/" + type));
        problem.setTitle(title);
        return problem;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new Violation(error.getField(), error.getDefaultMessage())).toList();
        return handleExceptionInternal(ex, validation(errors), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex.isForReturnValue()) {
            return super.handleHandlerMethodValidationException(ex, headers, status, request);
        }
        var errors = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream().map(error ->
                        new Violation(result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
                .toList();
        return handleExceptionInternal(ex, validation(errors), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "invalid-body", "Invalid request body",
                "Expected a JSON object matching ProductInput.");
        if (ex.getCause() instanceof UnrecognizedPropertyException unknown) {
            body = validation(List.of(new Violation(unknown.getPropertyName(), "is not a writable field")));
        } else if (ex.getCause() instanceof JacksonException mapping) {
            var errors = mapping.getPath().stream().map(JacksonException.Reference::getPropertyName)
                    .filter(Objects::nonNull).map(field -> new Violation(field, "has an invalid JSON value")).toList();
            if (!errors.isEmpty()) {
                body = validation(errors);
            }
        }
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    private static ProblemDetail validation(List<Violation> errors) {
        String detail = errors.isEmpty() ? "The request failed validation."
                : "Field '" + errors.getFirst().field() + "' " + errors.getFirst().message() + ".";
        var body = problem(HttpStatus.BAD_REQUEST, "validation", "Validation failed", detail);
        body.setProperty("errors", errors);
        return body;
    }

    record Violation(String field, String message) {}

    @ExceptionHandler(ProductNotFoundException.class)
    public ProblemDetail missing(ProductNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "product-not-found", "Product not found", ex.getMessage());
    }

    @ExceptionHandler(ExchangeUnavailableException.class)
    public ProblemDetail exchange(ExchangeUnavailableException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "exchange-unavailable", "Exchange unavailable", ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail conflict(DataIntegrityViolationException ex, HttpServletRequest request) {
        if (ex.getMostSpecificCause() instanceof SQLException sql) {
            if ("23505".equals(sql.getSQLState())) {
                return problem(HttpStatus.CONFLICT, "catalog-conflict", "Catalogue conflict",
                        "A product with this identity or category and name already exists.");
            }
            if ("23503".equals(sql.getSQLState())) {
                return problem(HttpStatus.CONFLICT, "catalog-conflict", "Catalogue conflict",
                        "The operation conflicts with a referenced catalogue entry.");
            }
        }
        return unexpected(ex, request);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail unexpected(Exception ex, HttpServletRequest request) {
        logger.error("Unexpected failure on " + request.getRequestURI(), ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal", "Internal server error",
                "The marketplace could not complete this request.");
    }
}

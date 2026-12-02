package market.cosmocats.web;

import java.net.URI;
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
        var body = problem(HttpStatus.BAD_REQUEST, "validation", "Validation failed",
                "Field '" + errors.getFirst().field() + "' " + errors.getFirst().message() + ".");
        body.setProperty("errors", errors);
        return handleExceptionInternal(ex, body, headers, status, request);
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

    @ExceptionHandler(Exception.class)
    public ProblemDetail unexpected(Exception ex, HttpServletRequest request) {
        logger.error("Unexpected failure on " + request.getRequestURI(), ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal", "Internal server error",
                "The marketplace could not complete this request.");
    }
}

package br.edu.utfpr.edufeed.common.web;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Tratamento global de erros: toda falha vira {@code application/problem+json} (RFC 7807)
 * com {@code title} e {@code detail} em português e um {@code code} estável.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApiException(ApiException ex) {
        ProblemDetail problem = Problems.of(ex.getStatus(), ex.getCode(), ex.getTitle(), ex.getMessage());
        ex.getProperties().forEach(problem::setProperty);
        return ResponseEntity.status(ex.getStatus()).body(problem);
    }

    /** Deixa o Spring Security tratar 401/403 (pontos de entrada configurados em {@code SecurityConfig}). */
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    public void rethrowSecurity(RuntimeException ex) {
        throw ex;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
        // Registra só o tipo e a pilha; nunca dados da requisição (podem conter segredos).
        log.error("Erro inesperado: {}", ex.getClass().getName(), ex);
        return ResponseEntity.internalServerError().body(Problems.forStatus(HttpStatus.INTERNAL_SERVER_ERROR));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = Problems.of(status, "VALIDATION_ERROR", "Dados inválidos",
                "Um ou mais campos estão inválidos.");
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /** Substitui os títulos e mensagens padrão (em inglês) do Spring pelos textos em português. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, @Nullable Object body,
            HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        Object translated = body;
        if (body == null || (body instanceof ProblemDetail pd && pd.getProperties() == null)) {
            translated = Problems.forStatus(statusCode);
        } else if (body instanceof ProblemDetail pd && !pd.getProperties().containsKey(Problems.PROPERTY_CODE)) {
            translated = Problems.forStatus(statusCode);
        }
        return super.handleExceptionInternal(ex, translated, headers, statusCode, request);
    }
}

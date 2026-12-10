package br.edu.utfpr.edufeed.common.web;

import org.springframework.http.HttpStatus;

/**
 * Exceção de negócio convertida em {@code ProblemDetail} pelo {@link GlobalExceptionHandler}.
 *
 * @param code   código estável (ex.: {@code ASSESSMENT_NOT_READY}), exposto no campo {@code code}
 * @param title  título curto em português
 * @param detail mensagem em português para o usuário
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final String title;

    public ApiException(HttpStatus status, String code, String title, String detail) {
        super(detail);
        this.status = status;
        this.code = code;
        this.title = title;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }
}

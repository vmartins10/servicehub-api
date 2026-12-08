package com.servicehub.exception;

import org.springframework.http.HttpStatus;

/**
 * Erro de negócio ou de autorização, respondido sempre como ProblemDetail
 * (RFC 9457) pelo GlobalExceptionHandler. O {@code typeSuffix} é o final
 * do URN {@code urn:servicehub:problem:<suffix>} (Mapa §5).
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String typeSuffix;
    private final String title;

    public ApiException(HttpStatus status, String typeSuffix, String title, String detail) {
        super(detail);
        this.status = status;
        this.typeSuffix = typeSuffix;
        this.title = title;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getTypeSuffix() {
        return typeSuffix;
    }

    public String getTitle() {
        return title;
    }

    public String getDetail() {
        return getMessage();
    }

    // ---- Fábricas para os erros mais comuns do Mapa ----

    public static ApiException unauthorized(String detail) {
        return new ApiException(HttpStatus.UNAUTHORIZED, "unauthorized", "Não autenticado", detail);
    }

    public static ApiException forbidden(String detail) {
        return new ApiException(HttpStatus.FORBIDDEN, "forbidden", "Acesso negado", detail);
    }

    public static ApiException notFound(String detail) {
        return new ApiException(HttpStatus.NOT_FOUND, "not-found", "Recurso não encontrado", detail);
    }

    public static ApiException conflict(String typeSuffix, String title, String detail) {
        return new ApiException(HttpStatus.CONFLICT, typeSuffix, title, detail);
    }

    public static ApiException badRequest(String detail) {
        return new ApiException(HttpStatus.BAD_REQUEST, "validation-error", "Dados inválidos", detail);
    }
}

package com.servicehub.exception;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Todos os erros da API saem como ProblemDetail (RFC 9457), com
 * Content-Type {@code application/problem+json} e type no formato
 * {@code urn:servicehub:problem:<sufixo>} (Mapa §5). Nunca stack trace.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String TYPE_PREFIX = "urn:servicehub:problem:";

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String suffix,
            String title, String detail, HttpServletRequest request,
            List<Map<String, String>> errors) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create(TYPE_PREFIX + suffix));
        pd.setTitle(title);
        if (request != null) {
            pd.setInstance(URI.create(request.getRequestURI()));
        }
        pd.setProperty("timestamp", Instant.now().toString());
        if (errors != null) {
            pd.setProperty("errors", errors);
        }
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(pd);
    }

    private HttpServletRequest servletRequest(WebRequest request) {
        return (request instanceof ServletWebRequest servlet) ? servlet.getRequest() : null;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApi(ApiException ex, WebRequest request) {
        return problem(ex.getStatus(), ex.getTypeSuffix(), ex.getTitle(),
                ex.getDetail(), servletRequest(request), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex,
            WebRequest request) {
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> Map.of(
                        "field", err.getField(),
                        "message", err.getDefaultMessage() == null ? "Valor inválido." : err.getDefaultMessage()))
                .collect(Collectors.toList());
        return problem(HttpStatus.BAD_REQUEST, "validation-error", "Dados inválidos",
                "Um ou mais campos estão inválidos.", servletRequest(request), errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleNotReadable(HttpMessageNotReadableException ex,
            WebRequest request) {
        String detail = "O corpo da requisição está malformado ou tem um valor inválido.";
        Throwable cause = ex.getCause();
        if (cause instanceof InvalidFormatException invalid
                && invalid.getTargetType() != null
                && invalid.getTargetType().isEnum()) {
            Object[] values = invalid.getTargetType().getEnumConstants();
            String accepted = java.util.Arrays.stream(values)
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
            detail = "Valor inválido. Valores aceitos: " + accepted + ".";
        }
        return problem(HttpStatus.BAD_REQUEST, "validation-error", "Dados inválidos",
                detail, servletRequest(request), null);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ProblemDetail> handleBadSort(PropertyReferenceException ex,
            WebRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "validation-error", "Dados inválidos",
                "O campo de ordenação '" + ex.getPropertyName() + "' não existe.",
                servletRequest(request), null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleDenied(AccessDeniedException ex, WebRequest request) {
        return problem(HttpStatus.FORBIDDEN, "forbidden", "Acesso negado",
                "Você não tem permissão para esta operação.", servletRequest(request), null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuth(AuthenticationException ex, WebRequest request) {
        return problem(HttpStatus.UNAUTHORIZED, "unauthorized", "Não autenticado",
                "É necessário um token de acesso válido.", servletRequest(request), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, WebRequest request) {
        HttpServletRequest servlet = servletRequest(request);
        String requestId = servlet == null ? "-" : String.valueOf(servlet.getAttribute("requestId"));
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error", "Erro interno",
                "Ocorreu um erro inesperado. Informe o X-Request-Id ao suporte: " + requestId + ".",
                servlet, null);
    }
}

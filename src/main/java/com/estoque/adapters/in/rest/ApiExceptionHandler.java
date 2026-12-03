package com.estoque.adapters.in.rest;

import com.estoque.application.port.in.ResourceConflictException;
import com.estoque.application.port.in.ResourceNotFoundException;
import com.estoque.application.port.in.CodigoBarrasDuplicadoException;
import com.estoque.application.port.in.ProdutoNaoEncontradoException;
import com.estoque.domain.exception.CodigoBarrasInvalidoException;
import com.estoque.domain.exception.DomainRuleViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail handleNotFound(ResourceNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Recurso não encontrado", exception.getMessage());
    }

    @ExceptionHandler(ProdutoNaoEncontradoException.class)
    ProblemDetail handleProductNotFound(ProdutoNaoEncontradoException exception) {
        return problem(
                HttpStatus.NOT_FOUND,
                "Produto não encontrado",
                exception.getMessage(),
                "PRODUTO_NAO_ENCONTRADO");
    }

    @ExceptionHandler(CodigoBarrasDuplicadoException.class)
    ProblemDetail handleDuplicateBarcode(CodigoBarrasDuplicadoException exception) {
        return problem(
                HttpStatus.CONFLICT,
                "Código de barras duplicado",
                exception.getMessage(),
                "CODIGO_BARRAS_DUPLICADO");
    }

    @ExceptionHandler(CodigoBarrasInvalidoException.class)
    ProblemDetail handleInvalidBarcode(CodigoBarrasInvalidoException exception) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Código de barras inválido",
                exception.getMessage(),
                "CODIGO_BARRAS_INVALIDO");
    }

    @ExceptionHandler({ResourceConflictException.class, DataIntegrityViolationException.class})
    ProblemDetail handleConflict(RuntimeException exception) {
        String detail = exception instanceof ResourceConflictException
                ? exception.getMessage()
                : "A operação viola uma restrição de unicidade ou integridade";
        return problem(HttpStatus.CONFLICT, "Conflito", detail);
    }

    @ExceptionHandler(DomainRuleViolationException.class)
    ProblemDetail handleDomainRule(DomainRuleViolationException exception) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "Regra de negócio violada", exception.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail handleAuthentication(AuthenticationException exception) {
        return problem(HttpStatus.UNAUTHORIZED, "Autenticação inválida", "Usuário ou senha inválidos");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleInvalidBody(MethodArgumentNotValidException exception) {
        List<Map<String, String>> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of(
                        "field", error.getField(),
                        "message", error.getDefaultMessage() == null
                                ? "Valor inválido" : error.getDefaultMessage()))
                .toList();
        ProblemDetail problem = problem(
                HttpStatus.BAD_REQUEST, "Requisição inválida", "Um ou mais campos são inválidos");
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler({
            IllegalArgumentException.class,
            MethodArgumentTypeMismatchException.class,
            HandlerMethodValidationException.class,
            HttpMessageNotReadableException.class
    })
    ProblemDetail handleBadRequest(Exception exception) {
        return problem(HttpStatus.BAD_REQUEST, "Requisição inválida", exception.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        return problem(status, title, detail, status.name());
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail, String code) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create("https://api.estoque.local/problems/" + status.value()));
        problem.setProperty("code", code);
        return problem;
    }
}

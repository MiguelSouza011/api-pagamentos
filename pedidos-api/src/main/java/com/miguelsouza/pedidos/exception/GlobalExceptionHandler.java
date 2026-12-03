package com.miguelsouza.pedidos.exception;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.circuitbreaker.NoFallbackAvailableException;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /** Deve acompanhar o waitDurationInOpenState do Resilience4j. */
    private static final String RETRY_AFTER_SECONDS = "10";

    // ---------- Erros de negócio ----------

    @ExceptionHandler(ItemNaoEncontradoException.class)
    public ProblemDetail handleItemNaoEncontrado(ItemNaoEncontradoException ex) {
        log.warn("Item não encontrado: {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Item não encontrado");
        problem.setType(URI.create("urn:problem:item-nao-encontrado"));
        return problem;
    }

    @ExceptionHandler(ValidationException.class)
    public ProblemDetail handleValidation(ValidationException ex) {
        log.warn("Validação falhou no campo '{}': {}", ex.getField(), ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Dados inválidos");
        problem.setType(URI.create("urn:problem:validacao"));
        problem.setProperty("field", ex.getField());
        return problem;
    }

    // ---------- Bean Validation (@Valid no body) ----------

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errors.putIfAbsent(e.getField(), e.getDefaultMessage()));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Um ou mais campos são inválidos");
        problem.setTitle("Dados inválidos");
        problem.setType(URI.create("urn:problem:validacao"));
        problem.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(problem);
    }

    // ---------- Dependências externas (Feign + Resilience4j) ----------

    /** O Spring Cloud embrulha a falha original: aqui desembrulhamos. */
    @ExceptionHandler(NoFallbackAvailableException.class)
    public ResponseEntity<ProblemDetail> handleNoFallback(NoFallbackAvailableException ex) {
        Throwable cause = ex.getCause();
        if (cause instanceof FeignException fe) {
            return handleFeign(fe);
        }
        if (cause instanceof CallNotPermittedException cnp) {
            return handleCircuitOpen(cnp);
        }
        log.error("Falha em serviço dependente", ex);
        return unavailable("Serviço dependente indisponível no momento", false);
    }

    /** Circuito aberto (caso a exceção chegue sem embrulho). */
    @ExceptionHandler(CallNotPermittedException.class)
    public ResponseEntity<ProblemDetail> handleCircuitOpen(CallNotPermittedException ex) {
        log.warn("Circuito aberto: {}", ex.getCausingCircuitBreakerName());
        return unavailable("Serviço dependente temporariamente indisponível", true);
    }

    /** Respostas HTTP de erro do serviço remoto, timeout e conexão recusada. */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ProblemDetail> handleFeign(FeignException ex) {
        int status = ex.status();

        if (status == 404) {
            log.warn("Recurso não encontrado em serviço dependente: {}", ex.getMessage());
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.NOT_FOUND, "Recurso não encontrado em serviço dependente");
            problem.setTitle("Recurso não encontrado");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
        }

        if (status >= 400 && status < 500) {
            // 400/401/403/422 vindos do serviço remoto indicam erro de integração, não do cliente
            log.error("Resposta {} inesperada de serviço dependente: {}", status, ex.getMessage());
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.BAD_GATEWAY, "Erro na comunicação com serviço dependente");
            problem.setTitle("Falha de integração");
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(problem);
        }

        // status -1 (timeout / connection refused) ou 5xx
        log.error("Serviço dependente indisponível (status {}): {}", status, ex.getMessage());
        return unavailable("Serviço dependente indisponível no momento", false);
    }

    // ---------- Fallback ----------

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Erro inesperado", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno. Tente novamente mais tarde");
        problem.setTitle("Erro interno");
        return problem;
    }

    // ---------- util ----------

    private ResponseEntity<ProblemDetail> unavailable(String detail, boolean retryAfter) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, detail);
        problem.setTitle("Serviço indisponível");
        problem.setType(URI.create("urn:problem:servico-indisponivel"));

        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE);
        if (retryAfter) {
            response.header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS);
        }
        return response.body(problem);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(
            AccessDeniedException exception
    ) {

        var problem = ProblemDetail.forStatus(
                HttpStatus.FORBIDDEN
        );

        problem.setTitle("Acesso negado");

        problem.setDetail(
                "Voce nao possui permissao para esta operacao"
        );

        return problem;
    }
}
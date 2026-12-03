package com.miguelsouza.pagamentos.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler
        extends ResponseEntityExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ProblemDetail handleNotFound(
            RecursoNaoEncontradoException ex
    ) {

        return criarProblema(
                HttpStatus.NOT_FOUND,
                "Recurso não encontrado",
                ex.getMessage()
        );
    }

    @ExceptionHandler(ConflitoException.class)
    public ProblemDetail handleConflict(
            ConflitoException ex
    ) {

        return criarProblema(
                HttpStatus.CONFLICT,
                "Conflito na operação",
                ex.getMessage()
        );
    }

    @ExceptionHandler(IntegracaoException.class)
    public ProblemDetail handleIntegration(
            IntegracaoException ex
    ) {

        return criarProblema(
                HttpStatus.BAD_GATEWAY,
                "Falha de integração",
                ex.getMessage()
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(
            AuthenticationException ex
    ) {

        return criarProblema(
                HttpStatus.UNAUTHORIZED,
                "Falha de autenticação",
                "Credenciais inválidas"
        );
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneric(Exception ex) {

        log.error("Erro interno: {}", ex.getClass().getSimpleName());

        return criarProblema(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno",
                "Não foi possível concluir a operação"
        );
    }

    private ProblemDetail criarProblema(
            HttpStatus status,
            String titulo,
            String detalhe
    ) {

        var problem = ProblemDetail.forStatusAndDetail(
                status,
                detalhe
        );

        problem.setTitle(titulo);

        return problem;
    }
}

package com.crate.adapter.in.web;

import com.crate.adapter.in.web.auth.NotSignedInException;
import com.crate.domain.exception.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Erros viram ProblemDetail (RFC 9457): entrada inválida 400, sem login 401. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(DomainException.class)
    public ProblemDetail onDomainError(DomainException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        problem.setTitle("Briefing inválido");
        return problem;
    }

    @ExceptionHandler(NotSignedInException.class)
    public ProblemDetail onNotSignedIn(NotSignedInException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
        problem.setTitle("Login necessário");
        return problem;
    }
}

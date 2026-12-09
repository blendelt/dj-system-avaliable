package com.crate.adapter.in.web;

import com.crate.adapter.in.web.auth.NotSignedInException;
import com.crate.application.playlist.PlaylistLimitReachedException;
import com.crate.application.playlist.PlaylistNotFoundException;
import com.crate.application.reference.ReferenceLimitReachedException;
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
        problem.setTitle("Dados inválidos");
        return problem;
    }

    @ExceptionHandler(PlaylistNotFoundException.class)
    public ProblemDetail onPlaylistNotFound(PlaylistNotFoundException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        problem.setTitle("Playlist não encontrada");
        return problem;
    }

    @ExceptionHandler(PlaylistLimitReachedException.class)
    public ProblemDetail onPlaylistLimit(PlaylistLimitReachedException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Você já tem " + e.limit() + " playlists salvas. Apague alguma para guardar outra.");
        problem.setTitle("Limite de playlists");
        return problem;
    }

    @ExceptionHandler(ReferenceLimitReachedException.class)
    public ProblemDetail onReferenceLimit(ReferenceLimitReachedException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Você já tem " + e.limit() + " referências salvas. Tire alguma para guardar outra.");
        problem.setTitle("Limite de referências");
        return problem;
    }

    @ExceptionHandler(NotSignedInException.class)
    public ProblemDetail onNotSignedIn(NotSignedInException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
        problem.setTitle("Login necessário");
        return problem;
    }
}

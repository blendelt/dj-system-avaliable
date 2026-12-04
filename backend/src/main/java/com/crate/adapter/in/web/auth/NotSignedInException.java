package com.crate.adapter.in.web.auth;

/** Pedido sem usuário logado chegou num endpoint que precisa de login. */
public final class NotSignedInException extends RuntimeException {
    public NotSignedInException() {
        super("Faça login para continuar");
    }
}

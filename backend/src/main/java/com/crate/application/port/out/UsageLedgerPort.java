package com.crate.application.port.out;

import com.crate.domain.model.UsageKind;
import com.crate.domain.model.UserId;
import java.time.LocalDate;

/** Contador de uso por usuário e dia. As implementações precisam ser atômicas. */
public interface UsageLedgerPort {

    /** Soma 1 ao uso do dia se ainda estiver abaixo do limite. Devolve {@code false} se a cota acabou. */
    boolean tryConsume(UserId user, UsageKind kind, LocalDate day, int limit);

    /** Devolve 1 uso (quando o trabalho falhou por motivo que não é culpa do usuário). */
    void release(UserId user, UsageKind kind, LocalDate day);

    int used(UserId user, UsageKind kind, LocalDate day);
}

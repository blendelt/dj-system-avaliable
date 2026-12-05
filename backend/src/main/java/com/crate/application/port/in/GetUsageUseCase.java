package com.crate.application.port.in;

import com.crate.domain.model.Allowance;
import com.crate.domain.model.UserId;
import java.util.List;

/** Mostra quanto o usuário já usou hoje de cada tipo. */
public interface GetUsageUseCase {
    List<Allowance> usageOf(UserId user);
}

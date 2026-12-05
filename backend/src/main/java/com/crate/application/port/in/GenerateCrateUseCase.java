package com.crate.application.port.in;

import com.crate.application.progress.ProgressListener;
import com.crate.domain.model.Brief;
import com.crate.domain.model.Crate;
import com.crate.domain.model.UserId;

/** Gera um crate completo a partir do briefing do DJ, gastando a cota de quem pediu. */
public interface GenerateCrateUseCase {
    Crate generate(UserId requester, Brief brief, ProgressListener listener);
}

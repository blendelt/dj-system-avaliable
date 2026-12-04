package com.crate.application.port.in;

import com.crate.application.progress.ProgressListener;
import com.crate.domain.model.Brief;
import com.crate.domain.model.Crate;

/** Gera um crate completo a partir do briefing do DJ. */
public interface GenerateCrateUseCase {
    Crate generate(Brief brief, ProgressListener listener);
}

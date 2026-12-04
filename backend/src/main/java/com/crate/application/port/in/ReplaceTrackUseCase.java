package com.crate.application.port.in;

import com.crate.application.progress.ProgressListener;
import com.crate.domain.model.Track;

/** Encontra uma faixa substituta para um slot. */
public interface ReplaceTrackUseCase {
    Track replace(ReplaceTrackCommand command, ProgressListener listener);
}

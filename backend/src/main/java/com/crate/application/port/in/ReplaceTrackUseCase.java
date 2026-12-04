package com.crate.application.port.in;

import com.crate.application.progress.ProgressListener;
import com.crate.domain.model.Track;
import com.crate.domain.model.UserId;

/** Encontra uma faixa substituta para um slot, gastando a cota de quem pediu. */
public interface ReplaceTrackUseCase {
    Track replace(UserId requester, ReplaceTrackCommand command, ProgressListener listener);
}

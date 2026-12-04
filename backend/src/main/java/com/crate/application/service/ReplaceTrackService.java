package com.crate.application.service;

import com.crate.application.port.in.ReplaceTrackCommand;
import com.crate.application.port.in.ReplaceTrackUseCase;
import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.port.out.TrackDiscoveryPort;
import com.crate.application.progress.ProgressListener;
import com.crate.application.quota.UsageQuota;
import com.crate.domain.model.Track;
import com.crate.domain.model.UsageKind;
import com.crate.domain.model.UserId;
import java.util.Locale;
import java.util.Objects;

/** Pede uma substituta e garante que ela não repete o que já está no set. */
public final class ReplaceTrackService implements ReplaceTrackUseCase {

    private final TrackDiscoveryPort discovery;
    private final UsageQuota quota;

    public ReplaceTrackService(TrackDiscoveryPort discovery, UsageQuota quota) {
        this.discovery = Objects.requireNonNull(discovery);
        this.quota = Objects.requireNonNull(quota);
    }

    @Override
    public Track replace(UserId requester, ReplaceTrackCommand command, ProgressListener listener) {
        return quota.consume(requester, UsageKind.REPLACEMENT, () -> findReplacement(command, listener));
    }

    private Track findReplacement(ReplaceTrackCommand command, ProgressListener listener) {
        var track = discovery.discoverReplacement(command, listener);
        var name = normalize(track.displayName());
        boolean repeated = command.exclusions().stream().map(ReplaceTrackService::normalize).anyMatch(name::equals);
        if (repeated) {
            throw new DiscoveryFailedException(DiscoveryFailedException.Reason.INVALID_RESPONSE,
                    "A substituta repetiu uma faixa que já está no set");
        }
        return track;
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }
}

package com.crate.adapter.out.claude;

import static org.assertj.core.api.Assertions.assertThat;

import com.crate.application.port.in.ReplaceTrackCommand;
import com.crate.domain.model.Energy;
import com.crate.domain.model.TrackColor;
import com.crate.domain.model.Stars;
import com.crate.domain.model.EnergyCurve;
import com.crate.domain.model.ColorJourney;
import com.crate.domain.model.Brief;
import com.crate.domain.model.Popularity;
import com.crate.domain.service.SlotPlanner;
import com.crate.support.Fixtures;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ClaudePromptFactoryTest {

    private final ClaudePromptFactory factory =
            new ClaudePromptFactory(Clock.fixed(Instant.parse("2026-12-04T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void setPromptCarriesBriefCurveAndFormat() {
        var brief = Fixtures.brief(60);
        var prompt = factory.setPrompt(brief, new SlotPlanner().plan(brief));

        assertThat(prompt)
                .contains("exatamente 10 faixas")
                .contains("pôr do sol, nostálgico")
                .contains("Melodic House")
                .contains("BPM entre 118 e 124")
                .contains("slot 1 · minuto 0:00")
                .contains("04/12/2026")
                .contains("\"verificada\"")
                .contains("MIX DE POPULARIDADE")
                .contains("exatamente 1 conhecida, 3 medianas e 6 raras (total 10)")
                .contains("\"popularidade\"");
    }

    @Test
    void replacementPromptAsksForTheSlotPopularity() {
        var command = new ReplaceTrackCommand(Fixtures.brief(60), new Energy(7), Optional.empty(), Optional.empty(),
                List.of("A – Um"), Optional.of(Popularity.RARE), Optional.of(new Stars(3)), Optional.of(TrackColor.ORANGE));

        assertThat(factory.replacementPrompt(command))
                .contains("Popularidade do slot: a substituta precisa ser rara")
                .contains("rara: label pequena")
                .contains("Estrelas do slot: 3 estrelas (a substituta precisa ter as mesmas)")
                .contains("Cor do slot: laranja (a substituta precisa ter a mesma atmosfera)")
                .contains("laranja: indústria");
    }

    @Test
    void setPromptCarriesStarsAndTheColorJourney() {
        var b = Fixtures.brief(36);
        var brief = new Brief(b.mood(), b.genres(), b.referenceArtists(), b.referenceTracks(), b.setLength(),
                b.bpmRange(), b.popularity(), new EnergyCurve(List.of(3.0, 9.0)),
                new ColorJourney(List.of(TrackColor.PINK, TrackColor.PURPLE, TrackColor.RED)));

        var prompt = factory.setPrompt(brief, new SlotPlanner().plan(brief));

        assertThat(prompt)
                .contains("JORNADA DE CORES (obrigatória): rosa → roxo → vermelho")
                .contains("slot 1 · minuto 0:00 · energia 3.5/10 · 1 estrela · cor rosa")
                .contains("cor vermelho")
                .contains("4: energia alta, geralmente entre 128 e 140 BPM")
                .contains("verde: super trunfo")
                .contains("\"estrelas\"")
                .contains("\"cor\"");
    }

    @Test
    void withoutJourneyColorsAreFreeButStillClassified() {
        var brief = Fixtures.brief(60);

        assertThat(factory.setPrompt(brief, new SlotPlanner().plan(brief)))
                .contains("Cores livres")
                .doesNotContain("JORNADA DE CORES")
                .doesNotContain("· cor ");
    }
}

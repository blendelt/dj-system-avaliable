package com.crate.adapter.out.claude;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.domain.model.Popularity;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class ClaudeResponseParserTest {

    private final ClaudeResponseParser parser = new ClaudeResponseParser(JsonMapper.builder().build());

    @Test
    void readsSetEvenWithTextAroundTheJson() {
        var text = """
                Pesquisei e montei a seleção. {nota solta}
                ```json
                {"titulo":"Golden Hour","resumo":"Sobe devagar.","faixas":[
                  {"artista":"Âme","titulo":"Rej (Original Mix)","label":"Innervisions","ano":2005,"bpm":121.4,
                   "tom":"8a","energia":6,"porque":"Clássico hipnótico","transicao":"Entre no breakdown",
                   "fonte":"https://www.beatport.com/track/rej/1","verificada":true,"popularidade":"Conhecida"},
                  {"artista":"","titulo":"Sem artista"},
                  {"artista":"Fake","titulo":"Link inseguro","tom":"H7","energia":99,"fonte":"http://x.com","verificada":true,"popularidade":"talvez"}
                ]}
                ```""";

        var set = parser.parseSet(text);

        assertThat(set.title()).isEqualTo("Golden Hour");
        assertThat(set.tracks()).hasSize(2);
        var first = set.tracks().getFirst();
        assertThat(first.bpm()).contains(121);
        assertThat(first.key().orElseThrow().notation()).isEqualTo("8A");
        assertThat(first.verified()).isTrue();
        assertThat(first.popularity()).contains(Popularity.KNOWN);
        var second = set.tracks().get(1);
        assertThat(second.key()).isEmpty();
        assertThat(second.energy().orElseThrow().value()).isEqualTo(10.0);
        assertThat(second.source()).isEmpty();
        assertThat(second.verified()).as("sem fonte https não conta como verificada").isFalse();
        assertThat(second.popularity()).as("valor desconhecido vira ausente").isEmpty();
    }

    @Test
    void readsSingleReplacementTrack() {
        var track = parser.parseTrack("{\"artista\":\"Innellea\",\"titulo\":\"Vigilans\",\"bpm\":123}");
        assertThat(track.displayName()).isEqualTo("Innellea – Vigilans");
    }

    @Test
    void failsClearlyWithoutJson() {
        assertThatThrownBy(() -> parser.parseSet("desculpe, não encontrei nada"))
                .isInstanceOf(DiscoveryFailedException.class)
                .extracting(e -> ((DiscoveryFailedException) e).reason())
                .isEqualTo(DiscoveryFailedException.Reason.INVALID_RESPONSE);
    }
}

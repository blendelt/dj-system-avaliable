package com.crate.adapter.out.claude;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.port.out.DiscoveryFailedException.Reason;
import com.crate.application.progress.ProgressEvent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class CliStreamReaderTest {

    private final List<ProgressEvent> events = new ArrayList<>();
    private final CliStreamReader reader = new CliStreamReader(events::add, JsonMapper.builder().build());

    @Test
    void translatesToolsIntoProgressAndJoinsTheText() {
        List.of(
                """
                {"type":"system","subtype":"init","tools":["WebSearch","WebFetch"]}""",
                """
                {"type":"assistant","message":{"content":[{"type":"tool_use","name":"WebSearch","input":{"query":"Âme Rej label"}}]}}""",
                """
                {"type":"user","message":{"content":[{"type":"tool_result","content":"Web search results for query: \\"Âme Rej label\\"\\n\\nLinks: [{\\"title\\":\\"a\\",\\"url\\":\\"https://a.com\\"},{\\"title\\":\\"b\\",\\"url\\":\\"https://b.com\\"}]\\n\\nmore"}]}}""",
                """
                {"type":"assistant","message":{"content":[{"type":"tool_use","name":"WebFetch","input":{"url":"https://www.beatport.com/track/rej/1"}}]}}""",
                "aviso que não é JSON",
                """
                {"type":"assistant","message":{"content":[{"type":"thinking","thinking":""},{"type":"text","text":"{\\"tracks\\":"},{"type":"text","text":"[]}"}]}}""",
                """
                {"type":"result","subtype":"success","is_error":false,"result":"[]}"}""")
                .forEach(reader::accept);

        assertThat(events).containsExactly(
                new ProgressEvent.Searching("Âme Rej label"),
                new ProgressEvent.ResultsFound(2),
                new ProgressEvent.ReadingPage("beatport.com"),
                new ProgressEvent.Composing());
        assertThat(reader.finished()).isTrue();
        assertThat(reader.text()).isEqualTo("{\"tracks\":[]}");
    }

    @Test
    void notLoggedInBecomesNotConfigured() {
        reader.accept("""
                {"type":"result","subtype":"success","is_error":true,"result":"Not logged in · Please run /login"}""");

        assertThatThrownBy(reader::text)
                .isInstanceOf(DiscoveryFailedException.class)
                .extracting(e -> ((DiscoveryFailedException) e).reason())
                .isEqualTo(Reason.NOT_CONFIGURED);
    }

    @Test
    void usageLimitBecomesRateLimited() {
        reader.accept("""
                {"type":"result","subtype":"success","is_error":true,"result":"Claude usage limit reached. Your limit will reset at 5pm"}""");

        assertThatThrownBy(reader::text)
                .extracting(e -> ((DiscoveryFailedException) e).reason())
                .isEqualTo(Reason.RATE_LIMITED);
    }

    @Test
    void withoutResultItFails() {
        assertThat(reader.finished()).isFalse();
        assertThatThrownBy(reader::text)
                .extracting(e -> ((DiscoveryFailedException) e).reason())
                .isEqualTo(Reason.UNAVAILABLE);
    }
}

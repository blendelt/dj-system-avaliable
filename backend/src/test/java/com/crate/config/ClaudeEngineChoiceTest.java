package com.crate.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.adapter.out.claude.ClaudeProperties.Engine;
import com.crate.adapter.out.claude.ClaudeProperties;
import com.crate.config.AuthProperties.Mode;
import org.junit.jupiter.api.Test;

class ClaudeEngineChoiceTest {

    private static ClaudeProperties props(Engine engine, String apiKey) {
        return new ClaudeProperties(engine, apiKey, null, null, 0, 0, 0, 0, null, null);
    }

    @Test
    void autoUsesTheMachinesClaudeOnlyInLocalModeWithoutKey() {
        assertThat(ClaudeConfig.chooseEngine(props(Engine.AUTO, ""), Mode.LOCAL)).isEqualTo(Engine.CLI);
        assertThat(ClaudeConfig.chooseEngine(props(Engine.AUTO, "sk-test"), Mode.LOCAL)).isEqualTo(Engine.API);
        assertThat(ClaudeConfig.chooseEngine(props(Engine.AUTO, ""), Mode.OAUTH)).isEqualTo(Engine.API);
    }

    @Test
    void cliIsRefusedWhenOtherPeopleCanLogIn() {
        assertThatThrownBy(() -> ClaudeConfig.chooseEngine(props(Engine.CLI, ""), Mode.OAUTH))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CRATE_AUTH_MODE=local");
        assertThat(ClaudeConfig.chooseEngine(props(Engine.CLI, ""), Mode.LOCAL)).isEqualTo(Engine.CLI);
    }

    @Test
    void defaultsAreFilledIn() {
        var p = props(null, null);
        assertThat(p.engine()).isEqualTo(Engine.AUTO);
        assertThat(p.cliCommand()).isEqualTo("claude");
        assertThat(p.cliTimeout()).hasMinutes(10);
    }
}

package com.crate.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.domain.model.Allowance;
import com.crate.domain.model.UsageKind;
import com.crate.domain.model.UsagePolicy;
import com.crate.domain.model.UserId;
import org.junit.jupiter.api.Test;

class UsageModelTest {

    @Test
    void userIdCombinesProviderAndSubject() {
        assertThat(UserId.of("github", "123").value()).isEqualTo("github:123");
        assertThatThrownBy(() -> new UserId("  ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UserId("x".repeat(201))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void policyGivesTheLimitOfEachKind() {
        var policy = new UsagePolicy(3, 20);
        assertThat(policy.limitFor(UsageKind.CRATE)).isEqualTo(3);
        assertThat(policy.limitFor(UsageKind.REPLACEMENT)).isEqualTo(20);
        assertThatThrownBy(() -> new UsagePolicy(-2, 5)).isInstanceOf(IllegalArgumentException.class);
        assertThat(UsagePolicy.unlimited().isUnlimited(UsageKind.CRATE)).isTrue();
        assertThat(new UsagePolicy(UsagePolicy.UNLIMITED, 5).isUnlimited(UsageKind.REPLACEMENT)).isFalse();
    }

    @Test
    void allowanceNeverReportsNegativeRemaining() {
        assertThat(new Allowance(UsageKind.CRATE, 1, 3).remaining()).isEqualTo(2);
        var unlimited = new Allowance(UsageKind.CRATE, 50, UsagePolicy.UNLIMITED);
        assertThat(unlimited.unlimited()).isTrue();
        assertThat(unlimited.exhausted()).isFalse();
        var overLimit = new Allowance(UsageKind.CRATE, 4, 3);
        assertThat(overLimit.remaining()).isZero();
        assertThat(overLimit.exhausted()).isTrue();
    }
}

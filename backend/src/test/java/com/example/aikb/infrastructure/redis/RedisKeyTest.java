package com.example.aikb.infrastructure.redis;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class RedisKeyTest {

    @Test
    void shouldBuildStableRateLimitAndCacheKeys() {
        LocalDate date = LocalDate.of(2026, 5, 16);

        assertThat(RedisKey.questionMinuteLimit(7L, "202605161230"))
                .isEqualTo("rate:question:7:202605161230");
        assertThat(RedisKey.questionDayLimit(7L, date))
                .isEqualTo("rate:question:day:7:20260516");
        assertThat(RedisKey.uploadDayLimit(7L, date))
                .isEqualTo("rate:upload:day:7:20260516");
        assertThat(RedisKey.knowledgeBaseCache(9L)).isEqualTo("cache:kb:9");
        assertThat(RedisKey.qaCache(9L, "abc")).isEqualTo("cache:qa:9:abc");
        assertThat(RedisKey.documentLock(11L)).isEqualTo("lock:doc:11");
    }
}

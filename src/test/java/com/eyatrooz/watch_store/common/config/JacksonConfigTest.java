package com.eyatrooz.watch_store.common.config;

import com.eyatrooz.watch_store.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JacksonConfigTest extends IntegrationTest {

    record Sample(BigDecimal price, BigDecimal round, Instant createdAt, String notes) {
    }

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void serializesPerContract() {
        var sample = new Sample(new BigDecimal("249.00"), new BigDecimal("1E+2"), Instant.parse("2026-10-01T01:36:14Z"), null);

        String json = jsonMapper.writeValueAsString(sample);

        assertThat((Object) JsonPath.read(json, "$.price")).isEqualTo("249.00");
        assertThat((Object) JsonPath.read(json, "$.round")).isEqualTo("100");
        assertThat((Object) JsonPath.read(json, "$.createdAt")).isEqualTo("2026-10-01T01:36:14Z");
        Map<String, Object> fields = JsonPath.read(json, "$");
        assertThat(fields).containsEntry("notes", null);
    }
}

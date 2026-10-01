package com.eyatrooz.watch_store.common.config;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.StreamWriteFeature;

import java.math.BigDecimal;

@Configuration
public class JacksonConfig {

    // Contract §C-0: money goes out as a string ("249.00"), never a JSON number, so the frontend never loses precision
    @Bean
    JsonMapperBuilderCustomizer bigDecimalAsString(){
        return builder -> builder
                .withConfigOverride(BigDecimal.class,
                        override -> override.setFormat(JsonFormat.Value.forShape(JsonFormat.Shape.STRING)))
                .enable(StreamWriteFeature.WRITE_BIGDECIMAL_AS_PLAIN);
    }
}

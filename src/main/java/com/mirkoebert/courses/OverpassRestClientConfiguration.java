package com.mirkoebert.courses;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Supplies the {@link RestClient.Builder} used to call the Overpass API.
 * Spring Boot 4.2 does not auto-configure one unless the restclient starter is on the classpath.
 */
@Configuration
class OverpassRestClientConfiguration {

        @Bean
        @ConditionalOnMissingBean
        RestClient.Builder overpassRestClientBuilder() {
                return RestClient.builder();
        }
}

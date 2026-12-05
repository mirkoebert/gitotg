package com.mirkoebert.courses;

import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Supplies the {@link OverpassExchange} used to call the Overpass API.
 * The {@link RestClient.Builder} comes from {@code spring-boot-starter-restclient}.
 */
@Configuration
class OverpassRestClientConfiguration {
        @Bean
        OverpassExchange overpassExchange(final RestClient.@NonNull Builder restClientBuilder) {
                final RestClient restClient = restClientBuilder.build();
                return (final String url, final String userAgent, final String data) -> {
                        final LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
                        form.add("data", data);
                        return restClient
                                .post()
                                .uri(url)
                                .header(HttpHeaders.USER_AGENT, userAgent)
                                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                                .body(form)
                                .retrieve()
                                .body(String.class);
                };
        }
}

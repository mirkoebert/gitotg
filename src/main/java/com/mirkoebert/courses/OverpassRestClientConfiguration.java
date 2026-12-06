package com.mirkoebert.courses;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryListener;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryState;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.core.retry.Retryable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Supplies the {@link OverpassExchange} used to call the Overpass API.
 * The {@link RestClient.Builder} comes from {@code spring-boot-starter-restclient}.
 * HTTP 502 is retried three times, one second apart. Other failures are not retried.
 */
@Configuration
@Slf4j
class OverpassRestClientConfiguration {
        @Bean
        OverpassExchange overpassExchange(final RestClient.@NonNull Builder restClientBuilder) {
                return exchange(restClientBuilder, badGatewayPolicy());
        }

        /**
         * Three retries and a one-second delay are the {@link RetryPolicy} defaults.
         * Only HTTP 502 matches the predicate.
         */
        static @NonNull RetryPolicy badGatewayPolicy() {
                return RetryPolicy.builder().predicate(OverpassRestClientConfiguration::isBadGateway).build();
        }

        static @NonNull OverpassExchange exchange(
                        final RestClient.@NonNull Builder restClientBuilder,
                        @NonNull final RetryPolicy retryPolicy
        ) {
                final RestClient restClient = restClientBuilder.build();
                final RetryTemplate retryTemplate = new RetryTemplate(retryPolicy);
                retryTemplate.setRetryListener(new RetryListener() {
                        @Override
                        public void beforeRetry(
                                        final RetryPolicy policy,
                                        final Retryable<?> retryable,
                                        final RetryState state
                        ) {
                                log.warn("Retrying Overpass request after HTTP 502, retry {}", state.getRetryCount());
                        }
                });
                return (final String url, final String userAgent, final String data) -> retryTemplate.invoke(() -> post(
                                restClient,
                                url,
                                userAgent,
                                data
                ));
        }

        static boolean isBadGateway(final Throwable throwable) {
                return throwable instanceof RestClientResponseException response
                                && response.getStatusCode().isSameCodeAs(HttpStatus.BAD_GATEWAY);
        }

        private static String post(
                        final RestClient restClient,
                        final String url,
                        final String userAgent,
                        final String data
        ) {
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
        }
}

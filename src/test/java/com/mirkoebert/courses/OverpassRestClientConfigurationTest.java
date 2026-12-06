package com.mirkoebert.courses;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OverpassRestClientConfigurationTest {
        private static final String URL = "https://overpass-api.de/api/interpreter";
        private static final String USER_AGENT = "giotg/1.0 (mirko@ebert-p.com)";
        private ListAppender<ILoggingEvent> logAppender;

        @BeforeEach
        void setUp() {
                logAppender = new ListAppender<>();
                logAppender.start();
                logger().addAppender(logAppender);
        }

        @AfterEach
        void tearDown() {
                logger().detachAppender(logAppender);
                logAppender.stop();
        }

        @Test
        void post_returnsBody_whenBadGatewayIsFollowedBySuccess() {
                final RestClient.Builder builder = RestClient.builder();
                final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
                server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));
                server.expect(requestTo(URL)).andRespond(withSuccess("ok", MediaType.TEXT_PLAIN));
                final OverpassExchange cut = exchange(builder);

                final String body = cut.post(URL, USER_AGENT, "query");

                assertThat(body).isEqualTo("ok");
                assertThat(warnings()).isNotEmpty();
                server.verify();
        }

        @Test
        void post_throwsBadGateway_whenAllAttemptsReturn502() {
                final RestClient.Builder builder = RestClient.builder();
                final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
                server.expect(ExpectedCount.times(4), requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));
                final OverpassExchange cut = exchange(builder);

                assertThatThrownBy(() -> cut.post(URL, USER_AGENT, "query"))
                        .isInstanceOfSatisfying(RestClientResponseException.class, exception -> assertThat(exception
                                .getStatusCode()
                                .isSameCodeAs(HttpStatus.BAD_GATEWAY)
                        )
                                .isTrue());
                assertThat(warnings()).isNotEmpty();
                server.verify();
        }

        @Test
        void post_throwsBadRequest_withoutRetry() {
                final RestClient.Builder builder = RestClient.builder();
                final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
                server.expect(ExpectedCount.once(), requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_REQUEST));
                final OverpassExchange cut = exchange(builder);

                assertThatThrownBy(() -> cut.post(URL, USER_AGENT, "query"))
                        .isInstanceOfSatisfying(RestClientResponseException.class, exception -> assertThat(exception
                                .getStatusCode()
                                .isSameCodeAs(HttpStatus.BAD_REQUEST)
                        )
                                .isTrue());
                assertThat(warnings()).isEmpty();
                server.verify();
        }

        private static OverpassExchange exchange(final RestClient.Builder builder) {
                final RetryPolicy policy = RetryPolicy
                        .builder()
                        .delay(Duration.ZERO)
                        .predicate(OverpassRestClientConfiguration::isBadGateway)
                        .build();
                return OverpassRestClientConfiguration.exchange(builder, policy);
        }

        private List<ILoggingEvent> warnings() {
                return logAppender.list
                        .stream()
                        .filter(event -> Level.WARN.equals(event.getLevel()))
                        .toList();
        }

        private static Logger logger() {
                return (Logger) LoggerFactory.getLogger(OverpassRestClientConfiguration.class);
        }
}

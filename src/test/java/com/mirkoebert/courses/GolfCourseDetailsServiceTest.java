package com.mirkoebert.courses;

import com.mirkoebert.playedrounds.GolfCourse;
import com.mirkoebert.playedrounds.Hole;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GolfCourseDetailsServiceTest {

        private static final String OVERPASS_URL = "https://overpass-api.de/api/interpreter";
        private static final String USER_AGENT = "giotg/1.0 (mirko@ebert-p.com)";
        private static final long AREA_ID_OFFSET = 3_600_000_000L;
        private static final String FISCHLAND_NAME = "Golfclub \"Zum Fischland\" e.V.";
        private static final long FISCHLAND_RELATION_ID = 22076080L;
        private static final String TESSIN_NAME = "Golfplatz Tessin";
        private static final long TESSIN_RELATION_ID = 22068593L;

        private GolfCourseDetailsService cut;
        private MockRestServiceServer server;
        private ListAppender<ILoggingEvent> logAppender;
        private Level previousLevel;

        @BeforeEach
        void setUp() {
                final Logger logger = coursesLogger();
                previousLevel = logger.getLevel();
                logger.setLevel(Level.ERROR);
                logAppender = new ListAppender<>();
                logAppender.start();
                logger.addAppender(logAppender);

                final RestClient.Builder builder = RestClient.builder();
                server = MockRestServiceServer.bindTo(builder).build();
                cut = new GolfCourseDetailsService(new OpemStreetmapSecondaryController(builder));
        }

        @AfterEach
        void tearDown() {
                final Logger logger = coursesLogger();
                logger.detachAppender(logAppender);
                logAppender.stop();
                logger.setLevel(previousLevel);
        }

        @Test
        void findDetails_returnsCourse_whenOverpassReturnsPars() throws IOException {
                expectOverpass(FISCHLAND_RELATION_ID, withSuccess(fixture("fischland.json"), MediaType.APPLICATION_JSON));

                final GolfCourse course = cut.findDetails(new GolfCourseOs(FISCHLAND_NAME, FISCHLAND_RELATION_ID));

                server.verify();
                assertThat(course).isNotNull();
                assertThat(course.getName()).isEqualTo(FISCHLAND_NAME);
                assertThat(course.getHoles()).hasSize(9);
                assertThat(course.getHoles()).extracting(Hole::getNumber).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9);
                assertThat(course.getHoles()).extracting(Hole::getPar).containsExactly(5, 4, 3, 5, 3, 4, 4, 3, 4);
                assertThat(errorLogs()).isEmpty();
        }

        @Test
        void findDetails_returnsNull_whenParsAreMissing() throws IOException {
                expectOverpass(TESSIN_RELATION_ID, withSuccess(fixture("tessin.json"), MediaType.APPLICATION_JSON));

                final GolfCourse course = cut.findDetails(new GolfCourseOs(TESSIN_NAME, TESSIN_RELATION_ID));

                server.verify();
                assertThat(course).isNull();
                assertThat(errorLogs()).isNotEmpty();
        }

        @Test
        void findDetails_returnsNull_whenOverpassTimesOut() {
                expectOverpass(FISCHLAND_RELATION_ID, (final ClientHttpRequest request) -> {
                        throw new ResourceAccessException(
                                        "Read timed out", new SocketTimeoutException("Read timed out"));
                });

                final GolfCourse course = cut.findDetails(new GolfCourseOs(FISCHLAND_NAME, FISCHLAND_RELATION_ID));

                server.verify();
                assertThat(course).isNull();
                assertThat(errorLogs()).isNotEmpty();
        }

        @Test
        void findDetails_returnsNull_whenAreaIdIsRejected() {
                expectOverpass(1L, withStatus(HttpStatus.BAD_REQUEST)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body("{\"remark\":\"runtime error: Area not found\"}"));

                final GolfCourse course = cut.findDetails(new GolfCourseOs("Unknown", 1L));

                server.verify();
                assertThat(course).isNull();
                assertThat(errorLogs()).isNotEmpty();
        }

        private void expectOverpass(final long relationId, final ResponseCreator responseCreator) {
                final String query = overpassQuery(relationId);
                server.expect(requestTo(OVERPASS_URL))
                                .andExpect(method(HttpMethod.POST))
                                .andExpect(header("User-Agent", USER_AGENT))
                                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                                .andExpect((final ClientHttpRequest request) -> assertDecodedFormBody(request, query))
                                .andRespond(responseCreator);
        }

        private static void assertDecodedFormBody(final ClientHttpRequest request, final String query) {
                final byte[] rawBody = ((MockClientHttpRequest) request).getBodyAsBytes();
                final String decoded = URLDecoder.decode(new String(rawBody, StandardCharsets.UTF_8), StandardCharsets.UTF_8);
                assertThat(decoded).contains("data=");
                assertThat(decoded).contains(query);
                assertThat(formField(decoded, "data")).isEqualTo(query);
        }

        private static String overpassQuery(final long relationId) {
                final long areaId = relationId + AREA_ID_OFFSET;
                return "[out:json][timeout:60]; area(id:" + areaId + ")->.a; way[\"golf\"=\"hole\"](area.a); out tags;";
        }

        private static String formField(final String decodedBody, final String name) {
                final String prefix = name + "=";
                return Arrays.stream(decodedBody.split("&", -1))
                                .filter(pair -> pair.startsWith(prefix) || pair.equals(name))
                                .map(pair -> pair.startsWith(prefix) ? pair.substring(prefix.length()) : "")
                                .findFirst()
                                .orElse("");
        }

        private static byte[] fixture(final String name) throws IOException {
                final ClassPathResource resource = new ClassPathResource(name);
                return Files.readAllBytes(resource.getFile().toPath());
        }

        private List<ILoggingEvent> errorLogs() {
                return logAppender.list.stream()
                                .filter(event -> Level.ERROR.equals(event.getLevel()))
                                .toList();
        }

        private static Logger coursesLogger() {
                return (Logger) LoggerFactory.getLogger("com.mirkoebert.courses");
        }
}

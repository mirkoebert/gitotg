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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GolfCourseDetailsServiceTest {
        private static final String OVERPASS_URL = "https://overpass-api.de/api/interpreter";
        private static final String USER_AGENT = "giotg/1.0 (mirko@ebert-p.com)";
        private static final long AREA_ID_OFFSET = 3_600_000_000L;
        private static final String FISCHLAND_NAME = "Golfclub \"Zum Fischland\" e.V.";
        private static final long FISCHLAND_RELATION_ID = 22076080L;
        private static final String TESSIN_NAME = "Golfplatz Tessin";
        private static final long TESSIN_RELATION_ID = 22068593L;
        @Mock
        private OverpassExchange exchange;
        private OpemStreetmapSecondaryController openStreetMap;
        private GolfCourseDetailsService cut;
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

                openStreetMap = spy(new OpemStreetmapSecondaryController(exchange));
                cut = new GolfCourseDetailsService(openStreetMap);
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
                when(exchange.post(anyString(), anyString(), anyString())).thenReturn(fixture("fischland.json"));

                final GolfCourse course = cut.findDetails(new GolfCourseOs(FISCHLAND_NAME, FISCHLAND_RELATION_ID));

                verifyOverpass(FISCHLAND_RELATION_ID);
                assertThat(course).isNotNull();
                assertThat(course.getName()).isEqualTo(FISCHLAND_NAME);
                assertThat(course.getHoles()).hasSize(9);
                assertThat(course.getHoles()).extracting(Hole::getNumber).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9);
                assertThat(course.getHoles()).extracting(Hole::getPar).containsExactly(5, 4, 3, 5, 3, 4, 4, 3, 4);
                assertThat(errorLogs()).isEmpty();
        }

        @Test
        void findDetails_returnsNull_whenOverpassJsonIsBroken() {
                when(exchange.post(anyString(), anyString(), anyString())).thenReturn("{not json");

                final GolfCourse course = cut.findDetails(new GolfCourseOs(FISCHLAND_NAME, FISCHLAND_RELATION_ID));

                verifyOverpass(FISCHLAND_RELATION_ID);
                assertThat(course).isNull();
                assertThat(errorLogs())
                        .extracting(ILoggingEvent::getFormattedMessage)
                        .anyMatch(message -> message.contains("unreadable"));
        }

        @Test
        void findDetails_returnsNull_whenParsAreMissing() throws IOException {
                when(exchange.post(anyString(), anyString(), anyString())).thenReturn(fixture("tessin.json"));

                final GolfCourse course = cut.findDetails(new GolfCourseOs(TESSIN_NAME, TESSIN_RELATION_ID));

                verifyOverpass(TESSIN_RELATION_ID);
                assertThat(course).isNull();
                assertThat(errorLogs()).isNotEmpty();
        }

        @Test
        void findDetails_returnsNull_whenOverpassTimesOut() {
                when(exchange.post(anyString(), anyString(), anyString()))
                        .thenThrow(
                                        new RestClientException(
                                                        "Read timed out",
                                                        new SocketTimeoutException("Read timed out")
                                        )
                        );

                final GolfCourse course = cut.findDetails(new GolfCourseOs(FISCHLAND_NAME, FISCHLAND_RELATION_ID));

                verifyOverpass(FISCHLAND_RELATION_ID);
                assertThat(course).isNull();
                assertThat(errorLogs()).isNotEmpty();
        }

        @Test
        void findDetails_returnsNull_whenAreaIdIsRejected() {
                when(exchange.post(anyString(), anyString(), anyString()))
                        .thenThrow(
                                        new RestClientResponseException(
                                                        "runtime error: Area not found",
                                                        HttpStatus.BAD_REQUEST,
                                                        "Bad Request",
                                                        null,
                                                        "{\"remark\":\"runtime error: Area not found\"}".getBytes(
                                                                        StandardCharsets.UTF_8
                                                        ),
                                                        StandardCharsets.UTF_8
                                        )
                        );

                final GolfCourse course = cut.findDetails(new GolfCourseOs("Unknown", 1L));

                verifyOverpass(1L);
                assertThat(course).isNull();
                assertThat(errorLogs()).isNotEmpty();
        }

        private void verifyOverpass(final long relationId) {
                verify(openStreetMap).fetchHoleWays(relationId);
                verify(exchange).post(OVERPASS_URL, USER_AGENT, overpassQuery(relationId));
        }

        private static String overpassQuery(final long relationId) {
                final long areaId = relationId + AREA_ID_OFFSET;
                return "[out:json][timeout:60]; area(id:"
                                + areaId
                                + ")->.a; way[\"golf\"=\"hole\"](area.a); out tags;";
        }

        private static String fixture(final String name) throws IOException {
                final ClassPathResource resource = new ClassPathResource(name);
                return Files.readString(resource.getFile().toPath());
        }

        private List<ILoggingEvent> errorLogs() {
                return logAppender.list
                        .stream()
                        .filter(event -> Level.ERROR.equals(event.getLevel()))
                        .toList();
        }

        private static Logger coursesLogger() {
                return (Logger) LoggerFactory.getLogger("com.mirkoebert.courses");
        }
}

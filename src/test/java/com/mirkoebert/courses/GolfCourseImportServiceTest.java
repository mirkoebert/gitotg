package com.mirkoebert.courses;

import com.mirkoebert.playedrounds.GolfCourse;
import com.mirkoebert.playedrounds.GolfCourseRepository;
import com.mirkoebert.playedrounds.Hole;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import java.text.Collator;
import java.util.Comparator;
import java.util.Locale;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GolfCourseImportServiceTest {
        private static final GolfCourseOs STORED = new GolfCourseOs("North", 11L);
        private static final GolfCourseOs AVAILABLE = new GolfCourseOs("South", 22L);
        @Mock
        private GolfCourseOsService golfCourseOsService;
        @Mock
        private GolfCourseDetailsService golfCourseDetailsService;
        @Mock
        private GolfCourseRepository golfCourseRepository;
        private GolfCourseImportService cut;
        private ListAppender<ILoggingEvent> logAppender;
        private Level previousLevel;

        @BeforeEach
        void setUp() {
                final Logger logger = importLogger();
                previousLevel = logger.getLevel();
                logger.setLevel(Level.ERROR);
                logAppender = new ListAppender<>();
                logAppender.start();
                logger.addAppender(logAppender);
                cut = new GolfCourseImportService(golfCourseOsService, golfCourseDetailsService, golfCourseRepository);
        }

        @AfterEach
        void tearDown() {
                final Logger logger = importLogger();
                logger.detachAppender(logAppender);
                logAppender.stop();
                logger.setLevel(previousLevel);
        }

        @Test
        void findImportable_idAlreadyStored_omitsThatIdAndKeepsAnother() {
                when(golfCourseOsService.findAll()).thenReturn(List.of(STORED, AVAILABLE));
                when(golfCourseRepository.findAll()).thenReturn(List.of(storedCourse()));

                assertThat(cut.findImportable()).containsExactly(AVAILABLE);
        }

        @Test
        void findImportable_sortsByGermanNameIgnoringCase() {
                final GolfCourseOs zoo = new GolfCourseOs("Zoo", 3L);
                final GolfCourseOs alpha = new GolfCourseOs("alpha", 1L);
                final GolfCourseOs aeppel = new GolfCourseOs("Äppel", 2L);
                when(golfCourseOsService.findAll()).thenReturn(List.of(zoo, alpha, aeppel));
                when(golfCourseRepository.findAll()).thenReturn(List.of());

                assertThat(cut.findImportable())
                        .extracting(GolfCourseOs::name)
                        .isSortedAccordingTo(germanNameOrder())
                        .containsExactly("alpha", "Äppel", "Zoo");
        }

        @Test
        void importCourse_unknownId_returnsFalse() {
                when(golfCourseOsService.findAll()).thenReturn(List.of(STORED, AVAILABLE));

                assertThat(cut.importCourse(99L)).isFalse();

                verifyNoInteractions(golfCourseDetailsService);
                verify(golfCourseRepository, never()).save(any());
                assertThat(logAppender.list).isNotEmpty();
        }

        @Test
        void importCourse_detailsNull_returnsFalse() {
                when(golfCourseOsService.findAll()).thenReturn(List.of(STORED, AVAILABLE));
                when(golfCourseDetailsService.findDetails(AVAILABLE)).thenReturn(null);

                assertThat(cut.importCourse(AVAILABLE.id())).isFalse();

                verify(golfCourseDetailsService).findDetails(AVAILABLE);
                verify(golfCourseRepository, never()).save(any());
                assertThat(logAppender.list).isNotEmpty();
        }

        @Test
        void importCourse_detailsPresent_savesWithOsmId() {
                when(golfCourseOsService.findAll()).thenReturn(List.of(STORED, AVAILABLE));
                final GolfCourse course = courseWithHole();
                when(golfCourseDetailsService.findDetails(AVAILABLE)).thenReturn(course);
                when(golfCourseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

                assertThat(cut.importCourse(AVAILABLE.id())).isTrue();

                final ArgumentCaptor<GolfCourse> saved = ArgumentCaptor.forClass(GolfCourse.class);
                verify(golfCourseRepository).save(saved.capture());
                assertThat(saved.getValue()).isSameAs(course);
                assertThat(course.getOsmId()).isEqualTo(AVAILABLE.id());
        }

        @Test
        void importCourse_emptyHoles_returnsFalse() {
                when(golfCourseOsService.findAll()).thenReturn(List.of(STORED, AVAILABLE));
                final GolfCourse course = GolfCourse.builder().name(AVAILABLE.name()).holes(List.of()).build();
                when(golfCourseDetailsService.findDetails(AVAILABLE)).thenReturn(course);

                assertThat(cut.importCourse(AVAILABLE.id())).isFalse();

                verify(golfCourseRepository, never()).save(any());
                assertThat(logAppender.list).isNotEmpty();
        }

        @Test
        void importCourse_nullHoles_returnsFalse() {
                when(golfCourseOsService.findAll()).thenReturn(List.of(STORED, AVAILABLE));
                final GolfCourse course = courseWithHole();
                course.setHoles(null);
                when(golfCourseDetailsService.findDetails(AVAILABLE)).thenReturn(course);

                assertThat(cut.importCourse(AVAILABLE.id())).isFalse();

                verify(golfCourseRepository, never()).save(any());
                assertThat(logAppender.list).isNotEmpty();
        }

        @Test
        void importCourse_saveThrows_returnsFalse() {
                when(golfCourseOsService.findAll()).thenReturn(List.of(STORED, AVAILABLE));
                final GolfCourse course = courseWithHole();
                when(golfCourseDetailsService.findDetails(AVAILABLE)).thenReturn(course);
                when(golfCourseRepository.save(any())).thenThrow(new RuntimeException("save failed"));

                assertThat(cut.importCourse(AVAILABLE.id())).isFalse();

                assertThat(logAppender.list).isNotEmpty();
        }

        @Test
        void removeCoursesWithoutHoles_deletesOnlyCoursesWithoutHoles() {
                final GolfCourse empty = storedCourse();
                final GolfCourse withHole = courseWithHole();
                withHole.setOsmId(AVAILABLE.id());
                when(golfCourseRepository.findAll()).thenReturn(List.of(empty, withHole));

                cut.removeCoursesWithoutHoles();

                final ArgumentCaptor<Iterable<GolfCourse>> deleted = iterableCaptor();
                verify(golfCourseRepository).deleteAll(deleted.capture());
                assertThat(deleted.getValue()).containsExactly(empty);
        }

        @Test
        void removeCoursesWithoutHoles_nullHoles_deletesCourse() {
                final GolfCourse course = storedCourse();
                course.setHoles(null);
                when(golfCourseRepository.findAll()).thenReturn(List.of(course));

                cut.removeCoursesWithoutHoles();

                final ArgumentCaptor<Iterable<GolfCourse>> deleted = iterableCaptor();
                verify(golfCourseRepository).deleteAll(deleted.capture());
                assertThat(deleted.getValue()).containsExactly(course);
        }

        @Test
        void removeCoursesWithoutHoles_storedMissing_deletesNothing() {
                when(golfCourseRepository.findAll()).thenReturn(null);

                cut.removeCoursesWithoutHoles();

                verify(golfCourseRepository, never()).deleteAll(anyIterable());
                assertThat(logAppender.list).isNotEmpty();
        }

        @Test
        void removeCoursesWithoutHoles_deleteThrows_doesNotThrow() {
                when(golfCourseRepository.findAll()).thenReturn(List.of(storedCourse()));
                doThrow(new RuntimeException("delete failed"))
                        .when(golfCourseRepository)
                        .deleteAll(anyIterable());

                cut.removeCoursesWithoutHoles();

                assertThat(logAppender.list).isNotEmpty();
        }

        private static GolfCourse courseWithHole() {
                return GolfCourse
                        .builder()
                        .name(AVAILABLE.name())
                        .holes(List.of(Hole.builder().number(1).par(4).build()))
                        .build();
        }

        private static GolfCourse storedCourse() {
                return GolfCourse.builder().osmId(STORED.id()).name("already stored").holes(List.of()).build();
        }

        @SuppressWarnings("unchecked")
        private static ArgumentCaptor<Iterable<GolfCourse>> iterableCaptor() {
                return ArgumentCaptor.forClass(Iterable.class);
        }

        private static Logger importLogger() {
                return (Logger) LoggerFactory.getLogger(GolfCourseImportService.class);
        }

        private static Comparator<String> germanNameOrder() {
                final Collator collator = Collator.getInstance(Locale.GERMAN);
                collator.setStrength(Collator.SECONDARY);
                return (left, right) -> collator.compare(left, right);
        }
}

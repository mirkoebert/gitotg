package com.mirkoebert.playedrounds;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GolfCourseCatalogTest {
        private final GolfCourseRepository golfCourseRepository = mock(GolfCourseRepository.class);
        private final GolfCourseCatalog cut = new GolfCourseCatalog(golfCourseRepository);

        @Test
        void findAll_keepsCatalogOrder_andAppendsStoredCoursesInGermanOrder() {
                when(golfCourseRepository.findAll()).thenReturn(List.of(
                                course("Seeplatz", 2L, 4),
                                course("Moorplatz", 1L, 3, 4)
                ));

                assertThat(cut.findAll())
                        .extracting(GolfCourse::getName)
                        .containsExactly("Fischland", "Tessin", "Grambek", "Moorplatz", "Seeplatz");
        }

        @Test
        void findAll_dropsStoredCourse_whenNameMatchesCatalog() {
                when(golfCourseRepository.findAll()).thenReturn(List.of(course("Fischland", 9L, 4)));

                assertThat(cut.findAll()).extracting(GolfCourse::getName).containsExactly(
                                "Fischland",
                                "Tessin",
                                "Grambek"
                );
        }

        @Test
        void findAll_dropsStoredCourse_whenNameIsBlankOrHolesAreEmpty() {
                final List<GolfCourse> stored = new ArrayList<>();
                stored.add(course("  ", 1L, 4));
                stored.add(course(null, 2L, 4));
                stored.add(course("Nord", 3L));
                stored.add(null);
                stored.add(course("Nordplatz", 4L, 5));
                when(golfCourseRepository.findAll()).thenReturn(stored);

                assertThat(cut.findAll())
                        .extracting(GolfCourse::getName)
                        .containsExactly("Fischland", "Tessin", "Grambek", "Nordplatz");
        }

        @Test
        void findAll_keepsLowerOsmId_whenStoredNamesMatch() {
                when(golfCourseRepository.findAll()).thenReturn(List.of(
                                course("Nordplatz", 9L, 4),
                                course("Nordplatz", 3L, 5)
                ));

                assertThat(cut.findAll())
                        .filteredOn(course -> "Nordplatz".equals(course.getName()))
                        .extracting(GolfCourse::getOsmId)
                        .containsExactly(3L);
        }

        @Test
        void findAll_returnsCatalog_whenRepositoryResultIsNull() {
                when(golfCourseRepository.findAll()).thenReturn(null);

                assertThat(cut.findAll()).extracting(GolfCourse::getName).containsExactly(
                                "Fischland",
                                "Tessin",
                                "Grambek"
                );
        }

        @Test
        void findByName_returnsCatalogCourse_beforeStoredCourse() {
                when(golfCourseRepository.findAll()).thenReturn(List.of(course("Fischland", 9L, 3)));

                assertThat(cut.findByName("Fischland")).get().extracting(GolfCourse::getOsmId).isEqualTo(0L);
        }

        @Test
        void findByName_returnsStoredCourse_whenNameIsNotInCatalog() {
                when(golfCourseRepository.findAll()).thenReturn(List.of(course("Nordplatz", 4L, 5, 4)));

                assertThat(cut.findByName("Nordplatz")).get().extracting(GolfCourse::getHoles).asList().hasSize(2);
        }

        @Test
        void findByName_returnsEmpty_whenNameIsMissing() {
                assertThat(cut.findByName("  ")).isEmpty();
                assertThat(cut.findByName(null)).isEmpty();
        }

        private static GolfCourse course(final String name, final long osmId, final int... pars) {
                return GolfCourse
                        .builder()
                        .osmId(osmId)
                        .name(name)
                        .holes(IntStream
                                .range(0, pars.length)
                                .mapToObj(i -> Hole.builder().number(i + 1).par(pars[i]).build())
                                .toList()
                        )
                        .build();
        }
}

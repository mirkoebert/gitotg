package com.mirkoebert.playedrounds;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import java.time.LocalDate;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@Import({OverParCountFunction.class, GolfCourseCatalog.class})
@MockitoBean(types = GolfCourseRepository.class)
class OverParCountFunctionTest {
        @Autowired
        private OverParCountFunction cut;

        private static PlayedRoundDto round(final String courseName, final Integer... strokes) {
                return PlayedRoundDto
                        .builder()
                        .courseName(courseName)
                        .selectedDate(LocalDate.of(2026, 1, 1))
                        .holeStrokes(List.of(strokes))
                        .lostBalls(0)
                        .build();
        }

        @Test
        void count_countsHolesAtOrOverEachThreshold() {
                // Fischland pars: 5,4,3,5,3,4,4,3,4
                // hole 1 is 1 over, hole 5 is 2 over
                PlayedRoundDto round = round("Fischland", 6, 4, 3, 5, 5, 4, 4, 3, 4);

                assertThat(cut.count(round, OverParCountFunction.BOGEY_OR_WORSE)).isEqualTo(2);
                assertThat(cut.count(round, OverParCountFunction.DOUBLE_BOGEY_OR_WORSE)).isEqualTo(1);
        }

        @Test
        void count_returnsZero_whenNoHoleIsOverPar() {
                PlayedRoundDto round = round("Fischland", 5, 4, 3, 5, 3, 4, 4, 3, 4);

                assertThat(cut.count(round, OverParCountFunction.BOGEY_OR_WORSE)).isZero();
                assertThat(cut.count(round, OverParCountFunction.DOUBLE_BOGEY_OR_WORSE)).isZero();
        }

        @Test
        void count_returnsZero_whenCourseUnknown() {
                PlayedRoundDto round = round("Unknown", 6, 4, 7);

                assertThat(cut.count(round, OverParCountFunction.BOGEY_OR_WORSE)).isZero();
                assertThat(cut.count(round, OverParCountFunction.DOUBLE_BOGEY_OR_WORSE)).isZero();
        }

        @Test
        void count_returnsZero_whenHoleCountMismatches() {
                PlayedRoundDto round = round("Fischland", 6, 4);

                assertThat(cut.count(round, OverParCountFunction.BOGEY_OR_WORSE)).isZero();
                assertThat(cut.count(round, OverParCountFunction.DOUBLE_BOGEY_OR_WORSE)).isZero();
        }
}

package com.mirkoebert.welcome;

import com.mirkoebert.handicap.HcpRepository;
import com.mirkoebert.handicap.HcpScoreEntity;
import com.mirkoebert.playedrounds.CourseService;
import com.mirkoebert.playedrounds.PlayedRoundRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SampleDataService {
        private static final String COURSE_NAME = "Fischland";
        private static final int ROUND_DAY = 15;
        private static final Integer LOST_BALLS = 1;
        private static final List<Integer> PAR_STROKES = List.of(5, 4, 3, 5, 3, 4, 4, 3, 4);
        private final HcpRepository hcpRepository;
        private final PlayedRoundRepository playedRoundRepository;
        private final CourseService courseService;

        public boolean isNewUser(@Nullable final String userId) {
                log.info("isNewUser start userId={}", userId);
                final boolean isNew = hasNoRows(userId);
                log.info("isNewUser end userId={} new={}", userId, isNew);
                return isNew;
        }

        @Transactional
        public void createExampleData(@Nullable final String userId) {
                log.info("createExampleData start userId={}", userId);
                try {
                        if (userId == null || userId.isBlank()) {
                                log.info("User id is missing; example data was not inserted");
                                return;
                        }
                        if (!isNewUser(userId)) {
                                log.info("User {} is not new; example data was not inserted", userId);
                                return;
                        }
                        final int thisYear = LocalDate.now().getYear();
                        final int lastYear = thisYear - 1;
                        exampleRoundDates(thisYear, lastYear).forEach(date -> submitExampleRound(userId, date));
                        exampleHandicaps(thisYear, lastYear)
                                .forEach(entry -> saveHandicap(userId, entry.date(), entry.hcp()));
                } finally {
                        log.info("createExampleData end userId={}", userId);
                }
        }

        private boolean hasNoRows(@Nullable final String userId) {
                if (userId == null || userId.isBlank()) {
                        log.info("User id is missing; user is not new");
                        return false;
                }
                final boolean noHandicap = hcpRepository.countByUserId(userId) == 0;
                final boolean noRounds = playedRoundRepository.findByUserId(userId).isEmpty();
                return noHandicap && noRounds;
        }

        private static List<LocalDate> exampleRoundDates(final int thisYear, final int lastYear) {
                return List.of(
                                LocalDate.of(thisYear, Month.FEBRUARY, ROUND_DAY),
                                LocalDate.of(thisYear, Month.JUNE, ROUND_DAY),
                                LocalDate.of(thisYear, Month.OCTOBER, ROUND_DAY),
                                LocalDate.of(lastYear, Month.MARCH, ROUND_DAY),
                                LocalDate.of(lastYear, Month.JULY, ROUND_DAY),
                                LocalDate.of(lastYear, Month.NOVEMBER, ROUND_DAY)
                );
        }

        private static List<ExampleHandicap> exampleHandicaps(final int thisYear, final int lastYear) {
                return List.of(
                                new ExampleHandicap(LocalDate.of(lastYear, Month.MARCH, ROUND_DAY), 36d),
                                new ExampleHandicap(LocalDate.of(lastYear, Month.SEPTEMBER, ROUND_DAY), 34d),
                                new ExampleHandicap(LocalDate.of(thisYear, Month.MARCH, ROUND_DAY), 33.2d),
                                new ExampleHandicap(LocalDate.of(thisYear, Month.SEPTEMBER, ROUND_DAY), 32.1d)
                );
        }

        private void submitExampleRound(final String userId, final LocalDate date) {
                final boolean saved = courseService.submitRound(userId, COURSE_NAME, date, PAR_STROKES, LOST_BALLS);
                if (!saved) {
                        log.error("Example round was not saved for user {} on {}", userId, date);
                        throw new IllegalStateException("Example round was not saved for " + date);
                }
        }

        private void saveHandicap(final String userId, final LocalDate date, final double hcp) {
                hcpRepository.save(HcpScoreEntity.builder().userId(userId).date(date).hcp(hcp).build());
        }

        private record ExampleHandicap(LocalDate date, double hcp) {}
}

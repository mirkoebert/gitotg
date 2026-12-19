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
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

@Service
@RequiredArgsConstructor
@Slf4j
public class SampleDataService {
        private static final String COURSE_NAME = "Fischland";
        private static final int EARLIEST_DAY = 1;
        private static final int LATEST_DAY = 28;
        private static final int STROKE_OFFSET_MIN = -1;
        private static final int STROKE_OFFSET_MAX_EXCLUSIVE = 4;
        private static final int LOST_BALLS_MAX_EXCLUSIVE = 5;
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
                        final RandomGenerator random = ThreadLocalRandom.current();
                        exampleRoundDates(thisYear, lastYear, random).forEach(date -> submitExampleRound(
                                        userId,
                                        date,
                                        random
                        ));
                        exampleHandicaps(thisYear, lastYear, random).forEach(entry -> saveHandicap(
                                        userId,
                                        entry.date(),
                                        entry.hcp()
                        ));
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

        private static List<LocalDate> exampleRoundDates(
                        final int thisYear,
                        final int lastYear,
                        final RandomGenerator random
        ) {
                return List.of(
                                LocalDate.of(thisYear, Month.FEBRUARY, randomDay(random)),
                                LocalDate.of(thisYear, Month.JUNE, randomDay(random)),
                                LocalDate.of(thisYear, Month.OCTOBER, randomDay(random)),
                                LocalDate.of(lastYear, Month.MARCH, randomDay(random)),
                                LocalDate.of(lastYear, Month.JULY, randomDay(random)),
                                LocalDate.of(lastYear, Month.NOVEMBER, randomDay(random))
                );
        }

        private static List<ExampleHandicap> exampleHandicaps(
                        final int thisYear,
                        final int lastYear,
                        final RandomGenerator random
        ) {
                return List.of(
                                new ExampleHandicap(LocalDate.of(lastYear, Month.MARCH, randomDay(random)), 36d),
                                new ExampleHandicap(LocalDate.of(lastYear, Month.SEPTEMBER, randomDay(random)), 34d),
                                new ExampleHandicap(LocalDate.of(thisYear, Month.MARCH, randomDay(random)), 33.2d),
                                new ExampleHandicap(LocalDate.of(thisYear, Month.SEPTEMBER, randomDay(random)), 32.1d)
                );
        }

        private static int randomDay(final RandomGenerator random) {
                return random.nextInt(EARLIEST_DAY, LATEST_DAY + 1);
        }

        private static List<Integer> randomStrokes(final RandomGenerator random) {
                return PAR_STROKES
                        .stream()
                        .map(par -> Math.max(1, par + random.nextInt(STROKE_OFFSET_MIN, STROKE_OFFSET_MAX_EXCLUSIVE)))
                        .toList();
        }

        private void submitExampleRound(final String userId, final LocalDate date, final RandomGenerator random) {
                final List<Integer> strokes = randomStrokes(random);
                final int lostBalls = random.nextInt(LOST_BALLS_MAX_EXCLUSIVE);
                log.info("Example round for user {} on {} strokes {} lost balls {}", userId, date, strokes, lostBalls);
                final boolean saved = courseService.submitRound(userId, COURSE_NAME, date, strokes, lostBalls);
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

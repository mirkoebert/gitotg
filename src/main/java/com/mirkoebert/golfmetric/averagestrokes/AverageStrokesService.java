package com.mirkoebert.golfmetric.averagestrokes;

import com.mirkoebert.playedrounds.GolfCourse;
import com.mirkoebert.playedrounds.GolfCourseCatalog;
import com.mirkoebert.playedrounds.Hole;
import com.mirkoebert.playedrounds.PlayedRoundEntity;
import com.mirkoebert.playedrounds.PlayedRoundLookup;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.AbstractMap;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Slf4j
public class AverageStrokesService {
        private static final int ROUND_WINDOW = 10;
        private final GolfCourseCatalog catalog;
        private final PlayedRoundLookup playedRoundLookup;

        public @NonNull Map<YearMonth, AverageStrokesPoint> averagesByMonth(
                        final String userId,
                        final List<PlayedRoundEntity> rounds,
                        final YearMonth start,
                        final YearMonth end
        ) {
                log.info(
                                "averagesByMonth user={} start={} end={} roundCount={}",
                                userId,
                                start,
                                end,
                                rounds == null ? null : rounds.size()
                );
                final List<PlayedRoundEntity> sorted = ownedRounds(userId, rounds, "averagesByMonth");
                if (sorted == null) {
                        log.info("averagesByMonth result 0");
                        return Map.of();
                }
                final Map<String, Optional<GolfCourse>> courses = new HashMap<>();
                final long buckets = ChronoUnit.MONTHS.between(start, end) + 1;
                final Map<YearMonth, AverageStrokesPoint> result = buckets <= 0
                                ? Map.of()
                                : Stream.iterate(start, month -> month.plusMonths(1))
                                        .limit(buckets)
                                        .map(month -> new AbstractMap.SimpleEntry<>(
                                                        month,
                                                        pointAt(sorted, month.atEndOfMonth(), false, courses)
                                        ))
                                        .filter(entry -> entry.getValue() != null)
                                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
                log.info("averagesByMonth result {}", result.size());
                return result;
        }

        public @NonNull Map<Year, AverageStrokesPoint> averagesByYear(
                        final String userId,
                        final List<PlayedRoundEntity> rounds,
                        final Year start,
                        final Year end
        ) {
                log.info(
                                "averagesByYear user={} start={} end={} roundCount={}",
                                userId,
                                start,
                                end,
                                rounds == null ? null : rounds.size()
                );
                final List<PlayedRoundEntity> sorted = ownedRounds(userId, rounds, "averagesByYear");
                if (sorted == null) {
                        log.info("averagesByYear result 0");
                        return Map.of();
                }
                final Map<String, Optional<GolfCourse>> courses = new HashMap<>();
                final long buckets = ChronoUnit.YEARS.between(start, end) + 1;
                final Map<Year, AverageStrokesPoint> result = buckets <= 0
                                ? Map.of()
                                : Stream.iterate(start, year -> year.plusYears(1))
                                        .limit(buckets)
                                        .map(year -> new AbstractMap.SimpleEntry<>(
                                                        year,
                                                        pointAt(
                                                                        sorted,
                                                                        LocalDate.of(year.getValue(), 12, 31),
                                                                        true,
                                                                        courses
                                                        )
                                        ))
                                        .filter(entry -> entry.getValue() != null)
                                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
                log.info("averagesByYear result {}", result.size());
                return result;
        }

        private @Nullable List<PlayedRoundEntity> ownedRounds(
                        final String userId,
                        final List<PlayedRoundEntity> rounds,
                        final String method
        ) {
                if (userId == null || rounds == null) {
                        log.info("{} skipped because user or rounds are null", method);
                        return null;
                }
                final long ignored = rounds.stream().filter(round -> round == null || round.getDate() == null).count();
                if (ignored > 0) {
                        log.info("Ignoring {} played rounds without a date for user {}", ignored, userId);
                }
                final long otherUsers = rounds.stream()
                                .filter(round -> round != null && round.getDate() != null && !userId.equals(round
                                                .getUserId()))
                                .count();
                if (otherUsers > 0) {
                        log.info("Ignoring {} played rounds for other users", otherUsers);
                }
                return rounds.stream()
                                .filter(round -> round != null && round.getDate() != null && userId.equals(round
                                                .getUserId()))
                                .sorted(Comparator.comparing(PlayedRoundEntity::getDate, Comparator.reverseOrder())
                                                .thenComparing(Comparator.comparingLong(PlayedRoundEntity::getId)
                                                                .reversed()))
                                .toList();
        }

        private @Nullable AverageStrokesPoint pointAt(
                        final List<PlayedRoundEntity> sortedNewestFirst,
                        final LocalDate cutoff,
                        final boolean useEveryRoundInCutoffYear,
                        final Map<String, Optional<GolfCourse>> courses
        ) {
                final List<PlayedRoundEntity> onOrBefore = sortedNewestFirst.stream()
                                .filter(round -> !round.getDate().isAfter(cutoff))
                                .toList();
                if (onOrBefore.size() < ROUND_WINDOW) {
                        return null;
                }
                final List<PlayedRoundEntity> window = window(onOrBefore, cutoff, useEveryRoundInCutoffYear);
                final String homeCourse = playedRoundLookup.mostPlayedCourse(onOrBefore.stream()
                                .filter(round -> round.getCourseName() != null)
                                .toList());
                return new AverageStrokesPoint(
                                meanTotal(window, homeCourse),
                                meanForPar(window, 3, courses),
                                meanForPar(window, 4, courses),
                                meanForPar(window, 5, courses)
                );
        }

        private static @NonNull List<PlayedRoundEntity> window(
                        final List<PlayedRoundEntity> onOrBeforeNewestFirst,
                        final LocalDate cutoff,
                        final boolean useEveryRoundInCutoffYear
        ) {
                if (!useEveryRoundInCutoffYear) {
                        return onOrBeforeNewestFirst.stream().limit(ROUND_WINDOW).toList();
                }
                final int year = cutoff.getYear();
                final List<PlayedRoundEntity> inYear = onOrBeforeNewestFirst.stream()
                                .filter(round -> round.getDate().getYear() == year)
                                .toList();
                if (inYear.size() >= ROUND_WINDOW) {
                        return inYear;
                }
                return onOrBeforeNewestFirst.stream().limit(ROUND_WINDOW).toList();
        }

        private @Nullable Double meanTotal(final List<PlayedRoundEntity> window, final @Nullable String homeCourse) {
                if (homeCourse == null) {
                        log.info("Home course is missing for average strokes");
                        return null;
                }
                final OptionalDouble mean = window.stream()
                                .filter(round -> homeCourse.equals(round.getCourseName()))
                                .mapToInt(PlayedRoundEntity::getTotalStrokes)
                                .average();
                if (mean.isEmpty()) {
                        log.info("No home-course rounds in the average strokes window");
                        return null;
                }
                return oneDecimal(mean.getAsDouble());
        }

        private @Nullable Double meanForPar(
                        final List<PlayedRoundEntity> window,
                        final int par,
                        final Map<String, Optional<GolfCourse>> courses
        ) {
                final OptionalDouble mean = window.stream()
                                .flatMap(round -> strokesForPar(round, par, courses).stream())
                                .mapToInt(Integer::intValue)
                                .average();
                if (mean.isEmpty()) {
                        return null;
                }
                return oneDecimal(mean.getAsDouble());
        }

        private @NonNull List<Integer> strokesForPar(
                        final PlayedRoundEntity round,
                        final int par,
                        final Map<String, Optional<GolfCourse>> courses
        ) {
                final String courseName = round.getCourseName();
                if (courseName == null) {
                        log.info("Played round {} has no course name", round.getId());
                        return List.of();
                }
                final List<Hole> holes = courses.computeIfAbsent(courseName, catalog::findByName)
                                .map(GolfCourse::getHoles)
                                .orElse(null);
                final List<Integer> strokes = round.getHoleStrokes();
                if (holes == null || strokes == null || holes.size() != strokes.size()) {
                        log.info("Played round {} does not match course holes", round.getId());
                        return List.of();
                }
                return IntStream.range(0, holes.size())
                                .filter(index -> holes.get(index) != null && holes.get(index).getPar() == par)
                                .mapToObj(strokes::get)
                                .filter(Objects::nonNull)
                                .toList();
        }

        private static @NonNull Double oneDecimal(final double value) {
                return Math.round(value * 10.0) / 10.0;
        }
}

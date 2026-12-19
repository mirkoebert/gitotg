package com.mirkoebert.golfmetric.consistency;

import com.mirkoebert.playedrounds.GolfCourseCatalog;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConsistencyService {
        private static final int ROUND_WINDOW = 10;
        private final GolfCourseCatalog catalog;
        private final PlayedRoundLookup playedRoundLookup;
        private final ConsistencyCalculator consistencyCalculator;

        public Double getConsistency(final String userId) {
                try {
                        final String courseName = playedRoundLookup.homeCourseName(userId);
                        log.info("getConsistency {} {}", courseName, userId);
                        final List<Integer> totals = playedRoundLookup
                                .sortedByDateDesc(userId)
                                .stream()
                                .filter(round -> courseName.equals(round.getCourseName()))
                                .limit(ROUND_WINDOW)
                                .map(PlayedRoundEntity::getTotalStrokes)
                                .toList();
                        final Double result = consistencyCalculator.apply(totals);
                        log.info("getConsistency result {}", result);
                        return result;
                } catch (Exception e) {
                        log.info("Can't calc consistency {}", e.getMessage());
                        return null;
                }
        }

        public @NonNull Map<YearMonth, Double> getConsistencyByMonth(
                        final String userId,
                        final YearMonth start,
                        final YearMonth end
        ) {
                final Map<YearMonth, Double> result = new HashMap<>();
                try {
                        log.info("getConsistencyByMonth {} {} {}", userId, start, end);
                        final List<PlayedRoundEntity> allRounds = playedRoundLookup.sortedByDateDesc(userId);
                        YearMonth cursor = start;
                        while (!cursor.isAfter(end)) {
                                Double value = consistencyAsOf(allRounds, cursor.atEndOfMonth());
                                if (value != null) {
                                        result.put(cursor, value);
                                }
                                cursor = cursor.plusMonths(1);
                        }
                        log.info("getConsistencyByMonth result {}", result.size());
                } catch (Exception e) {
                        log.info("Can't calc monthly consistency for {}: {}", userId, e.getMessage());
                }
                return result;
        }

        public @NonNull Map<Year, Double> getConsistencyByYear(final String userId, final Year start, final Year end) {
                final Map<Year, Double> result = new HashMap<>();
                try {
                        log.info("getConsistencyByYear {} {} {}", userId, start, end);
                        final List<PlayedRoundEntity> allRounds = playedRoundLookup.sortedByDateDesc(userId);
                        final int years = (int) ChronoUnit.YEARS.between(start, end) + 1;
                        Year cursor = start;
                        Double value;
                        for (int i = 0; i < years; i++) {
                                value = consistencyAsOf(allRounds, cursor);
                                if (value != null) {
                                        result.put(cursor, value);
                                }
                                cursor = cursor.plusYears(1);
                        }
                        log.info("getConsistencyByYear result {}", result.size());
                } catch (Exception e) {
                        log.info("Can't calc yearly consistency for {}: {}", userId, e.getMessage());
                }
                return result;
        }

        private Double consistencyAsOf(List<PlayedRoundEntity> allRoundsSortedDesc, final Year year) {
                final String courseName = homeCourseNameAsOf(allRoundsSortedDesc, year);
                if (courseName == null) {
                        return null;
                }
                if (catalog.findByName(courseName).isEmpty()) {
                        return null;
                }
                final List<Integer> totals = allRoundsSortedDesc
                        .stream()
                        .filter(r -> courseName.equals(r.getCourseName()))
                        .filter(r -> r.getDate().getYear() <= year.getValue())
                        .map(PlayedRoundEntity::getTotalStrokes)
                        .toList();
                if (totals.size() < ROUND_WINDOW) {
                        return null;
                }
                return consistencyCalculator.apply(totals);
        }

        private String homeCourseNameAsOf(final List<PlayedRoundEntity> allRoundsSortedDesc, final Year year) {
                return playedRoundLookup.mostPlayedCourse(allRoundsSortedDesc
                        .stream()
                        .filter(round -> round.getDate().getYear() == year.getValue())
                        .toList()
                );
        }

        /**
         * Home course at {@code asOfInclusive} is the most-played course on or before that date.
         * Fewer than {@value #ROUND_WINDOW} rounds on that course → null.
         */
        private @Nullable Double consistencyAsOf(
                        final List<PlayedRoundEntity> allRoundsSortedDesc,
                        final LocalDate asOfInclusive
        ) {
                final String courseName = homeCourseNameAsOf(allRoundsSortedDesc, asOfInclusive);
                if (courseName == null) {
                        return null;
                }
                if (catalog.findByName(courseName).isEmpty()) {
                        return null;
                }
                final List<Integer> totals = allRoundsSortedDesc
                        .stream()
                        .filter(r -> courseName.equals(r.getCourseName()))
                        .filter(r -> !r.getDate().isAfter(asOfInclusive))
                        .limit(ROUND_WINDOW)
                        .map(PlayedRoundEntity::getTotalStrokes)
                        .toList();
                if (totals.size() < ROUND_WINDOW) {
                        return null;
                }
                return consistencyCalculator.apply(totals);
        }

        private @Nullable String homeCourseNameAsOf(
                        final List<PlayedRoundEntity> allRounds,
                        final LocalDate asOfInclusive
        ) {
                return playedRoundLookup.mostPlayedCourse(allRounds
                        .stream()
                        .filter(round -> !round.getDate().isAfter(asOfInclusive))
                        .toList()
                );
        }
}

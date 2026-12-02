package com.mirkoebert.analytics;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Evaluates the analytics rules for one {@link GolfSnapshot}.
 */
@Component
@Slf4j
public class WeaknessAnalyzer {
        private static final double HIGH_HANDICAP = 20;
        private static final int LOST_BALLS_LIMIT = 1;
        private static final int ROUND_VOLUME = 10;
        private static final double CLUBS_ABOVE_30 = 30;
        private static final double CLUBS_ABOVE_18 = 18;
        private static final int SHORT_GAME_ENTRY_TOTAL = 10;
        private static final double CONSISTENCY_LIMIT = 2;
        private static final AnalyticsRule SHORT_GAME_RULE = new AnalyticsRule(
                        "Short Game",
                        "Handicap is below Short Game Index",
                        List.of("Short Game")
        );
        private static final AnalyticsRule LOST_BALLS_LOW_CONSISTENCY_RULE = new AnalyticsRule(
                        "Lost Balls and low Consistency",
                        "Lost Balls is greater than 1 and consistency is over 1.5",
                        List.of("Mental Game", "Long Game")
        );
        private static final AnalyticsRule LOST_BALLS_HIGH_CONSISTENCY_RULE = new AnalyticsRule(
                        "Lost Balls and high Consistency",
                        "Lost Balls is greater than 1 and consistency is below 1.5",
                        List.of("Long Game")
        );
        private static final AnalyticsRule HIGH_HANDICAPER_RULE = new AnalyticsRule(
                        "High Handicaper",
                        "Handicap is over 20",
                        List.of("Mental Game", "Short Game")
        );
        private static final AnalyticsRule HIGH_HIGH_IMPROVEMENT_RULE = new AnalyticsRule(
                        "High High Handicaper Improvement",
                        "Handicap drops below 30",
                        List.of("Fitting")
        );
        private static final AnalyticsRule PLAYED_ROUNDS_RULE = new AnalyticsRule(
                        "Played Rounds Less Data",
                        "Played rounds below 10",
                        List.of("Playing")
        );
        private static final AnalyticsRule SHORT_GAME_DATA_RULE = new AnalyticsRule(
                        "Short Game Less Data",
                        "Count of Short Game Index entries below 10",
                        List.of("Short Game")
        );
        private static final AnalyticsRule HIGH_IMPROVEMENT_RULE = new AnalyticsRule(
                        "High Handicaper Improvement",
                        "Handicap drops below 18",
                        List.of("Fitting")
        );
        private static final AnalyticsRule LAST_ROUND_RULE = new AnalyticsRule(
                        "Last Played Round",
                        "Last played round is older than one month",
                        List.of("Playing")
        );
        private static final AnalyticsRule CONSISTENCY_RULE = new AnalyticsRule(
                        "Consistency",
                        "Consistency is over 2",
                        List.of("Course Management")
        );

        public List<AnalyticRuleResult> evaluate(final GolfSnapshot snapshot) {
                log.info("evaluate started");
                final List<AnalyticRuleResult> results = List.of(
                                shortGame(snapshot),
                                lostBallsLowConsistency(snapshot),
                                lostBallsHighConsistency(snapshot),
                                highHandicaper(snapshot),
                                handicapDrop(snapshot, HIGH_HIGH_IMPROVEMENT_RULE, CLUBS_ABOVE_30),
                                playedRounds(snapshot),
                                shortGameEntries(snapshot),
                                handicapDrop(snapshot, HIGH_IMPROVEMENT_RULE, CLUBS_ABOVE_18),
                                lastPlayedRound(snapshot),
                                consistency(snapshot)
                );
                for (final AnalyticRuleResult result : results) {
                        log.info("rule {} result {}", result.rule().name(), result.result());
                }
                log.info("evaluate finished");
                return results;
        }

        private static AnalyticRuleResult evaluated(final AnalyticsRule rule, final Boolean value) {
                final String suggestions = Boolean.TRUE.equals(value)
                                ? String.join(", ", rule.suggestedFields())
                                : "";
                return new AnalyticRuleResult(rule, value, suggestions);
        }

        private static AnalyticRuleResult shortGame(final GolfSnapshot snapshot) {
                if (snapshot.handicap() == null || snapshot.shortGameIndex() == null) {
                        return evaluated(SHORT_GAME_RULE, null);
                }
                return evaluated(SHORT_GAME_RULE, snapshot.handicap() < snapshot.shortGameIndex());
        }

        private static AnalyticRuleResult lostBallsLowConsistency(final GolfSnapshot snapshot) {
                if ((snapshot.lostBalls() == null) || (snapshot.consistency() == null)) {
                        return evaluated(LOST_BALLS_LOW_CONSISTENCY_RULE, null);
                }
                return evaluated(LOST_BALLS_LOW_CONSISTENCY_RULE, (snapshot.lostBalls() > LOST_BALLS_LIMIT) && (snapshot.consistency() > 1.5));
        }

        private static AnalyticRuleResult lostBallsHighConsistency(final GolfSnapshot snapshot) {
                if ((snapshot.lostBalls() == null) || (snapshot.consistency() == null)) {
                        return evaluated(LOST_BALLS_HIGH_CONSISTENCY_RULE, null);
                }
                return evaluated(LOST_BALLS_HIGH_CONSISTENCY_RULE, (snapshot.lostBalls() > LOST_BALLS_LIMIT) && (snapshot.consistency() <= 1.5));
        }

        private static AnalyticRuleResult highHandicaper(final GolfSnapshot snapshot) {
                if (snapshot.handicap() == null) {
                        return evaluated(HIGH_HANDICAPER_RULE, null);
                }
                return evaluated(HIGH_HANDICAPER_RULE, (snapshot.handicap() > HIGH_HANDICAP));
        }

        private static AnalyticRuleResult handicapDrop(
                        final GolfSnapshot snapshot,
                        final AnalyticsRule rule,
                        final double threshold
        ) {
                if (sortedUpTo(snapshot.handicaps(), snapshot.today()).size() < 2) {
                        return evaluated(rule, null);
                }
                return evaluated(rule, droppedBelow(snapshot.handicaps(), snapshot.today(), threshold));
        }

        private static AnalyticRuleResult playedRounds(final GolfSnapshot snapshot) {
                final long rounds = snapshot.roundsThisYear() + snapshot.roundsLastYear();
                return evaluated(PLAYED_ROUNDS_RULE, rounds < ROUND_VOLUME);
        }

        private static AnalyticRuleResult shortGameEntries(final GolfSnapshot snapshot) {
                final int total = Arrays.stream(snapshot.shortGameEntriesPerTest()).sum();
                return evaluated(SHORT_GAME_DATA_RULE, total < SHORT_GAME_ENTRY_TOTAL);
        }

        private static AnalyticRuleResult lastPlayedRound(final GolfSnapshot snapshot) {
                final LocalDate lastRound = snapshot.lastPlayedRound();
                if (lastRound == null) {
                        return evaluated(LAST_ROUND_RULE, null);
                }
                return evaluated(LAST_ROUND_RULE, lastRound.isBefore(snapshot.today().minusMonths(1)));
        }

        private static AnalyticRuleResult consistency(final GolfSnapshot snapshot) {
                if (snapshot.consistency() == null) {
                        return evaluated(CONSISTENCY_RULE, null);
                }
                return evaluated(CONSISTENCY_RULE, snapshot.consistency() > CONSISTENCY_LIMIT);
        }

        /**
         * True when a later handicap inside the last year is under {@code threshold} and the previous one was not.
         */
        private static boolean droppedBelow(
                        final List<DatedHandicap> handicaps,
                        final LocalDate today,
                        final double threshold
        ) {
                final LocalDate windowStart = today.minusYears(1);
                final List<DatedHandicap> sorted = sortedUpTo(handicaps, today);
                Double previous = null;
                for (final DatedHandicap point : sorted) {
                        final boolean insideWindow = !point.date().isBefore(windowStart);
                        if (insideWindow && previous != null && previous >= threshold && point.handicap() < threshold) {
                                return true;
                        }
                        previous = point.handicap();
                }
                return false;
        }

        private static List<DatedHandicap> sortedUpTo(final List<DatedHandicap> handicaps, final LocalDate today) {
                List<DatedHandicap> sorted = new ArrayList<>();
                for (DatedHandicap point : handicaps) {
                        if (point.date() != null && !point.date().isAfter(today)) {
                                sorted.add(point);
                        }
                }
                sorted.sort(Comparator.comparing(DatedHandicap::date));
                return sorted;
        }
}

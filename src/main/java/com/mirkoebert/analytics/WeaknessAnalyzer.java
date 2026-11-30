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
        private static final AnalyticsRule LOST_BALLS_RULE = new AnalyticsRule(
                        "Lost Balls",
                        "Lost Balls is greater than 1",
                        List.of("Mental Game", "Long Game")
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
                                lostBalls(snapshot),
                                highHandicaper(snapshot),
                                handicapDrop(snapshot, HIGH_HIGH_IMPROVEMENT_RULE, CLUBS_ABOVE_30),
                                playedRounds(snapshot),
                                shortGameEntries(snapshot),
                                handicapDrop(snapshot, HIGH_IMPROVEMENT_RULE, CLUBS_ABOVE_18),
                                lastPlayedRound(snapshot),
                                consistency(snapshot)
                );
                for (final AnalyticRuleResult result : results) {
                        log.info(
                                        "rule {} result {} reason {}",
                                        result.rule().name(),
                                        result.result(),
                                        result.reason()
                        );
                }
                log.info("evaluate finished");
                return results;
        }

        private static AnalyticRuleResult shortGame(final GolfSnapshot snapshot) {
                if (snapshot.handicap() == null) {
                        return new AnalyticRuleResult(SHORT_GAME_RULE, null, "No handicap");
                }
                if (snapshot.shortGameIndex() == null) {
                        return new AnalyticRuleResult(SHORT_GAME_RULE, null, "No short game index");
                }
                final boolean below = snapshot.handicap() < snapshot.shortGameIndex();
                return new AnalyticRuleResult(
                                SHORT_GAME_RULE,
                                below,
                                below
                                                ? "Handicap is below the short game index"
                                                : "Handicap is not below the short game index"
                );
        }

        private static AnalyticRuleResult lostBalls(final GolfSnapshot snapshot) {
                if (snapshot.lostBalls() == null) {
                        return new AnalyticRuleResult(LOST_BALLS_RULE, null, "No lost balls");
                }
                final boolean over = snapshot.lostBalls() > LOST_BALLS_LIMIT;
                return new AnalyticRuleResult(
                                LOST_BALLS_RULE,
                                over,
                                over ? "Lost balls are greater than 1" : "Lost balls are not greater than 1"
                );
        }

        private static AnalyticRuleResult highHandicaper(final GolfSnapshot snapshot) {
                if (snapshot.handicap() == null) {
                        return new AnalyticRuleResult(HIGH_HANDICAPER_RULE, null, "No handicap");
                }
                final boolean over = snapshot.handicap() > HIGH_HANDICAP;
                return new AnalyticRuleResult(
                                HIGH_HANDICAPER_RULE,
                                over,
                                over ? "Handicap is over 20" : "Handicap is not over 20"
                );
        }

        private static AnalyticRuleResult handicapDrop(
                        final GolfSnapshot snapshot,
                        final AnalyticsRule rule,
                        final double threshold
        ) {
                if (sortedUpTo(snapshot.handicaps(), snapshot.today()).size() < 2) {
                        return new AnalyticRuleResult(rule, null, "No handicap history");
                }
                final String drop = dropReason(snapshot.handicaps(), snapshot.today(), threshold);
                if (drop != null) {
                        return new AnalyticRuleResult(rule, true, drop);
                }
                return new AnalyticRuleResult(rule, false, "No handicap drop below " + threshold);
        }

        private static AnalyticRuleResult playedRounds(final GolfSnapshot snapshot) {
                final long rounds = snapshot.roundsThisYear() + snapshot.roundsLastYear();
                final boolean below = rounds < ROUND_VOLUME;
                return new AnalyticRuleResult(
                                PLAYED_ROUNDS_RULE,
                                below,
                                below ? "Played rounds are below 10" : "Played rounds are not below 10"
                );
        }

        private static AnalyticRuleResult shortGameEntries(final GolfSnapshot snapshot) {
                final int total = Arrays.stream(snapshot.shortGameEntriesPerTest()).sum();
                final boolean below = total < SHORT_GAME_ENTRY_TOTAL;
                return new AnalyticRuleResult(
                                SHORT_GAME_DATA_RULE,
                                below,
                                below
                                                ? "Short game index entries are below 10"
                                                : "Short game index entries are not below 10"
                );
        }

        private static AnalyticRuleResult lastPlayedRound(final GolfSnapshot snapshot) {
                final LocalDate lastRound = snapshot.lastPlayedRound();
                if (lastRound == null) {
                        return new AnalyticRuleResult(LAST_ROUND_RULE, null, "No played round");
                }
                final boolean older = lastRound.isBefore(snapshot.today().minusMonths(1));
                return new AnalyticRuleResult(
                                LAST_ROUND_RULE,
                                older,
                                older
                                                ? "Last played round is older than one month"
                                                : "Last played round is not older than one month"
                );
        }

        private static AnalyticRuleResult consistency(final GolfSnapshot snapshot) {
                if (snapshot.consistency() == null) {
                        return new AnalyticRuleResult(CONSISTENCY_RULE, null, "No consistency");
                }
                final boolean over = snapshot.consistency() > CONSISTENCY_LIMIT;
                return new AnalyticRuleResult(
                                CONSISTENCY_RULE,
                                over,
                                over ? "Consistency is over 2" : "Consistency is not over 2"
                );
        }

        /**
         * Reason when a later handicap inside the last year is under {@code threshold} and the previous one was not.
         */
        private static String dropReason(
                        final List<DatedHandicap> handicaps,
                        final LocalDate today,
                        final double threshold
        ) {
                LocalDate windowStart = today.minusYears(1);
                List<DatedHandicap> sorted = sortedUpTo(handicaps, today);
                Double previous = null;
                LocalDate previousDate = null;
                for (DatedHandicap point : sorted) {
                        boolean insideWindow = !point.date().isBefore(windowStart);
                        if (insideWindow
                                        && previous != null
                                        && previous >= threshold
                                        && point.handicap() < threshold) {
                                return "Handicap dropped from "
                                                + previous
                                                + " on "
                                                + previousDate
                                                + " to "
                                                + point.handicap()
                                                + " on "
                                                + point.date()
                                                + ", below "
                                                + threshold;
                        }
                        previous = point.handicap();
                        previousDate = point.date();
                }
                return null;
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

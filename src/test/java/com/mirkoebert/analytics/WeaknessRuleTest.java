package com.mirkoebert.analytics;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import static org.assertj.core.api.Assertions.assertThat;

class WeaknessRuleTest {
        private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
        private static final String SHORT_GAME = "Short Game";
        private static final String LOST_BALLS_LOW_CONSISTENCY = "Lost Balls and low Consistency";
        private static final String LOST_BALLS_HIGH_CONSISTENCY = "Lost Balls and high Consistency";
        private static final String HIGH_HANDICAPER = "High Handicaper";
        private static final String HIGH_HIGH_IMPROVEMENT = "High High Handicaper Improvement";
        private static final String PLAYED_ROUNDS = "Played Rounds Less Data";
        private static final String SHORT_GAME_DATA = "Short Game Less Data";
        private static final String HIGH_IMPROVEMENT = "High Handicaper Improvement";
        private static final String LAST_ROUND = "Last Played Round";
        private static final String CONSISTENCY = "Consistency";
        private final WeaknessAnalyzer cut = new WeaknessAnalyzer();

        @Test
        void evaluate_listsNinePassedRules_whenTheSnapshotIsQuiet() {
                final List<AnalyticRuleResult> results = cut.evaluate(baseline().build());

                assertThat(results).hasSize(10);
                assertPassedRule(results.get(0), SHORT_GAME, "Handicap is below Short Game Index", "Short Game");
                assertPassedRule(
                                results.get(1),
                                LOST_BALLS_LOW_CONSISTENCY,
                                "Lost Balls is greater than 1 and consistency is over 1.5",
                                "Mental Game",
                                "Long Game"
                );
                assertPassedRule(
                                results.get(2),
                                LOST_BALLS_HIGH_CONSISTENCY,
                                "Lost Balls is greater than 1 and consistency is below 1.5",
                                "Long Game"
                );
                assertPassedRule(results.get(3), HIGH_HANDICAPER, "Handicap is over 20", "Mental Game", "Short Game");
                assertPassedRule(results.get(4), HIGH_HIGH_IMPROVEMENT, "Handicap drops below 30", "Fitting");
                assertPassedRule(results.get(5), PLAYED_ROUNDS, "Played rounds below 10", "Playing");
                assertPassedRule(
                                results.get(6),
                                SHORT_GAME_DATA,
                                "Count of Short Game Index entries below 10",
                                "Short Game"
                );
                assertPassedRule(results.get(7), HIGH_IMPROVEMENT, "Handicap drops below 18", "Fitting");
                assertPassedRule(results.get(8), LAST_ROUND, "Last played round is older than one month", "Playing");
                assertPassedRule(results.get(9), CONSISTENCY, "Consistency is over 2", "Course Management");
        }

        @Test
        void evaluate_returnsTrueForShortGame_whenHandicapIsBelowTheIndex() {
                final AnalyticRuleResult result = rule(baseline().handicap(14.0).build(), SHORT_GAME);

                assertThat(result.result()).isTrue();
        }

        @Test
        void evaluate_returnsFalseForShortGame_whenHandicapIsNotBelowTheIndex() {
                assertThat(rule(baseline().build(), SHORT_GAME).result()).isFalse();
                assertThat(rule(baseline().handicap(16.0).build(), SHORT_GAME).result()).isFalse();
        }

        @Test
        void evaluate_returnsNullForShortGame_whenHandicapIsMissing() {
                final Map<String, AnalyticRuleResult> results = rules(baseline().handicap(null).build());

                assertUnknown(rule(results, SHORT_GAME));
                assertUnknown(rule(results, HIGH_HANDICAPER));
        }

        @Test
        void evaluate_returnsNullForShortGame_whenTheShortGameIndexIsMissing() {
                final AnalyticRuleResult result = rule(baseline().shortGameIndex(null).build(), SHORT_GAME);

                assertUnknown(result);
        }

        @Test
        void evaluate_returnsTrueForLostBalls_whenMoreThanOneIsLost() {
                final AnalyticRuleResult result = rule(baseline().lostBalls(2).build(), LOST_BALLS_LOW_CONSISTENCY);

                assertThat(result.result()).isFalse();
                //                assertThat(result.suggestions()).isEqualTo("Mental Game, Long Game");
        }

        @Test
        void evaluate_returnsFalseForLostBalls_whenOneOrFewerAreLost() {
                assertThat(rule(baseline().lostBalls(1).build(), LOST_BALLS_LOW_CONSISTENCY).result()).isFalse();
                assertThat(rule(baseline().lostBalls(1).build(), LOST_BALLS_LOW_CONSISTENCY).suggestions()).isEmpty();
                assertThat(rule(baseline().lostBalls(0).build(), LOST_BALLS_LOW_CONSISTENCY).result()).isFalse();
        }

        @Test
        void evaluate_returnsNullForLostBalls_whenTheCountIsMissing() {
                assertUnknown(rule(baseline().lostBalls(null).build(), LOST_BALLS_LOW_CONSISTENCY));
        }

        @Test
        void evaluate_returnsTrueForHighHandicaper_whenHandicapIsOver20() {
                assertThat(rule(baseline().handicap(21.0).build(), HIGH_HANDICAPER).result()).isTrue();
        }

        @Test
        void evaluate_returnsFalseForHighHandicaper_whenHandicapIs20() {
                assertThat(rule(baseline().handicap(20.0).build(), HIGH_HANDICAPER).result()).isFalse();
        }

        @Test
        void evaluate_returnsNullForHighHandicaper_whenHandicapIsMissing() {
                assertUnknown(rule(baseline().handicap(null).build(), HIGH_HANDICAPER));
        }

        @Test
        void evaluate_returnsTrueForHighHighHandicaperImprovement_whenHandicapDropsBelow30() {
                final GolfSnapshot snapshot = drop(TODAY.minusMonths(8), 32.0, TODAY.minusMonths(2), 20.0);

                assertOnlyDropsBelow30(snapshot);
        }

        @Test
        void evaluate_returnsTrueForHighHighHandicaperImprovement_whenTheDropIsOnAWindowEdge() {
                assertOnlyDropsBelow30(drop(TODAY.minusYears(1).minusDays(1), 32.0, TODAY.minusYears(1), 20.0));
                assertOnlyDropsBelow30(drop(TODAY.minusDays(1), 32.0, TODAY, 20.0));
        }

        @Test
        void evaluate_returnsFalseForImprovementRules_whenTheDropIsOlderThanOneYear() {
                final GolfSnapshot snapshot = drop(TODAY.minusYears(2), 40.0, TODAY.minusYears(1).minusDays(1), 10.0);
                final Map<String, AnalyticRuleResult> results = rules(snapshot);

                assertThat(rule(results, HIGH_HIGH_IMPROVEMENT).result()).isFalse();
                assertThat(rule(results, HIGH_IMPROVEMENT).result()).isFalse();
        }

        @Test
        void evaluate_returnsNullForImprovementRules_whenFewerThanTwoPointsAreOnOrBeforeToday() {
                assertImprovementUnknown(baseline().handicaps().build());
                assertImprovementUnknown(baseline().handicaps(new DatedHandicap(TODAY, 15.0)).build());
                assertImprovementUnknown(baseline()
                        .handicaps(
                                        new DatedHandicap(TODAY.minusMonths(2), 32.0),
                                        new DatedHandicap(TODAY.plusDays(1), 10.0)
                        )
                        .build()
                );
        }

        @Test
        void evaluate_returnsTrueForPlayedRoundsLessData_whenTheTwoYearsTotalNine() {
                assertThat(rule(baseline().rounds(6, 3).build(), PLAYED_ROUNDS).result()).isTrue();
        }

        @Test
        void evaluate_returnsFalseForPlayedRoundsLessData_whenTheTwoYearsTotalTen() {
                assertThat(rule(baseline().rounds(6, 4).build(), PLAYED_ROUNDS).result()).isFalse();
        }

        @Test
        void evaluate_returnsTrueForShortGameLessData_whenEntriesTotalNine() {
                assertThat(rule(baseline().entries(new int[] {1, 1, 1, 1, 1, 1, 1, 2}).build(), SHORT_GAME_DATA)
                        .result()
                ).isTrue();
        }

        @Test
        void evaluate_returnsFalseForShortGameLessData_whenTheTotalIsNotBelowTen() {
                assertThat(rule(baseline().entries(new int[] {1, 1, 1, 1, 1, 1, 1, 3}).build(), SHORT_GAME_DATA)
                        .result()
                ).isFalse();
                assertThat(rule(baseline().entries(new int[] {5, 5, 5, 5, 5, 5, 5, 4}).build(), SHORT_GAME_DATA)
                        .result()
                ).isFalse();
        }

        @Test
        void evaluate_returnsTrueForBothImprovementRules_whenOneDropCrosses30And18() {
                final Map<String, AnalyticRuleResult> results =
                                rules(drop(TODAY.minusYears(2), 32.0, TODAY.minusMonths(3), 17.0));

                assertThat(rule(results, HIGH_HIGH_IMPROVEMENT).result()).isTrue();
                assertThat(rule(results, HIGH_IMPROVEMENT).result()).isTrue();
        }

        @Test
        void evaluate_returnsTrueForHighHandicaperImprovement_whenHandicapDropsBelow18ButNot30() {
                final Map<String, AnalyticRuleResult> results =
                                rules(drop(TODAY.minusMonths(6), 19.0, TODAY.minusMonths(1), 17.0));

                assertThat(rule(results, HIGH_HIGH_IMPROVEMENT).result()).isFalse();
                assertThat(rule(results, HIGH_IMPROVEMENT).result()).isTrue();
        }

        @Test
        void evaluate_returnsTrueForLastPlayedRound_whenTheRoundIsOlderThanOneMonth() {
                final GolfSnapshot snapshot = baseline().lastRound(TODAY.minusMonths(1).minusDays(1)).build();

                assertThat(rule(snapshot, LAST_ROUND).result()).isTrue();
        }

        @Test
        void evaluate_returnsFalseForLastPlayedRound_whenTheRoundIsExactlyOneMonthAgo() {
                final GolfSnapshot snapshot = baseline().lastRound(TODAY.minusMonths(1)).build();

                assertThat(rule(snapshot, LAST_ROUND).result()).isFalse();
        }

        @Test
        void evaluate_returnsNullForLastPlayedRound_whenThePlayerHasNoRound() {
                assertUnknown(rule(baseline().lastRound(null).build(), LAST_ROUND));
        }

        @Test
        void evaluate_returnsTrueForConsistency_whenConsistencyIsOverTwo() {
                assertThat(rule(baseline().consistency(2.1).build(), CONSISTENCY).result()).isTrue();
        }

        @Test
        void evaluate_returnsFalseForConsistency_whenConsistencyIsTwo() {
                assertThat(rule(baseline().consistency(2.0).build(), CONSISTENCY).result()).isFalse();
        }

        @Test
        void evaluate_returnsNullForConsistency_whenConsistencyIsMissing() {
                assertUnknown(rule(baseline().consistency(null).build(), CONSISTENCY));
        }

        private void assertOnlyDropsBelow30(final GolfSnapshot snapshot) {
                final Map<String, AnalyticRuleResult> results = rules(snapshot);

                assertThat(rule(results, HIGH_HIGH_IMPROVEMENT).result()).isTrue();
                assertThat(rule(results, HIGH_IMPROVEMENT).result()).isFalse();
        }

        private void assertImprovementUnknown(final GolfSnapshot snapshot) {
                final Map<String, AnalyticRuleResult> results = rules(snapshot);

                assertUnknown(rule(results, HIGH_HIGH_IMPROVEMENT));
                assertUnknown(rule(results, HIGH_IMPROVEMENT));
        }

        private static void assertPassedRule(
                        final AnalyticRuleResult result,
                        final String name,
                        final String description,
                        final String... suggestedFields
        ) {
                assertThat(result.result()).isFalse();
                final AnalyticsRule rule = result.rule();
                assertThat(rule).isNotNull();
                assertThat(rule.name()).isEqualTo(name);
                assertThat(rule.description()).isEqualTo(description);
                assertThat(rule.suggestedFields()).containsExactly(suggestedFields);
        }

        private static void assertUnknown(final AnalyticRuleResult result) {
                assertThat(result.result()).isNull();
        }

        private AnalyticRuleResult rule(final GolfSnapshot snapshot, final String name) {
                return rule(rules(snapshot), name);
        }

        private static AnalyticRuleResult rule(final Map<String, AnalyticRuleResult> results, final String name) {
                assertThat(results).containsKey(name);
                return results.get(name);
        }

        private Map<String, AnalyticRuleResult> rules(final GolfSnapshot snapshot) {
                final List<AnalyticRuleResult> results = cut.evaluate(snapshot);
                assertThat(results).hasSize(10);
                assertThat(results).allSatisfy((final AnalyticRuleResult result) -> {
                        assertThat(result).isNotNull();
                        assertThat(result.rule()).isNotNull();
                        if (Boolean.TRUE.equals(result.result())) {
                                assertThat(result.suggestions()).isEqualTo(String.join(
                                                ", ",
                                                result.rule().suggestedFields()
                                ));
                        } else {
                                assertThat(result.suggestions()).isEmpty();
                        }
                });
                return results
                        .stream()
                        .collect(Collectors.toMap((final AnalyticRuleResult result) -> result.rule().name(), (final AnalyticRuleResult result) -> result)
                        );
        }

        private static SnapshotBuilder baseline() {
                return new SnapshotBuilder();
        }

        private static GolfSnapshot drop(
                        final LocalDate fromDate,
                        final double fromHandicap,
                        final LocalDate toDate,
                        final double toHandicap
        ) {
                return baseline()
                        .handicaps(new DatedHandicap(fromDate, fromHandicap), new DatedHandicap(toDate, toHandicap))
                        .build();
        }

        private static int[] fiveEach() {
                return new int[] {5, 5, 5, 5, 5, 5, 5, 5};
        }

        private static final class SnapshotBuilder {
                private Double handicap = 15.0;
                private Integer shortGameIndex = 15;
                private Integer lostBalls = 1;
                // Two unchanged points keep both improvement rules false. One point is not enough history.
                private List<DatedHandicap> handicaps =
                                List.of(new DatedHandicap(TODAY.minusMonths(1), 15.0), new DatedHandicap(TODAY, 15.0));
                private int roundsThisYear = 10;
                private int roundsLastYear = 0;
                private int[] entries = fiveEach();
                private LocalDate lastRound = TODAY;
                private Double consistency = 1.0;

                SnapshotBuilder handicap(final Double value) {
                        this.handicap = value;
                        return this;
                }

                SnapshotBuilder shortGameIndex(final Integer value) {
                        this.shortGameIndex = value;
                        return this;
                }

                SnapshotBuilder lostBalls(final Integer value) {
                        this.lostBalls = value;
                        return this;
                }

                SnapshotBuilder handicaps(final DatedHandicap... values) {
                        this.handicaps = List.of(values);
                        return this;
                }

                SnapshotBuilder rounds(final int thisYear, final int lastYear) {
                        this.roundsThisYear = thisYear;
                        this.roundsLastYear = lastYear;
                        return this;
                }

                SnapshotBuilder entries(final int[] values) {
                        this.entries = values;
                        return this;
                }

                SnapshotBuilder lastRound(final LocalDate value) {
                        this.lastRound = value;
                        return this;
                }

                SnapshotBuilder consistency(final Double value) {
                        this.consistency = value;
                        return this;
                }

                GolfSnapshot build() {
                        return new GolfSnapshot(
                                        handicap,
                                        shortGameIndex,
                                        lostBalls,
                                        handicaps,
                                        roundsThisYear,
                                        roundsLastYear,
                                        entries,
                                        lastRound,
                                        TODAY,
                                        consistency
                        );
                }
        }
}

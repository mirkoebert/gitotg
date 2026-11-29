package com.mirkoebert.analytics;

import java.time.LocalDate;
import java.util.List;

/**
 * Facts the weakness rules read. {@code shortGameEntriesPerTest} is one count per short-game test, in test id order.
 * {@code consistency} is absent when it has not been calculated.
 */
public record GolfSnapshot(
                Double handicap,
                Integer shortGameIndex,
                Integer lostBalls,
                List<DatedHandicap> handicaps,
                long roundsThisYear,
                long roundsLastYear,
                int[] shortGameEntriesPerTest,
                LocalDate lastPlayedRound,
                LocalDate today,
                Double consistency
) {
        public static final int SHORT_GAME_TEST_COUNT = 8;

        public GolfSnapshot(
                        final Double handicap,
                        final Integer shortGameIndex,
                        final Integer lostBalls,
                        final List<DatedHandicap> handicaps,
                        final long roundsThisYear,
                        final long roundsLastYear,
                        final int[] shortGameEntriesPerTest,
                        final LocalDate lastPlayedRound,
                        final LocalDate today
        ) {
                this(
                                handicap,
                                shortGameIndex,
                                lostBalls,
                                handicaps,
                                roundsThisYear,
                                roundsLastYear,
                                shortGameEntriesPerTest,
                                lastPlayedRound,
                                today,
                                null
                );
        }

        public GolfSnapshot {
                handicaps = handicaps == null ? List.of() : List.copyOf(handicaps);
                if (shortGameEntriesPerTest == null || shortGameEntriesPerTest.length != SHORT_GAME_TEST_COUNT) {
                        throw new IllegalArgumentException(
                                        "expected " + SHORT_GAME_TEST_COUNT + " short game test counts"
                        );
                }
                shortGameEntriesPerTest = shortGameEntriesPerTest.clone();
                if (today == null) {
                        throw new IllegalArgumentException("today is required");
                }
        }
}

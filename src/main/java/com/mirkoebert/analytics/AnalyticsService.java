package com.mirkoebert.analytics;

import com.mirkoebert.golfmetric.consistency.ConsistencyService;
import com.mirkoebert.handicap.HcpRepository;
import com.mirkoebert.playedrounds.PlayedRoundEntity;
import com.mirkoebert.playedrounds.PlayedRoundRepository;
import com.mirkoebert.sgi.SgiHcpAggregatedService;
import com.mirkoebert.sgi.SingleTestResultEntity;
import com.mirkoebert.sgi.SingleTestResultRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {
        private final HcpRepository hcpRepository;
        private final SingleTestResultRepository singleTestResultRepository;
        private final SgiHcpAggregatedService sgiHcpAggregatedService;
        private final PlayedRoundRepository playedRoundRepository;
        private final WeaknessAnalyzer weaknessAnalyzer;
        private final ConsistencyService consistencyService;

        public @NonNull List<String> weaknesses(@NonNull final String userId) {
                return weaknessAnalyzer.analyze(snapshot(userId));
        }

        public @NonNull List<AnalyticRuleResult> ruleResults(@NonNull final String userId) {
                log.info("ruleResults {}", userId);
                final List<AnalyticRuleResult> results = weaknessAnalyzer.evaluate(snapshot(userId));
                log.info("ruleResults finished {}", results.size());
                return results;
        }

        private GolfSnapshot snapshot(final String userId) {
                List<DatedHandicap> handicaps = hcpRepository
                        .findByUserId(userId)
                        .stream()
                        .filter((final var score) -> score.getDate() != null && score.getHcp() != null)
                        .map((final var score) -> new DatedHandicap(score.getDate(), score.getHcp()))
                        .toList();
                Double handicap = handicaps
                        .stream()
                        .max(Comparator.comparing(DatedHandicap::date))
                        .map(DatedHandicap::handicap)
                        .orElse(null);

                int[] entries = shortGameEntries(userId);
                Integer shortGameIndex = singleTestResultRepository.countByUserId(userId) == 0
                                ? null
                                : sgiHcpAggregatedService.getLatestSgiHcpAggregated(userId);

                PlayedRoundEntity latestRound = latestRound(userId);
                final LocalDate today = LocalDate.now();
                int year = today.getYear();
                Integer lostBalls = latestRound == null ? null : latestRound.getLostBalls();
                LocalDate lastPlayedRound = latestRound == null ? null : latestRound.getDate();
                final Double consistency = consistencyService.getConsistency(userId);

                return new GolfSnapshot(
                                handicap,
                                shortGameIndex,
                                lostBalls,
                                handicaps,
                                playedRoundRepository.countByUserIdAndDateBetween(
                                                userId,
                                                LocalDate.of(year, 1, 1),
                                                LocalDate.of(year, 12, 31)
                                ),
                                playedRoundRepository.countByUserIdAndDateBetween(
                                                userId,
                                                LocalDate.of(year - 1, 1, 1),
                                                LocalDate.of(year - 1, 12, 31)
                                ),
                                entries,
                                lastPlayedRound,
                                today,
                                consistency
                );
        }

        private int[] shortGameEntries(final String userId) {
                int[] entries = new int[GolfSnapshot.SHORT_GAME_TEST_COUNT];
                for (SingleTestResultEntity result : singleTestResultRepository.findAllByUserId(userId)) {
                        Integer testId = result.getTestId();
                        if (testId != null && testId >= 1 && testId <= GolfSnapshot.SHORT_GAME_TEST_COUNT) {
                                entries[testId - 1]++;
                        }
                }
                return entries;
        }

        private PlayedRoundEntity latestRound(final String userId) {
                return playedRoundRepository
                        .findByUserId(userId)
                        .stream()
                        .filter((final var round) -> round.getDate() != null)
                        .max(Comparator.comparing(PlayedRoundEntity::getDate))
                        .orElse(null);
        }
}

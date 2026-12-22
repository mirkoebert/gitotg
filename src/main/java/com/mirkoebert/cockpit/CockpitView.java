package com.mirkoebert.cockpit;

import com.mirkoebert.playedrounds.PlayedRoundEntity;
import com.mirkoebert.golfmetric.GMetricEntity;
import com.mirkoebert.handicap.HcpScoreOutFormattedDTO;
import java.time.LocalDate;

public record CockpitView(
                HcpScoreOutFormattedDTO handicap,
                Integer sgiHcp,
                MetricSnapshot lostBalls,
                MetricSnapshot bogey,
                MetricSnapshot doubleBogey,
                RoundSnapshot lastRound,
                String advice,
                int roundsThisYear
) {
        public record MetricSnapshot(Float value, LocalDate date) {
                static MetricSnapshot from(GMetricEntity entity) {
                        if (entity == null) {
                                return new MetricSnapshot(null, null);
                        }
                        return new MetricSnapshot(entity.getMetricValue(), entity.getDate());
                }

                public boolean present() {
                        return value != null;
                }
        }

        public record RoundSnapshot(String courseName, LocalDate date, int totalStrokes, Integer lostBalls) {
                static RoundSnapshot from(PlayedRoundEntity round) {
                        if (round == null) {
                                return null;
                        }
                        return new RoundSnapshot(
                                        round.getCourseName(),
                                        round.getDate(),
                                        round.getTotalStrokes(),
                                        round.getLostBalls()
                        );
                }
        }
}

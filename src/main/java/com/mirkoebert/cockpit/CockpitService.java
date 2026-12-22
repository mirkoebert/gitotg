package com.mirkoebert.cockpit;

import com.mirkoebert.advisor.AdvisorService;
import com.mirkoebert.playedrounds.CourseService;
import com.mirkoebert.golfmetric.GMetricService;
import com.mirkoebert.golfmetric.GMetricType;
import com.mirkoebert.handicap.HcpService;
import com.mirkoebert.sgi.SgiHcpAggregatedService;
import com.mirkoebert.sgi.SingleTestResultRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import java.time.Year;

@Service
@RequiredArgsConstructor
public class CockpitService {
        private final HcpService hcpService;
        private final SgiHcpAggregatedService sgiHcpAggregatedService;
        private final SingleTestResultRepository singleTestResultRepository;
        private final GMetricService gMetricService;
        private final CourseService courseService;
        private final AdvisorService advisorService;

        public @NonNull CockpitView load(@NonNull final String userId) {
                Integer sgiHcp = singleTestResultRepository.countByUserId(userId) > 0
                                ? sgiHcpAggregatedService.getLatestSgiHcpAggregated(userId)
                                : null;

                final CockpitView.RoundSnapshot lastRound = courseService
                        .findRoundsForUser(userId)
                        .stream()
                        .findFirst()
                        .map(CockpitView.RoundSnapshot::from)
                        .orElse(null);

                return new CockpitView(
                                hcpService.findLatestByUserId(userId),
                                sgiHcp,
                                CockpitView.MetricSnapshot.from(gMetricService.findLatestByUserIdAndType(
                                                userId,
                                                GMetricType.LOST_BALLS_PER_9HOLES
                                )),
                                CockpitView.MetricSnapshot.from(gMetricService.findLatestByUserIdAndType(
                                                userId,
                                                GMetricType.BOGEY_PLUS
                                )),
                                CockpitView.MetricSnapshot.from(gMetricService.findLatestByUserIdAndType(
                                                userId,
                                                GMetricType.DOUBLE_BOGEY_PLUS
                                )),
                                lastRound,
                                advisorService.getAdvise(userId),
                                courseService.countRoundsInYear(userId, Year.now().getValue())
                );
        }
}

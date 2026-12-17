package com.mirkoebert.playedrounds;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PlayedRoundLookup {
        private final PlayedRoundRepository playedRoundRepository;

        public @NonNull List<PlayedRoundEntity> sortedByDateDesc(final String userId) {
                return playedRoundRepository
                        .findByUserId(userId)
                        .stream()
                        .filter(round -> round.getDate() != null && round.getCourseName() != null)
                        .sorted(Comparator
                                .comparing(PlayedRoundEntity::getDate, Comparator.reverseOrder())
                                .thenComparing(PlayedRoundEntity::getId, Comparator.reverseOrder())
                        )
                        .toList();
        }

        // TODO refactor: simplify
        
        /**
         * Course name with the most rows in {@code rounds}. Ties keep whichever entry the stream max
         * finds first. An empty list returns null.
         */
        public @Nullable String mostPlayedCourse(final List<PlayedRoundEntity> rounds) {
                final Map<String, Long> counts = rounds
                        .stream()
                        .map(PlayedRoundEntity::getCourseName)
                        .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
                return counts
                        .entrySet()
                        .stream()
                        .max(Map.Entry.comparingByValue())
                        .map(Map.Entry::getKey)
                        .orElse(null);
        }

        /**
         * Most-played course across every stored round for the user. Throws when the user has no rounds.
         */
        public String homeCourseName(final String userId) {
                List<PlayedRoundEntity> rounds = playedRoundRepository.findByUserId(userId);
                Map<String, Long> counts = rounds
                        .stream()
                        .map(PlayedRoundEntity::getCourseName)
                        .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
                Optional<Map.Entry<String, Long>> top = counts
                        .entrySet()
                        .stream()
                        .max(Map.Entry.comparingByValue());
                log.info("top entry: {}", top);
                return top.get().getKey();
        }
}

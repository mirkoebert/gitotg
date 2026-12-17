package com.mirkoebert.playedrounds;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
class OverParCountFunction {
        static final int BOGEY_OR_WORSE = 1;
        static final int DOUBLE_BOGEY_OR_WORSE = 2;
        private final GolfCourseCatalog catalog;

        int count(@NonNull final PlayedRoundDto round, final int strokesOverPar) {
                final Optional<GolfCourse> course = catalog.findByName(round.getCourseName());
                if (course.isEmpty()) {
                        log.warn(
                                        "Cannot count holes {} over par: unknown course {}",
                                        strokesOverPar,
                                        round.getCourseName()
                        );
                        return 0;
                }

                final List<Hole> holes = course.get().getHoles();
                final List<Integer> strokes = round.getHoleStrokes();
                if (holes.size() != strokes.size()) {
                        log.warn(
                                        "Hole count mismatch for {} over par: course {}, holes {}, strokes {}",
                                        strokesOverPar,
                                        round.getCourseName(),
                                        holes.size(),
                                        strokes.size()
                        );
                        return 0;
                }

                int count = 0;
                for (int i = 0; i < holes.size(); i++) {
                        if (strokes.get(i) - holes.get(i).getPar() >= strokesOverPar) {
                                log.debug("Hole {} is at least {} over par", i, strokesOverPar);
                                count++;
                        }
                }
                return count;
        }
}

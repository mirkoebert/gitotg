package com.mirkoebert.courses;

import com.mirkoebert.playedrounds.GolfCourse;
import com.mirkoebert.playedrounds.GolfCourseRepository;
import com.mirkoebert.playedrounds.Hole;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
class GolfCourseImportService {
        private final GolfCourseOsService golfCourseOsService;
        private final GolfCourseDetailsService golfCourseDetailsService;
        private final GolfCourseRepository golfCourseRepository;

        @NonNull
        List<GolfCourseOs> findImportable() {
                log.info("Finding importable golf courses");
                List<GolfCourseOs> importable = List.of();
                try {
                        importable = loadImportable();
                        return importable;
                } finally {
                        log.info("Found {} importable golf courses", importable.size());
                }
        }

        boolean importCourse(final long osmId) {
                log.info("Importing golf course {}", osmId);
                boolean imported = false;
                try {
                        imported = saveCourse(osmId);
                        return imported;
                } finally {
                        log.info("Finished importing golf course {} imported={}", osmId, imported);
                }
        }

        @PostConstruct
        void removeCoursesWithoutHoles() {
                log.info("Removing stored golf courses without holes");
                int removed = 0;
                try {
                        removed = deleteCoursesWithoutHoles();
                } catch (final RuntimeException exception) {
                        log.error("Stored golf courses without holes could not be removed", exception);
                } finally {
                        log.info("Removed {} stored golf courses without holes", removed);
                }
        }

        private int deleteCoursesWithoutHoles() {
                final List<GolfCourse> stored = golfCourseRepository.findAll();
                if (stored == null) {
                        log.error("Stored golf courses are missing");
                        return 0;
                }
                final List<GolfCourse> withoutHoles = stored
                        .stream()
                        .filter(GolfCourseImportService::present)
                        .filter(GolfCourseImportService::missingHoles)
                        .toList();
                if (withoutHoles.isEmpty()) {
                        return 0;
                }
                log.info("deleteCoursesWithoutHoles: {}", withoutHoles);
                golfCourseRepository.deleteAll(withoutHoles);
                return withoutHoles.size();
        }

        private @NonNull List<GolfCourseOs> loadImportable() {
                final List<GolfCourseOs> catalog = golfCourseOsService.findAll();
                if (catalog == null) {
                        log.error("Golf course catalog is missing");
                        return List.of();
                }
                final List<GolfCourse> stored = golfCourseRepository.findAll();
                if (stored == null) {
                        log.error("Stored golf courses are missing");
                        return List.of();
                }
                final Set<Long> storedOsmIds = stored
                        .stream()
                        .filter(GolfCourseImportService::present)
                        .map(GolfCourse::getOsmId)
                        .collect(Collectors.toSet());
                return catalog
                        .stream()
                        .filter(GolfCourseImportService::present)
                        .filter(course -> !storedOsmIds.contains(course.id()))
                        .sorted(byName())
                        .toList();
        }

        private static Comparator<GolfCourseOs> byName() {
                final Collator collator = Collator.getInstance(Locale.GERMAN);
                collator.setStrength(Collator.SECONDARY);
                return Comparator.comparing(GolfCourseOs::name, Comparator.nullsLast(collator));
        }

        private boolean saveCourse(final long osmId) {
                final List<GolfCourseOs> catalog = golfCourseOsService.findAll();
                if (catalog == null) {
                        log.error("Golf course catalog is missing");
                        return false;
                }
                final GolfCourseOs course = catalog
                        .stream()
                        .filter(GolfCourseImportService::present)
                        .filter(candidate -> candidate.id() == osmId)
                        .findFirst()
                        .orElse(null);
                if (course == null) {
                        log.error("Golf course {} is not in the catalog", osmId);
                        return false;
                }
                final GolfCourse details = golfCourseDetailsService.findDetails(course);
                if (details == null) {
                        log.error("Golf course details for {} are missing", osmId);
                        return false;
                }
                details.setOsmId(osmId);
                if (!copyHoles(details)) {
                        return false;
                }
                try {
                        golfCourseRepository.save(details);
                        return true;
                } catch (final RuntimeException exception) {
                        log.error("Golf course {} could not be saved", osmId, exception);
                        return false;
                }
        }

        private static boolean copyHoles(@NonNull final GolfCourse course) {
                if (missingHoles(course)) {
                        log.error("Golf course {} has no holes", course.getOsmId());
                        return false;
                }
                final List<Hole> holes = course.getHoles();
                course.setHoles(new ArrayList<>(holes));
                return true;
        }

        private static boolean missingHoles(@NonNull final GolfCourse course) {
                final List<Hole> holes = course.getHoles();
                return holes == null || holes.isEmpty();
        }

        private static boolean present(@Nullable final GolfCourse course) {
                if (course == null) {
                        log.error("Stored golf course is missing");
                        return false;
                }
                return true;
        }

        private static boolean present(@Nullable final GolfCourseOs course) {
                if (course == null) {
                        log.error("Golf course catalog entry is missing");
                        return false;
                }
                return true;
        }
}

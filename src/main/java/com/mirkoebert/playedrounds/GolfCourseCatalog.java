package com.mirkoebert.playedrounds;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Component
@RequiredArgsConstructor
@Slf4j
public class GolfCourseCatalog {
        private static final List<GolfCourse> COURSES = List.of(
                        course("Fischland", 5, 4, 3, 5, 3, 4, 4, 3, 4),
                        course("Tessin", 4, 5, 3, 4, 4, 5, 4, 4, 3),
                        course("Grambek", 4, 5, 3, 4, 4, 4, 3, 4, 4, 4, 3, 4, 5, 4, 5, 4, 3, 4)
        );
        private final GolfCourseRepository golfCourseRepository;

        private static GolfCourse course(final String name, final int... pars) {
                return GolfCourse
                        .builder()
                        .name(name)
                        .holes(IntStream
                                .range(0, pars.length)
                                .mapToObj(i -> Hole.builder().number(i + 1).par(pars[i]).build())
                                .toList()
                        )
                        .build();
        }

        public @NonNull List<GolfCourse> findAll() {
                log.info("Finding selectable golf courses");
                List<GolfCourse> selectable = List.of();
                try {
                        selectable = loadSelectable();
                        return selectable;
                } finally {
                        log.info("Found {} selectable golf courses", selectable.size());
                }
        }

        public @NonNull Optional<GolfCourse> findByName(@Nullable final String name) {
                log.info("Finding selectable golf course by name");
                Optional<GolfCourse> found = Optional.empty();
                try {
                        if (name == null || name.isBlank()) {
                                log.error("Golf course name is missing");
                                return found;
                        }
                        found = loadSelectable()
                                .stream()
                                .filter(course -> name.equals(course.getName()))
                                .findFirst();
                        return found;
                } finally {
                        log.info("Finished finding selectable golf course present={}", found.isPresent());
                }
        }

        private @NonNull List<GolfCourse> loadSelectable() {
                final List<GolfCourse> catalogCourses = catalogCourses();
                final Set<String> names = catalogCourses
                        .stream()
                        .map(GolfCourse::getName)
                        .collect(Collectors.toCollection(LinkedHashSet::new));
                final List<GolfCourse> selectable = new ArrayList<>(catalogCourses);
                storedCourses()
                        .stream()
                        .filter(course -> names.add(course.getName()))
                        .forEach(selectable::add);
                return List.copyOf(selectable);
        }

        private @NonNull List<GolfCourse> catalogCourses() {
                return COURSES.stream().filter(GolfCourseCatalog::named).toList();
        }

        private @NonNull List<GolfCourse> storedCourses() {
                final List<GolfCourse> stored = golfCourseRepository.findAll();
                if (stored == null) {
                        log.error("Stored golf courses are missing");
                        return List.of();
                }
                return stored.stream().filter(this::selectableStored).sorted(byNameThenOsmId()).toList();
        }

        private boolean selectableStored(@Nullable final GolfCourse course) {
                if (course == null) {
                        log.error("Stored golf course is missing");
                        return false;
                }
                if (course.getName() == null || course.getName().isBlank()) {
                        log.error("Stored golf course name is missing");
                        return false;
                }
                final List<Hole> holes = course.getHoles();
                if (holes == null || holes.isEmpty()) {
                        log.error("Stored golf course {} has no holes", course.getOsmId());
                        return false;
                }
                return true;
        }

        private static boolean named(@Nullable final GolfCourse course) {
                if (course == null) {
                        log.error("Catalog golf course is missing");
                        return false;
                }
                if (course.getName() == null || course.getName().isBlank()) {
                        log.error("Catalog golf course name is missing");
                        return false;
                }
                return true;
        }

        private static Comparator<GolfCourse> byNameThenOsmId() {
                final Collator collator = Collator.getInstance(Locale.GERMAN);
                collator.setStrength(Collator.SECONDARY);
                return Comparator
                        .comparing(GolfCourse::getName, Comparator.nullsLast(collator))
                        .thenComparingLong(GolfCourse::getOsmId);
        }
}

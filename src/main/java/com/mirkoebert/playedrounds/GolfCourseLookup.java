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

@Component
@RequiredArgsConstructor
@Slf4j
class GolfCourseLookup {
        private final GolfCourseCatalog catalog;
        private final GolfCourseRepository golfCourseRepository;

        @NonNull
        List<GolfCourse> findAll() {
                log.info("Finding selectable golf courses");
                List<GolfCourse> selectable = List.of();
                try {
                        selectable = loadSelectable();
                        return selectable;
                } finally {
                        log.info("Found {} selectable golf courses", selectable.size());
                }
        }

        @NonNull
        Optional<GolfCourse> findByName(final String name) {
                log.info("Finding selectable golf course by name");
                Optional<GolfCourse> found = Optional.empty();
                try {
                        if (name == null || name.isBlank()) {
                                log.error("Golf course name is missing");
                                return found;
                        }
                        found = loadSelectable().stream().filter(course -> name.equals(course.getName())).findFirst();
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
                final List<GolfCourse> catalogCourses = catalog.findAll();
                if (catalogCourses == null) {
                        log.error("Golf course catalog is missing");
                        return List.of();
                }
                return catalogCourses.stream().filter(GolfCourseLookup::named).toList();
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

package com.mirkoebert.courses;

import com.mirkoebert.playedrounds.GolfCourse;
import com.mirkoebert.playedrounds.Hole;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Turns an OpenStreetMap golf-course relation into holes with pars.
 */
@Service
@Slf4j
class GolfCourseDetailsService {

        private final OpemStreetmapSecondaryController openStreetMap;

        GolfCourseDetailsService(@NonNull final OpemStreetmapSecondaryController openStreetMap) {
                this.openStreetMap = openStreetMap;
        }

        @Nullable GolfCourse findDetails(@Nullable final GolfCourseOs course) {
                log.info("Finding golf course details for {}", course == null ? null : course.id());
                try {
                        return loadDetails(course);
                } finally {
                        log.info("Finished finding golf course details for {}", course == null ? null : course.id());
                }
        }

        private @Nullable GolfCourse loadDetails(@Nullable final GolfCourseOs course) {
                if (course == null) {
                        log.error("Golf course is missing");
                        return null;
                }
                final String body = openStreetMap.fetchHoleWays(course.id());
                if (body == null || body.isBlank()) {
                        log.error("Overpass response for relation {} is empty", course.id());
                        return null;
                }
                final JsonNode root;
                try {
                        root = JsonMapper.builder().build().readTree(body);
                } catch (final JacksonException exception) {
                        log.error("Overpass response for relation {} is unreadable", course.id(), exception);
                        return null;
                }
                if (root == null || root.isNull() || root.isMissingNode()) {
                        log.error("Overpass response for relation {} has no elements array", course.id());
                        return null;
                }
                final JsonNode elements = root.get("elements");
                if (elements == null || elements.isNull() || elements.isMissingNode() || !elements.isArray()) {
                        log.error("Overpass response for relation {} has no elements array", course.id());
                        return null;
                }
                final List<Hole> holes = new ArrayList<>();
                final boolean invalid = elements.valueStream().anyMatch(element -> {
                        final Hole hole = toHole(element);
                        if (hole == null) {
                                return true;
                        }
                        holes.add(hole);
                        return false;
                });
                if (invalid) {
                        return null;
                }
                final List<Hole> sorted = holes.stream()
                                .sorted(Comparator.comparingInt(Hole::getNumber))
                                .toList();
                return GolfCourse.builder().name(course.name()).holes(sorted).build();
        }

        private static @Nullable Hole toHole(@Nullable final JsonNode element) {
                if (element == null || element.isNull() || element.isMissingNode()) {
                        log.error("Golf hole element is missing");
                        return null;
                }
                final JsonNode tags = element.get("tags");
                if (tags == null || tags.isNull() || tags.isMissingNode()) {
                        log.error("Golf hole tags are missing");
                        return null;
                }
                final Integer number = integerTag(tags, "ref");
                if (number == null) {
                        return null;
                }
                final Integer par = integerTag(tags, "par");
                if (par == null) {
                        return null;
                }
                return Hole.builder().number(number).par(par).build();
        }

        private static @Nullable Integer integerTag(@NonNull final JsonNode tags, @NonNull final String name) {
                final JsonNode node = tags.get(name);
                if (node == null || node.isNull() || node.isMissingNode()) {
                        log.error("Golf hole tag {} is missing", name);
                        return null;
                }
                final String text = node.asString(null);
                if (text == null || text.isBlank()) {
                        log.error("Golf hole tag {} is blank", name);
                        return null;
                }
                try {
                        return Integer.parseInt(text);
                } catch (final NumberFormatException exception) {
                        log.error("Golf hole tag {} is not an integer", name, exception);
                        return null;
                }
        }
}

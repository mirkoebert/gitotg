package com.mirkoebert.courses;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * OpenStreetMap golf courses from classpath {@code golfplaetze.json}, loaded once at startup.
 */
@Service
@Slf4j
class GolfCourseOsService {
        private static final String CATALOG = "golfplaetze.json";
        private List<GolfCourseOs> courses;

        List<GolfCourseOs> findAll() {
                log.info("Finding all golf courses");
                if (courses == null) {
                        log.error("Golf course catalog {} is not loaded", CATALOG);
                        return List.of();
                }
                log.info("Found {} golf courses", courses.size());
                return courses;
        }

        @PostConstruct
        void load() {
                log.info("Loading golf courses from {}", CATALOG);
                final ClassPathResource resource = new ClassPathResource(CATALOG);
                if (!resource.exists()) {
                        log.error("Golf course catalog {} is missing", CATALOG);
                        throw new IllegalStateException("Golf course catalog " + CATALOG + " is missing");
                }
                final JsonNode root;
                try (InputStream input = resource.getInputStream()) {
                        if (input == null) {
                                log.error("Golf course catalog {} is missing", CATALOG);
                                throw new IllegalStateException("Golf course catalog " + CATALOG + " is missing");
                        }
                        root = JsonMapper.builder().build().readTree(input);
                } catch (final FileNotFoundException exception) {
                        log.error("Golf course catalog {} is missing", CATALOG, exception);
                        throw new IllegalStateException("Golf course catalog " + CATALOG + " is missing", exception);
                } catch (final IOException | JacksonException exception) {
                        log.error("Golf course catalog {} is unreadable", CATALOG, exception);
                        throw new IllegalStateException("Golf course catalog " + CATALOG + " is unreadable", exception);
                }
                if (root == null || root.isNull() || root.isMissingNode()) {
                        log.error("Golf course catalog {} has no elements array", CATALOG);
                        throw new IllegalStateException("Golf course catalog " + CATALOG + " has no elements array");
                }
                final JsonNode elements = root.path("elements");
                if (elements == null || elements.isNull() || elements.isMissingNode() || !elements.isArray()) {
                        log.error("Golf course catalog {} has no elements array", CATALOG);
                        throw new IllegalStateException("Golf course catalog " + CATALOG + " has no elements array");
                }
                courses = List.copyOf(elements
                        .valueStream()
                        .map(GolfCourseOsService::toCourse)
                        .flatMap(Optional::stream)
                        .filter(GolfCourseOsService::withoutRange)
                        .toList()
                );
                log.info("Loaded {} golf courses from {}", courses.size(), CATALOG);
        }

        private static boolean withoutRange(final GolfCourseOs course) {
                final String name = course.name();
                if (name == null) {
                        log.error("Golf course {} has no name", course.id());
                        return false;
                }
                if (name.toLowerCase(Locale.ROOT).contains("range")
                                || name.toLowerCase(Locale.ROOT).contains("indoor")
                                || name.toLowerCase(Locale.ROOT).contains("minigolf")
                                || name.toLowerCase(Locale.ROOT).contains("swin")
                                || name.toLowerCase(Locale.ROOT).contains("disc")
                                || name.toLowerCase(Locale.ROOT).contains("fußball")) {
                        log.debug(
                                        "Skipping golf course {} because its name {} contains critical word",
                                        course.id(),
                                        name
                        );
                        return false;
                }
                return true;
        }

        private static Optional<GolfCourseOs> toCourse(final JsonNode element) {
                if (element == null || element.isNull() || element.isMissingNode()) {
                        log.debug("Skipping golf course element because the element is missing");
                        return Optional.empty();
                }
                final JsonNode idNode = element.path("id");
                if (idNode == null || idNode.isNull() || idNode.isMissingNode() || !idNode.canConvertToLong()) {
                        log.debug("Skipping golf course element because its id is missing");
                        return Optional.empty();
                }
                final long id = idNode.asLong();
                final JsonNode tags = element.path("tags");
                if (tags == null || tags.isNull() || tags.isMissingNode()) {
                        log.debug("Skipping golf course {} because its tags are missing", id);
                        return Optional.empty();
                }
                final JsonNode nameNode = tags.path("name");
                if (nameNode == null || nameNode.isNull() || nameNode.isMissingNode()) {
                        log.debug("Skipping golf course {} because its name is missing", id);
                        return Optional.empty();
                }
                final String name = nameNode.asString(null);
                if (name == null) {
                        log.debug("Skipping golf course {} because its name is missing", id);
                        return Optional.empty();
                }
                if (name.isBlank()) {
                        log.debug("Skipping golf course {} because its name is blank", id);
                        return Optional.empty();
                }
                return Optional.of(new GolfCourseOs(name, id));
        }
}

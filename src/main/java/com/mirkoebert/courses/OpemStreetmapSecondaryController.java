package com.mirkoebert.courses;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Loads golf-hole ways for one OpenStreetMap relation from the Overpass API.
 */
@Component
@Slf4j
class OpemStreetmapSecondaryController {

        private static final String OVERPASS_URL = "https://overpass-api.de/api/interpreter";
        private static final String USER_AGENT = "giotg/1.0 (mirko@ebert-p.com)";
        private static final long AREA_ID_OFFSET = 3_600_000_000L;

        private final RestClient restClient;

        OpemStreetmapSecondaryController(final RestClient.@NonNull Builder restClientBuilder) {
                this.restClient = restClientBuilder.build();
        }

        @Nullable String fetchHoleWays(final long relationId) {
                log.info("Fetching hole ways for relation {}", relationId);
                final long areaId = relationId + AREA_ID_OFFSET;
                final String query = "[out:json][timeout:60]; area(id:" + areaId
                                + ")->.a; way[\"golf\"=\"hole\"](area.a); out tags;";
                final LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
                form.add("data", query);
                try {
                        final String body = restClient.post()
                                        .uri(OVERPASS_URL)
                                        .header(HttpHeaders.USER_AGENT, USER_AGENT)
                                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                                        .body(form)
                                        .retrieve()
                                        .body(String.class);
                        log.info("Fetched hole ways for relation {}", relationId);
                        return body;
                } catch (final RestClientException exception) {
                        log.error("Overpass request failed for relation {}", relationId, exception);
                        return null;
                }
        }
}

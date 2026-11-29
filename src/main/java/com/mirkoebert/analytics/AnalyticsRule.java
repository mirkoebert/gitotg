package com.mirkoebert.analytics;

import java.util.List;

public record AnalyticsRule(String name, String description, List<String> suggestedFields) {
        public AnalyticsRule {
                suggestedFields = suggestedFields == null ? List.of() : List.copyOf(suggestedFields);
        }
}

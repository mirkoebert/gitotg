package com.mirkoebert.analytics;

public record AnalyticRuleResult(AnalyticsRule rule, Boolean result, String suggestions) {}

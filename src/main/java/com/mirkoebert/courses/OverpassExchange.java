package com.mirkoebert.courses;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * POSTs one Overpass interpreter request and returns the response body.
 */
@FunctionalInterface
interface OverpassExchange {
        @Nullable
        String post(@NonNull String url, @NonNull String userAgent, @NonNull String data);
}

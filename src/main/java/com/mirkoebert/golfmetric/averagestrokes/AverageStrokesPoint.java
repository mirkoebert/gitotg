package com.mirkoebert.golfmetric.averagestrokes;

import org.jspecify.annotations.Nullable;

public record AverageStrokesPoint(
                @Nullable Double averageStrokes,
                @Nullable Double averageStrokesPar3,
                @Nullable Double averageStrokesPar4,
                @Nullable Double averageStrokesPar5
) {}

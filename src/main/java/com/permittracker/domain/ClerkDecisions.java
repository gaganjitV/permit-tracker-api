package com.permittracker.domain;

import java.time.Duration;

/** How many applications one clerk decided, and how long those took on average. */
public record ClerkDecisions(String clerk, long decisions, Duration averageTime) {
}

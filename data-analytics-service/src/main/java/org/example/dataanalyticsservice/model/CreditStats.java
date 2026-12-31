package org.example.dataanalyticsservice.model;

public record CreditStats(long pending, long accepted, long refused,
                          double averageDelayHours) {
}
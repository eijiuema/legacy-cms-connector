package com.connectorjournal.connector.ratelimit;

public interface RateLimiter {
    void acquire();

    void shutdown();
}
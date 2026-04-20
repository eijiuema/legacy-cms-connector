package com.connectorjournal.connector.ratelimit;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public class TokenBucketRateLimiter implements RateLimiter {
    private final int capacity;
    private final double refillRate;
    private final ReentrantLock lock = new ReentrantLock();
    private final ScheduledExecutorService scheduler;

    private double availableTokens;
    private volatile boolean running = true;

    public TokenBucketRateLimiter(int rateLimitPerMinute) {
        this.capacity = rateLimitPerMinute;
        this.refillRate = rateLimitPerMinute / 60.0;
        this.availableTokens = capacity;
        this.scheduler = Executors.newSingleThreadScheduledExecutor();

        scheduler.scheduleAtFixedRate(() -> {
            lock.lock();
            try {
                if (running && availableTokens < capacity) {
                    availableTokens = Math.min(capacity, availableTokens + refillRate);
                }
            } finally {
                lock.unlock();
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    @Override
    public void acquire() {
        lock.lock();
        try {
            while (!tryAcquireInternal()) {
                lock.unlock();
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                lock.lock();
            }
        } finally {
            lock.unlock();
        }
    }

    private boolean tryAcquireInternal() {
        if (!running) {
            return true;
        }
        if (availableTokens >= 1) {
            availableTokens -= 1;
            return true;
        }
        return false;
    }

    @Override
    public void shutdown() {
        lock.lock();
        try {
            running = false;
        } finally {
            lock.unlock();
        }
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
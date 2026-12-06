package com.kiwi1969.graaljs;

import org.graalvm.polyglot.Source;

import java.time.Instant;

public final class CachedScript {
    private final Source source;
    private final Instant dateAdded = Instant.now();

    // Marked volatile so the JSP/Admin screen sees changes instantly across all threads
    private volatile long requestCount = 0;
    private volatile double averageExecutionMillis = 0.0;
    private volatile long maxExecutionMillis = 0;
    private volatile long minExecutionMillis = Long.MAX_VALUE; // Sentinel high value
    private volatile long lastExecutionMillis = 0;
    private volatile Instant dateLastUsed = Instant.now();

    public CachedScript(Source source) {
        this.source = source;
    }

    // Getters and Setters
    public Source getSource() { return source; }
    public long getRequestCount() { return requestCount; }
    public double getAverageExecutionMillis() { return averageExecutionMillis; }
    public Instant getDateAdded() { return dateAdded; }
    public Instant getDateLastUsed() { return dateLastUsed; }
    
    // Clean getter ensures we don't display Long.MAX_VALUE if a script hasn't run yet
    public long getMinExecutionMillis() { 
        return (requestCount == 0) ? 0 : minExecutionMillis; 
    }
    public long getMaxExecutionMillis() { 
        return (requestCount == 0) ? 0 : maxExecutionMillis; 
    }
    public long getLastExecutionMillis() { 
        return (requestCount == 0) ? 0 : lastExecutionMillis; 
    }

    public synchronized void recordExecution(long durationMillis) {
        this.dateLastUsed = Instant.now();
        this.lastExecutionMillis = durationMillis;
        long totalCount = ++this.requestCount;

        // Running average calculation
        this.averageExecutionMillis = ((this.averageExecutionMillis * (totalCount - 1)) + durationMillis) / totalCount;
        
        // Track maximum boundary
        if (durationMillis > this.maxExecutionMillis) {
            this.maxExecutionMillis = durationMillis;
        }
        
        // Track minimum boundary
        if (durationMillis < this.minExecutionMillis) {
            this.minExecutionMillis = durationMillis;
        }
    }
}
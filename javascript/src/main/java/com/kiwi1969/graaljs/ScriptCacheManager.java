package com.kiwi1969.graaljs;

import org.graalvm.polyglot.Source;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

public final class ScriptCacheManager {
    private final ConcurrentHashMap<String, CachedScript> cache = new ConcurrentHashMap<>();

    /**
     * Resolves, compiles, and caches a script source atomically.
     */
    public Source getScriptSource(String scriptPath) {
        CachedScript cached = cache.computeIfAbsent(scriptPath, path -> {
            try {
                String languageId = "js"; 
                Source source;

                if (isURL(path)) {
                    source = Source.newBuilder(languageId, java.net.URI.create(path).toURL())
                        .cached(true)
                        .build();
                } else {
                    File scriptFile = new File(path);
                    source = Source.newBuilder(languageId, scriptFile)
                        .name(scriptFile.getPath())
                        .cached(true)
                        .build();
                }

                return new CachedScript(source);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });

        return cached.getSource();
    }

    public void recordExecutionTime(String scriptPath, long startNanos) {
        if (scriptPath != null) {
            long durationMillis = (System.nanoTime() - startNanos) / 1_000_000;
            // Uses a fallback empty Source constructor if it doesn't exist yet
            cache.computeIfAbsent(scriptPath, k -> new CachedScript(null)).recordExecution(durationMillis);
        }
    }

    public long getRequestCount(String scriptPath) {
        CachedScript cached = cache.get(scriptPath);
        return cached != null ? cached.getRequestCount() : 0L;
    }

    public double getAverageResp(String scriptPath) {
        CachedScript cached = cache.get(scriptPath);
        return cached != null ? cached.getAverageExecutionMillis() : 0.0;
    }

    public long getMaxResp(String scriptPath) {
        CachedScript cached = cache.get(scriptPath);
        return cached != null ? cached.getMaxExecutionMillis() : 0L;
    }

    public long getMinResp(String scriptPath) {
        CachedScript cached = cache.get(scriptPath);
        return cached != null ? cached.getMinExecutionMillis() : 0L;
    }

    public Instant getDateAdded(String scriptPath) {
        CachedScript cached = cache.get(scriptPath);
        return cached != null ? cached.getDateAdded() : null;
    }

    public Instant getDateLastUsed(String scriptPath) {
        CachedScript cached = cache.get(scriptPath);
        return cached != null ? cached.getDateLastUsed() : null;
    }

    public boolean evict(String scriptPath) {
        return cache.remove(scriptPath) != null;
    }

    public Collection<CachedScript> getAllEntries() {
        return cache.values();
    }

    /**
     * Checks if a script is currently loaded and tracked in the cache.
     */
    public boolean isCached(String scriptPath) {
        if (scriptPath == null) {
            return false;
        }
        return cache.containsKey(scriptPath);
    }
    
    public CachedScript getCached(String scriptPath) {
        return cache.get(scriptPath);
    }

    private boolean isURL(String path) {
        return path != null && (path.startsWith("http://") || path.startsWith("https://"));
    }
}

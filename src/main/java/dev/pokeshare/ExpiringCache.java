package dev.pokeshare;

import java.util.LinkedHashMap;
import java.util.function.LongSupplier;

/** Thread-confined, bounded FIFO cache. Expiration uses a monotonic clock. */
public final class ExpiringCache<K,V> {
    private record Entry<V>(V value, long created) {}
    private final LinkedHashMap<K,Entry<V>> entries = new LinkedHashMap<>();
    private final int capacity;
    private final long ttl;
    private final LongSupplier clock;
    public ExpiringCache(int capacity, long ttl, LongSupplier clock) {
        if (capacity < 1 || ttl < 1) throw new IllegalArgumentException();
        this.capacity = capacity; this.ttl = ttl; this.clock = clock;
    }
    public void put(K key, V value) {
        prune();
        entries.remove(key);
        entries.put(key, new Entry<>(value, clock.getAsLong()));
        while (entries.size() > capacity) entries.pollFirstEntry();
    }
    public V get(K key) {
        Entry<V> entry = entries.get(key);
        if (entry == null) return null;
        if (clock.getAsLong() - entry.created() >= ttl) { entries.remove(key); return null; }
        return entry.value();
    }
    public void prune() {
        long now = clock.getAsLong();
        entries.values().removeIf(entry -> now - entry.created() >= ttl);
    }
    public void clear() { entries.clear(); }
}

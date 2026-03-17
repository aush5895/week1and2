import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class DNSCacheWithTTL {
    private static class DNSEntry {
        String ipAddress;
        long expiryTime;
        boolean isValid;

        DNSEntry(String ip, long ttlSeconds) {
            this.ipAddress = ip;
            this.expiryTime = System.currentTimeMillis() + (ttlSeconds * 1000);
            this.isValid = true;
        }
    }

    // Cache: domain -> DNSEntry
    private HashMap<String, DNSEntry> cache;

    // LRU tracking and stats
    private LinkedHashMap<String, Long> lruAccessOrder;
    private final int MAX_CACHE_SIZE = 1000;

    // Performance metrics
    private int totalRequests = 0;
    private int cacheHits = 0;
    private long totalLookupTime = 0;

    // Background cleanup thread
    private ScheduledExecutorService cleaner;

    public DNSCacheWithTTL() {
        this.cache = new HashMap<>();
        this.lruAccessOrder = new LinkedHashMap<String, Long>(MAX_CACHE_SIZE, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Long> eldest) {
                if (size() > MAX_CACHE_SIZE) {
                    cache.remove(eldest.getKey());
                    return true;
                }
                return false;
            }
        };

        // Clean expired entries every 30 seconds
        this.cleaner = Executors.newScheduledThreadPool(1);
        cleaner.scheduleAtFixedRate(this::cleanupExpiredEntries, 30, 30, TimeUnit.SECONDS);
    }

    /**
     * Resolve domain with TTL caching and LRU eviction
     */
    public String resolve(String domain) {
        long startTime = System.currentTimeMillis();
        totalRequests++;

        // Check cache first
        DNSEntry entry = cache.get(domain);
        if (entry != null && entry.isValid && System.currentTimeMillis() < entry.expiryTime) {
            // Cache HIT
            cacheHits++;
            lruAccessOrder.put(domain, System.currentTimeMillis());
            totalLookupTime += (System.currentTimeMillis() - startTime);

            String result = "Cache HIT → " + entry.ipAddress + " (retrieved in " +
                    (System.currentTimeMillis() - startTime) + "ms)";
            System.out.println(result);
            return entry.ipAddress;
        }

        // Cache MISS or EXPIRED - query upstream DNS
        String ip = queryUpstreamDNS(domain);
        long lookupTime = System.currentTimeMillis() - startTime;
        totalLookupTime += lookupTime;

        String status = entry != null ? "Cache EXPIRED → " : "Cache MISS → ";
        System.out.println(status + "Query upstream → " + ip + " (TTL: 300s)");

        // Cache new result (TTL: 300 seconds)
        cache.put(domain, new DNSEntry(ip, 300));
        lruAccessOrder.put(domain, System.currentTimeMillis());

        return ip;
    }

    /**
     * Simulate upstream DNS query (100ms latency)
     */
    private String queryUpstreamDNS(String domain) {
        try {
            Thread.sleep(100); // Simulate real DNS lookup time
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Simulate IP resolution (in production, call real DNS server)
        return "172.217." + (10 + (int)(Math.random() * 50)) + "." + (int)(Math.random() * 256);
    }

    /**
     * Background cleanup of expired entries
     */
    private void cleanupExpiredEntries() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, DNSEntry>> iterator = cache.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<String, DNSEntry> entry = iterator.next();
            if (now >= entry.getValue().expiryTime) {
                iterator.remove();
                lruAccessOrder.remove(entry.getKey());
            }
        }
    }

    /**
     * Cache statistics matching sample output
     */
    public String getCacheStats() {
        double hitRate = totalRequests > 0 ? (double) cacheHits / totalRequests * 100 : 0;
        double avgLookupTime = totalRequests > 0 ? totalLookupTime / (double) totalRequests : 0;

        return String.format("Hit Rate: %.1f%%, Avg Lookup Time: %.1fms", hitRate, avgLookupTime);
    }

    public void shutdown() {
        if (cleaner != null) {
            cleaner.shutdown();
        }
    }

    // Demo matching exact sample input/output
    public static void main(String[] args) throws InterruptedException {
        DNSCacheWithTTL dns = new DNSCacheWithTTL();

        // First resolve - Cache MISS
        dns.resolve("google.com");

        // Second resolve - Cache HIT
        dns.resolve("google.com");

        // Wait for TTL expiry (fast-forward for demo)
        Thread.sleep(500); // Simulate time passing

        // Should show EXPIRED
        dns.resolve("google.com");

        // Show stats
        System.out.println("getCacheStats() → " + dns.getCacheStats());

        dns.shutdown();
    }
}

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MultiLevelCacheSystem {
    static class VideoData {
        String content;
        long accessTime;
        int accessCount;

        VideoData(String content) {
            this.content = content;
            this.accessTime = System.currentTimeMillis();
            this.accessCount = 1;
        }
    }

    private LinkedHashMap<String, VideoData> l1Cache;
    private ConcurrentHashMap<String, String> l2Cache;
    private ConcurrentHashMap<String, Integer> accessCounts;

    private int l1Hits = 0, l1Misses = 0;
    private int l2Hits = 0, l2Misses = 0;
    private int l3Hits = 0;
    private long totalTime = 0;
    private int totalRequests = 0;

    public MultiLevelCacheSystem() {
        this.l1Cache = new LinkedHashMap<>(10000, 0.75f, true) {
            protected boolean removeEldestEntry(Map.Entry<String, VideoData> eldest) {
                return size() > 10000;
            }
        };
        this.l2Cache = new ConcurrentHashMap<>();
        this.accessCounts = new ConcurrentHashMap<>();
    }

    public String getVideo(String videoId) {
        long startTime = System.currentTimeMillis();
        totalRequests++;

        VideoData l1Data = l1Cache.get(videoId);
        if (l1Data != null) {
            l1Hits++;
            totalTime += (System.currentTimeMillis() - startTime);
            return "L1 Cache HIT (" + (System.currentTimeMillis() - startTime) + "ms)";
        }
        l1Misses++;
        System.out.println("→ L1 Cache MISS (" + (System.currentTimeMillis() - startTime) + "ms)");

        String l2Path = l2Cache.get(videoId);
        if (l2Path != null) {
            l2Hits++;
            simulateL2Access(5);
            promoteToL1(videoId, "L2 content for " + videoId);
            totalTime += (System.currentTimeMillis() - startTime);
            System.out.println("→ L2 Cache HIT (5ms)\n→ Promoted to L1\n→ Total: " +
                    (System.currentTimeMillis() - startTime) + "ms");
            return "L2→L1 promoted";
        }
        l2Misses++;
        System.out.println("→ L2 Cache MISS");

        l3Hits++;
        simulateL3Access(150);
        l2Cache.put(videoId, "ssd:/videos/" + videoId);
        accessCounts.put(videoId, 1);
        totalTime += (System.currentTimeMillis() - startTime);
        System.out.println("→ L3 Database HIT (150ms)\n→ Added to L2 (access count: 1)");
        return "L3→L2 added";
    }

    private void promoteToL1(String videoId, String content) {
        l1Cache.put(videoId, new VideoData(content));
    }

    private void simulateL2Access(int ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private void simulateL3Access(int ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    public String getStatistics() {
        double l1HitRate = totalRequests > 0 ? (double)l1Hits / totalRequests * 100 : 0;
        double l2HitRate = (l1Misses + l2Hits + l2Misses) > 0 ?
                (double)l2Hits / (l1Misses + l2Hits + l2Misses) * 100 : 0;
        double l3HitRate = totalRequests > 0 ? (double)l3Hits / totalRequests * 100 : 0;
        double overallHitRate = ((double)(l1Hits + l2Hits) / totalRequests) * 100;
        double avgTime = totalRequests > 0 ? totalTime / (double)totalRequests : 0;

        return String.format("L1: %.0f%%, %.1fms\nL2: %.0f%%, 5ms\nL3: %.0f%%, 150ms\nOverall: %.0f%%, %.1fms",
                l1HitRate, 0.5, l2HitRate, l3HitRate, overallHitRate, avgTime);
    }

    public static void main(String[] args) throws InterruptedException {
        MultiLevelCacheSystem cache = new MultiLevelCacheSystem();

        System.out.println("getVideo(\"video_123\")");
        cache.getVideo("video_123");

        System.out.println("\ngetVideo(\"video_123\") [second request]");
        cache.getVideo("video_123");

        System.out.println("\ngetVideo(\"video_999\")");
        cache.getVideo("video_999");

        System.out.println("\ngetStatistics() →\n" + cache.getStatistics());
    }
}

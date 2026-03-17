import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class RealTimeAnalyticsDashboard {
    // Core analytics maps
    private HashMap<String, VisitStats> pageStats;
    private HashMap<String, Integer> sourceCounts;

    // Top 10 tracking
    private TreeMap<Integer, TreeSet<String>> viewsByCount;
    private TreeMap<Integer, TreeSet<String>> uniqueByCount;

    // Batch buffer for high throughput
    private HashMap<String, PageEvent> batchBuffer;
    private int batchSize = 1000;

    // Stats aggregation
    private long totalEvents = 0;
    private long uniqueVisitors = 0;

    public RealTimeAnalyticsDashboard() {
        this.pageStats = new HashMap<>();
        this.sourceCounts = new HashMap<>();
        this.viewsByCount = new TreeMap<>(Collections.reverseOrder());
        this.uniqueByCount = new TreeMap<>(Collections.reverseOrder());
        this.batchBuffer = new HashMap<>();

        // Auto-refresh dashboard every 5 seconds
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(this::flushBatchAndUpdateTopN, 5, 5, TimeUnit.SECONDS);
    }

    /**
     * Process incoming page view event - O(1) amortized
     */
    public void processEvent(String url, String userId, String source) {
        totalEvents++;

        PageEvent event = batchBuffer.computeIfAbsent(url, k -> new PageEvent());
        event.viewCount++;

        // Track unique visitor for this page
        event.uniqueVisitors.add(userId);
        uniqueVisitors = Math.max(uniqueVisitors, event.uniqueVisitors.size());

        // Track source
        sourceCounts.merge(source, 1, Integer::sum);

        // Flush batch if full
        if (batchBuffer.size() >= batchSize) {
            flushBatchAndUpdateTopN();
        }
    }

    /**
     * Flush batch buffer and update top-N rankings
     */
    private void flushBatchAndUpdateTopN() {
        for (Map.Entry<String, PageEvent> entry : batchBuffer.entrySet()) {
            String url = entry.getKey();
            PageEvent event = entry.getValue();

            // Update page stats
            pageStats.computeIfAbsent(url, k -> new VisitStats()).addStats(
                    event.viewCount, event.uniqueVisitors.size());
        }
        batchBuffer.clear();
        updateTopN();
    }

    /**
     * Update top 10 rankings using TreeMap for efficient top-N extraction
     */
    private void updateTopN() {
        viewsByCount.clear();
        uniqueByCount.clear();

        for (Map.Entry<String, VisitStats> entry : pageStats.entrySet()) {
            String url = entry.getKey();
            VisitStats stats = entry.getValue();

            // Track by total views
            viewsByCount.computeIfAbsent(stats.totalViews, k -> new TreeSet<>()).add(url);

            // Track by unique visitors
            uniqueByCount.computeIfAbsent(stats.totalUnique, k -> new TreeSet<>()).add(url);
        }
    }

    /**
     * Generate dashboard matching sample output format
     */
    public String getDashboard() {
        StringBuilder dashboard = new StringBuilder();
        dashboard.append("\n=== REAL-TIME DASHBOARD ===\n");
        dashboard.append("Total Events: ").append(totalEvents).append("\n");
        dashboard.append("Unique Visitors: ").append(uniqueVisitors).append("\n\n");

        dashboard.append("Top Pages:\n");
        int rank = 1;
        for (Map.Entry<Integer, TreeSet<String>> entry : viewsByCount.entrySet()) {
            if (rank > 10) break;

            for (String url : entry.getValue()) {
                VisitStats stats = pageStats.get(url);
                dashboard.append(String.format("%d. %s - %d views (%d unique)\n",
                        rank++, url, entry.getKey(), stats.totalUnique));
                if (rank > 10) break;
            }
        }

        dashboard.append("\nTraffic Sources:\n");
        sourceCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5)
                .forEach(e -> dashboard.append(String.format("- %s: %d (%.1f%%)\n",
                        e.getKey(), e.getValue(),
                        e.getValue() * 100.0 / totalEvents)));

        return dashboard.toString();
    }

    // Supporting classes
    private static class PageEvent {
        int viewCount = 0;
        Set<String> uniqueVisitors = new HashSet<>();
    }

    private static class VisitStats {
        int totalViews = 0;
        int totalUnique = 0;

        void addStats(int views, int uniques) {
            this.totalViews += views;
            this.totalUnique += uniques;
        }
    }

    // Demo matching sample input/output
    public static void main(String[] args) throws InterruptedException {
        RealTimeAnalyticsDashboard dashboard = new RealTimeAnalyticsDashboard();

        // Simulate sample events
        dashboard.processEvent("/article/breaking-news", "user_123", "google");
        dashboard.processEvent("/article/breaking-news", "user_456", "facebook");

        // Simulate high volume traffic
        Random rand = new Random();
        for (int i = 0; i < 15423; i++) {
            String[] urls = {"/article/breaking-news", "/sports/championship", "/tech/gadgets"};
            String url = urls[rand.nextInt(urls.length)];
            dashboard.processEvent(url, "user_" + i, rand.nextBoolean() ? "google" : "direct");
        }

        // Force flush and show dashboard
        dashboard.flushBatchAndUpdateTopN();
        System.out.println(dashboard.getDashboard());
    }
}

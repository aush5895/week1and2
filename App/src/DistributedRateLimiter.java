import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class DistributedRateLimiter {
    private static class TokenBucket {
        private AtomicLong tokens;
        private long lastRefillTime;
        private final long maxTokens;
        private final double refillRate;
        private final long windowSizeMs;

        TokenBucket(long maxTokens, double refillRate, long windowSizeMs) {
            this.tokens = new AtomicLong(maxTokens);
            this.lastRefillTime = System.currentTimeMillis();
            this.maxTokens = maxTokens;
            this.refillRate = refillRate;
            this.windowSizeMs = windowSizeMs;
        }

        public synchronized boolean consume() {
            refill();
            long available = tokens.get();
            if (available > 0) {
                tokens.decrementAndGet();
                return true;
            }
            return false;
        }

        public synchronized RateLimitStatus getStatus() {
            refill();
            return new RateLimitStatus(
                    maxTokens - tokens.get(),
                    (int)maxTokens,
                    lastRefillTime + windowSizeMs
            );
        }

        private void refill() {
            long now = System.currentTimeMillis();
            if (now > lastRefillTime + windowSizeMs) {
                tokens.set(maxTokens);
                lastRefillTime = now;
            } else {
                long tokensToAdd = (long)((now - lastRefillTime) * refillRate);
                tokens.set(Math.min(maxTokens, tokens.get() + tokensToAdd));
            }
            lastRefillTime = now;
        }
    }

    private ConcurrentHashMap<String, TokenBucket> clientBuckets;
    private final long MAX_TOKENS = 1000;
    private final double REFILL_RATE = 1000.0 / 3600000.0;
    private final long WINDOW_SIZE = 3600000;

    public DistributedRateLimiter() {
        this.clientBuckets = new ConcurrentHashMap<>();
    }

    public RateLimitResult checkRateLimit(String clientId) {
        TokenBucket bucket = clientBuckets.computeIfAbsent(clientId,
                k -> new TokenBucket(MAX_TOKENS, REFILL_RATE, WINDOW_SIZE));

        if (bucket.consume()) {
            RateLimitStatus status = bucket.getStatus();
            return new RateLimitResult(true, "Allowed (" + (MAX_TOKENS - status.used) + " requests remaining)");
        } else {
            RateLimitStatus status = bucket.getStatus();
            long retryAfter = (WINDOW_SIZE - (System.currentTimeMillis() - bucket.lastRefillTime)) / 1000;
            return new RateLimitResult(false, "Denied (0 requests remaining, retry after " + retryAfter + "s)");
        }
    }

    public RateLimitStatus getRateLimitStatus(String clientId) {
        TokenBucket bucket = clientBuckets.get(clientId);
        if (bucket == null) {
            return new RateLimitStatus(0, (int)MAX_TOKENS, System.currentTimeMillis() + WINDOW_SIZE);
        }
        return bucket.getStatus();
    }

    public static class RateLimitResult {
        public final boolean allowed;
        public final String message;

        RateLimitResult(boolean allowed, String message) {
            this.allowed = allowed;
            this.message = message;
        }
    }

    public static class RateLimitStatus {
        public final int used;
        public final int limit;
        public final long reset;

        RateLimitStatus(long used, int limit, long reset) {
            this.used = (int)used;
            this.limit = limit;
            this.reset = reset;
        }

        @Override
        public String toString() {
            return "{used: " + used + ", limit: " + limit + ", reset: " + reset + "}";
        }
    }

    public static void main(String[] args) throws InterruptedException {
        DistributedRateLimiter limiter = new DistributedRateLimiter();

        System.out.println("checkRateLimit(\"abc123\") → " +
                limiter.checkRateLimit("abc123").message);

        System.out.println("checkRateLimit(\"abc123\") → " +
                limiter.checkRateLimit("abc123").message);

        for (int i = 0; i < 998; i++) {
            limiter.checkRateLimit("abc123");
        }

        System.out.println("checkRateLimit(\"abc123\") → " +
                limiter.checkRateLimit("abc123").message);

        System.out.println("getRateLimitStatus(\"abc123\") → " +
                limiter.getRateLimitStatus("abc123"));
    }
}

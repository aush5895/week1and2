import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class FlashSaleInventoryManager {
    // Thread-safe stock tracking with O(1) lookup
    private ConcurrentHashMap<String, AtomicInteger> stockLevels;

    // Waiting lists per product (FIFO)
    private ConcurrentHashMap<String, Queue<Long>> waitingLists;

    // Per-product locks for critical sections
    private ConcurrentHashMap<String, ReentrantLock> productLocks;

    public FlashSaleInventoryManager() {
        this.stockLevels = new ConcurrentHashMap<>();
        this.waitingLists = new ConcurrentHashMap<>();
        this.productLocks = new ConcurrentHashMap<>();
    }

    /**
     * Instant stock availability check - O(1)
     */
    public int checkStock(String productId) {
        AtomicInteger stock = stockLevels.get(productId);
        return stock != null ? stock.get() : 0;
    }

    /**
     * Process purchase request - handles concurrency safely
     * @return true if purchase successful, false if added to waiting list
     */
    public PurchaseResult purchaseItem(String productId, long userId) {
        // Initialize if first time
        stockLevels.putIfAbsent(productId, new AtomicInteger(100));
        waitingLists.putIfAbsent(productId, new LinkedList<>());
        productLocks.putIfAbsent(productId, new ReentrantLock());

        AtomicInteger stock = stockLevels.get(productId);
        ReentrantLock lock = productLocks.get(productId);

        // Try to decrement stock atomically first
        if (stock.decrementAndGet() >= 0) {
            return new PurchaseResult(true, stock.get() + " units remaining");
        } else {
            // Stock went negative - revert and add to waitlist
            stock.incrementAndGet();

            lock.lock();
            try {
                Queue<Long> waitlist = waitingLists.get(productId);
                int position = waitlist.size() + 1;
                waitlist.add(userId);
                return new PurchaseResult(false, "Added to waiting list, position #" + position);
            } finally {
                lock.unlock();
            }
        }
    }

    /**
     * Notify waiting customer when stock is replenished
     */
    public void notifyWaitingCustomer(String productId, long userId) {
        ReentrantLock lock = productLocks.get(productId);
        if (lock != null) {
            lock.lock();
            try {
                Queue<Long> waitlist = waitingLists.get(productId);
                if (waitlist != null && waitlist.remove(userId)) {
                    // Stock was allocated to this user
                    System.out.println("User " + userId + " notified for " + productId);
                }
            } finally {
                lock.unlock();
            }
        }
    }

    /**
     * Demo matching sample input/output
     */
    public static void main(String[] args) throws InterruptedException {
        FlashSaleInventoryManager manager = new FlashSaleInventoryManager();

        // Sample usage matching requirements
        System.out.println("checkStock(\"IPHONE15_256GB\") → " +
                manager.checkStock("IPHONE15_256GB") + " units available");

        // Simulate 2 successful purchases
        PurchaseResult result1 = manager.purchaseItem("IPHONE15_256GB", 12345L);
        System.out.println("purchaseItem(\"IPHONE15_256GB\", userId=12345) → " + result1);

        PurchaseResult result2 = manager.purchaseItem("IPHONE15_256GB", 67890L);
        System.out.println("purchaseItem(\"IPHONE15_256GB\", userId=67890) → " + result2);

        // Simulate stock depletion (skip to 100th purchase for demo)
        for (int i = 3; i <= 100; i++) {
            manager.purchaseItem("IPHONE15_256GB", (long) i * 1000);
        }

        // 101st purchase goes to waiting list
        PurchaseResult result101 = manager.purchaseItem("IPHONE15_256GB", 99999L);
        System.out.println("purchaseItem(\"IPHONE15_256GB\", userId=99999) → " + result101);
    }

    // Result class for clean return values
    public static class PurchaseResult {
        private final boolean success;
        private final String message;

        public PurchaseResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() { return success; }
        @Override
        public String toString() {
            return success ? "Success, " + message : message;
        }
    }
}

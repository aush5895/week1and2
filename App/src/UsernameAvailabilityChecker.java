import java.util.*;

public class UsernameAvailabilityChecker {
    // Maps usernames to user IDs for O(1) lookup
    private HashMap<String, Long> usernameToUserId;

    // Tracks frequency of username attempts
    private HashMap<String, Integer> attemptFrequency;

    public UsernameAvailabilityChecker() {
        this.usernameToUserId = new HashMap<>();
        this.attemptFrequency = new HashMap<>();
    }

    /**
     * Check if username is available in O(1) time
     * @param username - the username to check
     * @return true if available, false if taken
     */
    public boolean checkAvailability(String username) {
        // Increment attempt frequency first
        attemptFrequency.put(username, attemptFrequency.getOrDefault(username, 0) + 1);

        // O(1) lookup using HashMap
        return !usernameToUserId.containsKey(username);
    }

    /**
     * Register a new user with the given username
     * @param username - username to register
     * @param userId - unique user ID
     * @return true if successfully registered, false if already taken
     */
    public boolean registerUsername(String username, long userId) {
        if (usernameToUserId.containsKey(username)) {
            return false;
        }
        usernameToUserId.put(username, userId);
        return true;
    }

    /**
     * Suggest similar available usernames when original is taken
     */
    public List<String> suggestAlternatives(String username) {
        List<String> suggestions = new ArrayList<>();

        // Strategy 1: Add numbers (john_doe1, john_doe2, john_doe123)
        for (int i = 1; i <= 99; i++) {
            String suggestion = username + i;
            if (!usernameToUserId.containsKey(suggestion)) {
                suggestions.add(suggestion);
                if (suggestions.size() >= 3) break;
            }
        }

        // Strategy 2: Replace _ with . (john.doe)
        if (username.contains("_")) {
            String dotVersion = username.replace("_", ".");
            if (!usernameToUserId.containsKey(dotVersion)) {
                suggestions.add(dotVersion);
            }
        }

        // Strategy 3: Add prefix (x_john_doe, the_john_doe)
        String[] prefixes = {"x_", "the_", "mr_"};
        for (String prefix : prefixes) {
            String suggestion = prefix + username;
            if (!usernameToUserId.containsKey(suggestion)) {
                suggestions.add(suggestion);
                if (suggestions.size() >= 3) break;
            }
        }

        return suggestions;
    }

    /**
     * Get the most attempted username and its frequency
     */
    public String getMostAttempted() {
        if (attemptFrequency.isEmpty()) {
            return "No attempts yet";
        }

        String mostAttempted = "";
        int maxAttempts = 0;

        for (Map.Entry<String, Integer> entry : attemptFrequency.entrySet()) {
            if (entry.getValue() > maxAttempts) {
                maxAttempts = entry.getValue();
                mostAttempted = entry.getKey();
            }
        }

        return mostAttempted + " (" + maxAttempts + " attempts)";
    }

    // Demo usage matching sample input/output
    public static void main(String[] args) {
        UsernameAvailabilityChecker checker = new UsernameAvailabilityChecker();

        // Pre-populate some taken usernames
        checker.registerUsername("john_doe", 12345);
        checker.registerUsername("admin", 1);

        // Test cases
        System.out.println("checkAvailability(\"john_doe\") → " +
                checker.checkAvailability("john_doe")); // false

        System.out.println("checkAvailability(\"jane_smith\") → " +
                checker.checkAvailability("jane_smith")); // true

        System.out.println("suggestAlternatives(\"john_doe\") → " +
                checker.suggestAlternatives("john_doe"));

        // Simulate many attempts on "admin"
        for (int i = 0; i < 10543; i++) {
            checker.checkAvailability("admin");
        }

        System.out.println("getMostAttempted() → " +
                checker.getMostAttempted()); // admin (10543 attempts)
    }
}

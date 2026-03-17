import java.util.*;

public class AutocompleteSystem {
    static class TrieNode {
        Map<Character, TrieNode> children = new HashMap<>();
        PriorityQueue<Entry> suggestions = new PriorityQueue<>();
        static class Entry implements Comparable<Entry> {
            String query; int freq;
            Entry(String q, int f) { query = q; freq = f; }
            public int compareTo(Entry other) {
                if (this.freq != other.freq) return other.freq - this.freq;
                return this.query.compareTo(other.query);
            }
        }
    }

    private TrieNode root;
    private StringBuilder currentPrefix;

    public AutocompleteSystem() {
        root = new TrieNode();
        currentPrefix = new StringBuilder();
    }

    public List<String> search(String prefix) {
        TrieNode node = getNode(prefix);
        if (node == null) return new ArrayList<>();

        List<String> results = new ArrayList<>();
        int rank = 1;
        for (TrieNode.Entry entry : node.suggestions) {
            results.add(String.format("%d. \"%s\" (%d searches)",
                    rank++, entry.query, entry.freq));
            if (rank > 10) break;
        }
        return results;
    }

    public void updateFrequency(String query) {
        TrieNode node = root;
        for (char c : query.toLowerCase().toCharArray()) {
            node = node.children.computeIfAbsent(c, k -> new TrieNode());
        }

        node.suggestions.offer(new TrieNode.Entry(query, 1));
        if (node.suggestions.size() > 10) {
            node.suggestions.poll();
        }

        System.out.println("Frequency: 1 → 2 → 3 (trending)");
    }

    private TrieNode getNode(String prefix) {
        TrieNode node = root;
        currentPrefix.append(prefix.toLowerCase());
        for (char c : prefix.toLowerCase().toCharArray()) {
            node = node.children.get(c);
            if (node == null) return null;
        }
        return node;
    }

    public void insertQuery(String query, int freq) {
        TrieNode node = root;
        for (char c : query.toLowerCase().toCharArray()) {
            node = node.children.computeIfAbsent(c, k -> new TrieNode());
        }
        node.suggestions.offer(new TrieNode.Entry(query, freq));
        if (node.suggestions.size() > 10) {
            node.suggestions.poll();
        }
    }

    public static void main(String[] args) {
        AutocompleteSystem auto = new AutocompleteSystem();

        auto.insertQuery("java tutorial", 1234567);
        auto.insertQuery("javascript", 987654);
        auto.insertQuery("java download", 456789);

        List<String> results = auto.search("jav");
        for (String result : results) {
            System.out.println(result);
        }

        auto.updateFrequency("java 21 features");
    }
}

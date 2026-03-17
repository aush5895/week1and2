import java.util.*;
import java.util.stream.Collectors;

public class PlagiarismDetector {
    // n-gram -> Set of document IDs that contain it
    private HashMap<String, Set<Integer>> ngramToDocuments;
    private List<String> documentTitles;

    // Config: use 5-grams for good accuracy/performance balance
    private static final int N_GRAM_SIZE = 5;

    public PlagiarismDetector() {
        this.ngramToDocuments = new HashMap<>();
        this.documentTitles = new ArrayList<>();
    }

    /**
     * Pre-process and index a document into the plagiarism database
     */
    public void indexDocument(String docId, String content) {
        documentTitles.add(docId);

        // Extract all n-grams from document
        List<String> ngrams = extractNGrams(content);
        System.out.println("→ Extracted " + ngrams.size() + " n-grams");

        // Store each n-gram → document mapping
        for (String ngram : ngrams) {
            ngramToDocuments.computeIfAbsent(ngram, k -> new HashSet<>()).add(docId.hashCode());
        }
    }

    /**
     * Analyze new document against database - O(n) time where n=ngrams in new doc
     */
    public List<SimilarityResult> analyzeDocument(String docId, String content) {
        List<String> queryNgrams = extractNGrams(content);
        System.out.println("→ Extracted " + queryNgrams.size() + " n-grams");

        // Count matches per existing document
        HashMap<Integer, Integer> matchesPerDoc = new HashMap<>();
        for (String ngram : queryNgrams) {
            Set<Integer> docsWithNgram = ngramToDocuments.getOrDefault(ngram, Collections.emptySet());
            for (Integer docHash : docsWithNgram) {
                matchesPerDoc.put(docHash, matchesPerDoc.getOrDefault(docHash, 0) + 1);
            }
        }

        // Convert to similarity scores and sort by highest match
        List<SimilarityResult> results = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : matchesPerDoc.entrySet()) {
            double similarity = (double) entry.getValue() / queryNgrams.size() * 100;
            results.add(new SimilarityResult(entry.getKey(), entry.getValue(), similarity));
        }

        results.sort((a, b) -> Double.compare(b.similarity, a.similarity));
        return results;
    }

    /**
     * Extract overlapping n-grams from text (handles punctuation, case insensitive)
     */
    private List<String> extractNGrams(String text) {
        // Normalize: lowercase, remove punctuation, split words
        String normalized = text.toLowerCase()
                .replaceAll("[^a-zA-Z0-9\\s]", " ")
                .trim();
        String[] words = normalized.split("\\s+");

        List<String> ngrams = new ArrayList<>();
        for (int i = 0; i <= words.length - N_GRAM_SIZE; i++) {
            String ngram = String.join(" ", Arrays.copyOfRange(words, i, i + N_GRAM_SIZE));
            ngrams.add(ngram);
        }
        return ngrams;
    }

    // Result class matching sample output format
    public static class SimilarityResult {
        String docId;
        int matchingNgrams;
        double similarity;

        SimilarityResult(int docHash, int matches, double similarity) {
            this.docId = "essay_" + Math.abs(docHash % 1000);
            this.matchingNgrams = matches;
            this.similarity = similarity;
        }

        @Override
        public String toString() {
            String status = similarity > 50 ? "PLAGIARISM DETECTED" :
                    similarity > 15 ? "suspicious" : "normal";
            return String.format("→ Found %d matching n-grams with \"%s\"\n→ Similarity: %.1f%% (%s)",
                    matchingNgrams, docId, similarity, status);
        }
    }

    // Demo matching exact sample input/output
    public static void main(String[] args) {
        PlagiarismDetector detector = new PlagiarismDetector();

        // Index existing documents
        detector.indexDocument("essay_089.txt",
                "The quick brown fox jumps over the lazy dog repeatedly throughout this academic paper.");
        detector.indexDocument("essay_092.txt",
                "This essay discusses the quick brown fox jumps over the lazy dog phenomenon extensively.");

        // Analyze suspicious new submission
        String newEssay = """
            The quick brown fox jumps over the lazy dog phenomenon is well documented. 
            This essay discusses the quick brown fox jumps over the lazy dog extensively 
            throughout this academic paper with numerous examples of the quick brown fox.
            """;

        List<SimilarityResult> results = detector.analyzeDocument("essay_123.txt", newEssay);

        // Print top matches matching sample output
        for (SimilarityResult result : results) {
            System.out.print(result);
        }
    }
}

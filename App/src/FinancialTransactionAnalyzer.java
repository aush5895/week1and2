import java.util.*;
import java.util.stream.Collectors;

public class FinancialTransactionAnalyzer {
    static class Transaction {
        int id;
        int amount;
        String merchant;
        String time;
        String account;

        Transaction(int id, int amount, String merchant, String time, String account) {
            this.id = id;
            this.amount = amount;
            this.merchant = merchant;
            this.time = time;
            this.account = account;
        }
    }

    private List<Transaction> transactions;

    public FinancialTransactionAnalyzer() {
        transactions = new ArrayList<>();
    }

    public List<int[]> findTwoSum(int target) {
        Map<Integer, Integer> complementMap = new HashMap<>();
        List<int[]> pairs = new ArrayList<>();

        for (Transaction tx : transactions) {
            int complement = target - tx.amount;
            if (complementMap.containsKey(complement)) {
                pairs.add(new int[]{complementMap.get(complement), tx.id});
            }
            complementMap.put(tx.amount, tx.id);
        }
        return pairs;
    }

    public List<Map<String, Object>> detectDuplicates() {
        Map<String, List<Transaction>> duplicateGroups = new HashMap<>();

        for (Transaction tx : transactions) {
            String key = tx.amount + "|" + tx.merchant;
            duplicateGroups.computeIfAbsent(key, k -> new ArrayList<>()).add(tx);
        }

        List<Map<String, Object>> duplicates = new ArrayList<>();
        for (Map.Entry<String, List<Transaction>> entry : duplicateGroups.entrySet()) {
            List<Transaction> group = entry.getValue();
            if (group.size() > 1) {
                Set<String> accounts = group.stream()
                        .map(tx -> tx.account)
                        .collect(Collectors.toSet());
                if (accounts.size() > 1) {
                    Map<String, Object> dup = new HashMap<>();
                    dup.put("amount", group.get(0).amount);
                    dup.put("merchant", group.get(0).merchant);
                    dup.put("accounts", accounts);
                    duplicates.add(dup);
                }
            }
        }
        return duplicates;
    }

    public List<List<Integer>> findKSum(int k, int target) {
        List<List<Integer>> result = new ArrayList<>();
        findKSumHelper(0, k, target, new ArrayList<>(), result);
        return result;
    }

    private void findKSumHelper(int start, int k, int target, List<Integer> current, List<List<Integer>> result) {
        if (k == 2) {
            Map<Integer, Integer> complementMap = new HashMap<>();
            for (int i = start; i < transactions.size(); i++) {
                Transaction tx = transactions.get(i);
                int complement = target - tx.amount;
                if (complementMap.containsKey(complement)) {
                    List<Integer> pair = new ArrayList<>();
                    pair.add(complementMap.get(complement));
                    pair.add(tx.id);
                    result.add(pair);
                }
                complementMap.put(tx.amount, tx.id);
            }
            return;
        }

        for (int i = start; i < transactions.size() - k + 1; i++) {
            Transaction tx = transactions.get(i);
            current.add(tx.id);
            findKSumHelper(i + 1, k - 1, target - tx.amount, current, result);
            current.remove(current.size() - 1);
        }
    }

    public void addTransaction(Transaction tx) {
        transactions.add(tx);
    }

    public static void main(String[] args) {
        FinancialTransactionAnalyzer analyzer = new FinancialTransactionAnalyzer();

        analyzer.addTransaction(new Transaction(1, 500, "Store A", "10:00", "acc1"));
        analyzer.addTransaction(new Transaction(2, 300, "Store B", "10:15", "acc1"));
        analyzer.addTransaction(new Transaction(3, 200, "Store C", "10:30", "acc2"));

        System.out.println("findTwoSum(500) → " + analyzer.findTwoSum(500));
        System.out.println("detectDuplicates() → " + analyzer.detectDuplicates());
        System.out.println("findKSum(3, 1000) → " + analyzer.findKSum(3, 1000));
    }
}

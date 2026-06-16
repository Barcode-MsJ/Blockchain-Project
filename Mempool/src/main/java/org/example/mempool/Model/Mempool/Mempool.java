package org.example.mempool.Model.Mempool;

import java.util.*;

public class Mempool {
    private DAG dag;
    private FeeRateTree ancestorFeeTree;
    private FeeRateTree descendantFeeTree;
    private Map<String, Transaction> transactions;
    private Map<String, Double> ancestorFeeRateCache;
    private Map<String, Double> descendantFeeRateCache;
    private int maxSizeBytes;
    private int currentSizeBytes;


    public Mempool() {
        this(10 * 1024 * 1024);
    }

    public Mempool(int maxSizeBytes) {
        this.dag = new DAG();
        this.ancestorFeeTree = new FeeRateTree();
        this.descendantFeeTree = new FeeRateTree();
        this.transactions = new HashMap<>();
        this.ancestorFeeRateCache = new HashMap<>();
        this.descendantFeeRateCache = new HashMap<>();
        this.maxSizeBytes = maxSizeBytes;
        this.currentSizeBytes = 0;
    }


    public boolean addTransaction(Transaction tx) {
        String txid = tx.getTxid();

        if (transactions.containsKey(txid)) {
            System.err.println("Transaction already exists: " + txid);
            return false;
        }

        if (currentSizeBytes + tx.getSize() > maxSizeBytes) {
            if (!makeSpace(tx.getSize())) {
                System.err.println("Mempool is full, cannot make space for transaction: " + txid);
                return false;
            }
        }

        dag.addVertex(txid);

        boolean hasValidParents = false;
        for (TxInput input : tx.getInputs()) {
            String parentTxId = input.getPrevTxId();
            if (transactions.containsKey(parentTxId)) {
                hasValidParents = true;
                if (dag.addEdge(parentTxId, txid)) {
                    tx.addParent(parentTxId);
                    transactions.get(parentTxId).addChild(txid);

                    updateFeeRateForTransaction(parentTxId);
                }
            }
        }

        transactions.put(txid, tx);
        currentSizeBytes += tx.getSize();

        updateFeeRateForTransaction(txid);

        if (dag.hasCycle()) {
            System.err.println("Adding transaction creates a cycle, rolling back: " + txid);
            removeTransaction(txid);
            return false;
        }

        return true;
    }

    public boolean removeTransaction(String txid) {
        if (!transactions.containsKey(txid)) {
            return false;
        }

        Transaction tx = transactions.get(txid);

        Set<String> toRemove = new HashSet<>();
        collectDependentTransactions(txid, toRemove);
        toRemove.add(txid);

        for (String txidToRemove : toRemove) {
            removeTransactionInternal(txidToRemove);
        }

        return true;
    }

    private void removeTransactionInternal(String txid) {
        Transaction tx = transactions.get(txid);
        if (tx == null) return;

        Double ancestorRate = ancestorFeeRateCache.get(txid);
        Double descendantRate = descendantFeeRateCache.get(txid);

        if (ancestorRate != null) {
            ancestorFeeTree.remove(txid, ancestorRate);
            ancestorFeeRateCache.remove(txid);
        }

        if (descendantRate != null) {
            descendantFeeTree.remove(txid, descendantRate);
            descendantFeeRateCache.remove(txid);
        }

        dag.removeVertex(txid);

        for (String parentId : tx.getParentTxIds()) {
            Transaction parent = transactions.get(parentId);
            if (parent != null) {
                parent.removeChild(txid);
            }
        }

        for (String childId : tx.getChildTxIds()) {
            Transaction child = transactions.get(childId);
            if (child != null) {
                child.removeParent(txid);
            }
        }

        transactions.remove(txid);
        currentSizeBytes -= tx.getSize();

        for (String parentId : tx.getParentTxIds()) {
            updateFeeRateForTransaction(parentId);
        }

        for (String childId : tx.getChildTxIds()) {
            updateFeeRateForTransaction(childId);
        }
    }

    private void collectDependentTransactions(String txid, Set<String> collected) {
        for (String childId : transactions.get(txid).getChildTxIds()) {
            if (!collected.contains(childId)) {
                collected.add(childId);
                collectDependentTransactions(childId, collected);
            }
        }
    }


    public List<Transaction> selectTransactionsForBlock(int maxBlockSize) {
        List<Transaction> selected = new ArrayList<>();
        Set<String> included = new HashSet<>();
        int currentBlockSize = 0;

        List<Map.Entry<FeeRateTree.FeeRateKey, String>> sortedEntries =
                ancestorFeeTree.getEntriesSortedDesc();

        for (Map.Entry<FeeRateTree.FeeRateKey, String> entry : sortedEntries) {
            String txid = entry.getValue();

            if (included.contains(txid)) {
                continue;
            }

            Set<String> packageTxIds = getTransactionPackage(txid);

            int packageSize = calculatePackageSize(packageTxIds);
            if (currentBlockSize + packageSize > maxBlockSize) {
                continue;
            }

            List<String> topologicalOrder = dag.topologicalSort();
            for (String packageTxId : topologicalOrder) {
                if (packageTxIds.contains(packageTxId) && !included.contains(packageTxId)) {
                    Transaction tx = transactions.get(packageTxId);
                    selected.add(tx);
                    included.add(packageTxId);
                    currentBlockSize += tx.getSize();
                }
            }

            if (currentBlockSize >= maxBlockSize) {
                break;
            }
        }

        return selected;
    }

    private Set<String> getTransactionPackage(String txid) {
        Set<String> packageTxIds = new HashSet<>();

        packageTxIds.addAll(dag.getAncestors(txid));

        packageTxIds.add(txid);

        Queue<String> toProcess = new LinkedList<>();
        toProcess.add(txid);

        while (!toProcess.isEmpty()) {
            String current = toProcess.poll();

            for (String childId : dag.getChildren(current)) {
                Set<String> parents = new HashSet<>(dag.getParents(childId));
                if (packageTxIds.containsAll(parents)) {
                    packageTxIds.add(childId);
                    toProcess.add(childId);
                }
            }
        }

        return packageTxIds;
    }

    private int calculatePackageSize(Set<String> txids) {
        int totalSize = 0;
        for (String txid : txids) {
            Transaction tx = transactions.get(txid);
            if (tx != null) {
                totalSize += tx.getSize();
            }
        }
        return totalSize;
    }


    public List<Transaction> evictTransactions(int count) {
        List<Transaction> evicted = new ArrayList<>();

        for (int i = 0; i < count && !descendantFeeTree.isEmpty(); i++) {
            Map.Entry<FeeRateTree.FeeRateKey, String> entry = descendantFeeTree.pollMinEntry();
            if (entry == null) break;

            String txidToEvict = entry.getValue();
            Transaction tx = transactions.get(txidToEvict);

            if (removeTransaction(txidToEvict)) {
                evicted.add(tx);
            }
        }

        return evicted;
    }

    private boolean makeSpace(int requiredSize) {
        int freedSpace = 0;

        while (freedSpace < requiredSize && !descendantFeeTree.isEmpty()) {
            Map.Entry<FeeRateTree.FeeRateKey, String> entry = descendantFeeTree.pollMinEntry();
            if (entry == null) break;

            String txidToRemove = entry.getValue();
            Transaction tx = transactions.get(txidToRemove);

            if (removeTransaction(txidToRemove)) {
                freedSpace += tx.getSize();
            }
        }

        return freedSpace >= requiredSize;
    }


    private void updateFeeRateForTransaction(String txid) {
        if (!transactions.containsKey(txid)) return;

        double ancestorFeeRate = calculateAncestorFeeRate(txid);
        Double oldAncestorRate = ancestorFeeRateCache.get(txid);

        if (oldAncestorRate != null) {
            ancestorFeeTree.remove(txid, oldAncestorRate);
        }
        ancestorFeeTree.insert(txid, ancestorFeeRate);
        ancestorFeeRateCache.put(txid, ancestorFeeRate);

        double descendantFeeRate = calculateDescendantFeeRate(txid);
        Double oldDescendantRate = descendantFeeRateCache.get(txid);

        if (oldDescendantRate != null) {
            descendantFeeTree.remove(txid, oldDescendantRate);
        }
        descendantFeeTree.insert(txid, descendantFeeRate);
        descendantFeeRateCache.put(txid, descendantFeeRate);
    }

    private double calculateAncestorFeeRate(String txid) {
        Set<String> ancestors = dag.getAncestors(txid);
        ancestors.add(txid);

        double totalFee = 0;
        int totalSize = 0;

        for (String ancestorId : ancestors) {
            Transaction tx = transactions.get(ancestorId);
            if (tx != null) {
                totalFee += tx.getFee();
                totalSize += tx.getSize();
            }
        }

        return totalSize > 0 ? totalFee / totalSize : 0.0;
    }

    private double calculateDescendantFeeRate(String txid) {
        Set<String> descendants = dag.getDescendants(txid);
        descendants.add(txid);

        double totalFee = 0;
        int totalSize = 0;

        for (String descendantId : descendants) {
            Transaction tx = transactions.get(descendantId);
            if (tx != null) {
                totalFee += tx.getFee();
                totalSize += tx.getSize();
            }
        }

        return totalSize > 0 ? totalFee / totalSize : 0.0;
    }


    public DAG getDag() { return dag; }
    public Map<String, Transaction> getTransactions() { return new HashMap<>(transactions); }
    public Transaction getTransaction(String txid) { return transactions.get(txid); }
    public int getTransactionCount() { return transactions.size(); }
    public int getCurrentSizeBytes() { return currentSizeBytes; }
    public int getMaxSizeBytes() { return maxSizeBytes; }

    public double getAncestorFeeRate(String txid) {
        return ancestorFeeRateCache.getOrDefault(txid, 0.0);
    }

    public double getDescendantFeeRate(String txid) {
        return descendantFeeRateCache.getOrDefault(txid, 0.0);
    }

    public List<Transaction> getTopologicalOrder() {
        List<Transaction> result = new ArrayList<>();
        for (String txid : dag.topologicalSort()) {
            Transaction tx = transactions.get(txid);
            if (tx != null) {
                result.add(tx);
            }
        }
        return result;
    }

    public FeeRateTree getAncestorFeeTree() { return ancestorFeeTree; }
    public FeeRateTree getDescendantFeeTree() { return descendantFeeTree; }


    public void clear() {
        dag = new DAG();
        ancestorFeeTree.clear();
        descendantFeeTree.clear();
        transactions.clear();
        ancestorFeeRateCache.clear();
        descendantFeeRateCache.clear();
        currentSizeBytes = 0;
    }

    public boolean contains(String txid) {
        return transactions.containsKey(txid);
    }

    public Set<String> getOrphanTransactions() {
        Set<String> orphans = new HashSet<>();
        for (Map.Entry<String, Transaction> entry : transactions.entrySet()) {
            if (entry.getValue().isOrphan()) {
                orphans.add(entry.getKey());
            }
        }
        return orphans;
    }

    public void printMempoolStatus() {
        System.out.println("=== Mempool Status ===");
        System.out.println("Transaction count: " + transactions.size());
        System.out.println("Current size: " + currentSizeBytes + " bytes");
        System.out.println("Max size: " + maxSizeBytes + " bytes");
        System.out.println("Ancestor fee rate range: [" +
                ancestorFeeTree.getMinFeeRate() + ", " + ancestorFeeTree.getMaxFeeRate() + "]");
        System.out.println("Descendant fee rate range: [" +
                descendantFeeTree.getMinFeeRate() + ", " + descendantFeeTree.getMaxFeeRate() + "]");
        System.out.println("DAG vertex count: " + dag.getVertexCount());
        System.out.println("=====================");
    }

    @Override
    public String toString() {
        return String.format("Mempool{txs=%d, size=%d/%d bytes}",
                transactions.size(), currentSizeBytes, maxSizeBytes);
    }
}
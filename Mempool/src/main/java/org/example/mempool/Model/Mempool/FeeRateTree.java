package org.example.mempool.Model.Mempool;

import java.util.*;

public class FeeRateTree {
    private TreeMap<FeeRateKey, String> treeMap;

    public FeeRateTree() {
        this.treeMap = new TreeMap<>();
    }

    public static class FeeRateKey implements Comparable<FeeRateKey> {
        private double feeRate;
        private String txid;

        public FeeRateKey(double feeRate, String txid) {
            this.feeRate = feeRate;
            this.txid = txid;
        }

        @Override
        public int compareTo(FeeRateKey other) {
            int rateCompare = Double.compare(this.feeRate, other.feeRate);
            if (rateCompare != 0) {
                return rateCompare;
            }
            return this.txid.compareTo(other.txid);
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof FeeRateKey)) return false;
            FeeRateKey other = (FeeRateKey) obj;
            return Double.compare(feeRate, other.feeRate) == 0 &&
                    txid.equals(other.txid);
        }

        @Override
        public int hashCode() {
            return Objects.hash(feeRate, txid);
        }

        public double getFeeRate() { return feeRate; }
        public String getTxid() { return txid; }

        @Override
        public String toString() {
            return String.format("(%.4f, %s)", feeRate, txid.substring(0, 8));
        }
    }


    public void insert(String txid, double feeRate) {
        treeMap.put(new FeeRateKey(feeRate, txid), txid);
    }

    public boolean remove(String txid, double feeRate) {
        return treeMap.remove(new FeeRateKey(feeRate, txid)) != null;
    }

    public boolean removeByTxid(String txid) {
        Iterator<Map.Entry<FeeRateKey, String>> iterator = treeMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<FeeRateKey, String> entry = iterator.next();
            if (entry.getValue().equals(txid)) {
                iterator.remove();
                return true;
            }
        }
        return false;
    }

    public boolean contains(String txid) {
        for (String value : treeMap.values()) {
            if (value.equals(txid)) {
                return true;
            }
        }
        return false;
    }


    public Map.Entry<FeeRateKey, String> getMinEntry() {
        return treeMap.firstEntry();
    }

    public Map.Entry<FeeRateKey, String> getMaxEntry() {
        return treeMap.lastEntry();
    }

    public String getMinTxid() {
        Map.Entry<FeeRateKey, String> entry = treeMap.firstEntry();
        return entry != null ? entry.getValue() : null;
    }

    public String getMaxTxid() {
        Map.Entry<FeeRateKey, String> entry = treeMap.lastEntry();
        return entry != null ? entry.getValue() : null;
    }

    public double getMinFeeRate() {
        Map.Entry<FeeRateKey, String> entry = treeMap.firstEntry();
        return entry != null ? entry.getKey().getFeeRate() : 0.0;
    }

    public double getMaxFeeRate() {
        Map.Entry<FeeRateKey, String> entry = treeMap.lastEntry();
        return entry != null ? entry.getKey().getFeeRate() : 0.0;
    }


    public Map.Entry<FeeRateKey, String> pollMinEntry() {
        return treeMap.pollFirstEntry();
    }

    public Map.Entry<FeeRateKey, String> pollMaxEntry() {
        return treeMap.pollLastEntry();
    }

    public String pollMinTxid() {
        Map.Entry<FeeRateKey, String> entry = treeMap.pollFirstEntry();
        return entry != null ? entry.getValue() : null;
    }

    public String pollMaxTxid() {
        Map.Entry<FeeRateKey, String> entry = treeMap.pollLastEntry();
        return entry != null ? entry.getValue() : null;
    }


    public int size() {
        return treeMap.size();
    }

    public boolean isEmpty() {
        return treeMap.isEmpty();
    }

    public void clear() {
        treeMap.clear();
    }

    public List<String> getAllTxids() {
        return new ArrayList<>(treeMap.values());
    }

    public List<Map.Entry<FeeRateKey, String>> getAllEntries() {
        return new ArrayList<>(treeMap.entrySet());
    }

    public List<Map.Entry<FeeRateKey, String>> getEntriesSortedDesc() {
        List<Map.Entry<FeeRateKey, String>> entries = new ArrayList<>(treeMap.entrySet());
        entries.sort((a, b) -> Double.compare(b.getKey().getFeeRate(), a.getKey().getFeeRate()));
        return entries;
    }

    public Map.Entry<FeeRateKey, String> findEntryByTxid(String txid) {
        for (Map.Entry<FeeRateKey, String> entry : treeMap.entrySet()) {
            if (entry.getValue().equals(txid)) {
                return entry;
            }
        }
        return null;
    }

    public Double getFeeRate(String txid) {
        Map.Entry<FeeRateKey, String> entry = findEntryByTxid(txid);
        return entry != null ? entry.getKey().getFeeRate() : null;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("FeeRateTree [");
        for (Map.Entry<FeeRateKey, String> entry : treeMap.entrySet()) {
            sb.append(entry.getKey()).append(" -> ").append(entry.getValue().substring(0, 8)).append(", ");
        }
        if (!treeMap.isEmpty()) {
            sb.setLength(sb.length() - 2);
        }
        sb.append("]");
        return sb.toString();
    }
}
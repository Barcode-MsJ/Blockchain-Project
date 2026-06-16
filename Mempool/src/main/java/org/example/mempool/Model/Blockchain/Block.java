package org.example.mempool.Model.Blockchain;

import org.example.mempool.Model.Mempool.Transaction;

import java.util.ArrayList;
import java.util.List;

public class Block {
    private BlockHeader header;
    private List<Transaction> transactions;
    private String hash;
    private int blockSize;

    public Block() {
        this.header = new BlockHeader();
        this.transactions = new ArrayList<>();
        this.blockSize = 0;
    }

    public Block(String prevBlockHash, List<Transaction> transactions, int difficulty) {
        this.header = new BlockHeader(prevBlockHash, "", difficulty);
        this.transactions = transactions != null ? new ArrayList<>(transactions) : new ArrayList<>();
        calculateMerkleRoot();
        calculateBlockSize();
    }

    private void calculateMerkleRoot() {
        List<String> txHashes = new ArrayList<>();
        for (Transaction tx : transactions) {
            txHashes.add(tx.getTxid());
        }
        this.header.setMerkleRoot(MerkleTree.calculateMerkleRoot(txHashes));
    }

    private void calculateBlockSize() {
        this.blockSize = 80;
        for (Transaction tx : transactions) {
            this.blockSize += tx.getSize();
        }
    }

    public String calculateHash() {
        this.hash = header.calculateHash();
        return this.hash;
    }

    public boolean isValidHash() {
        if (hash == null) {
            calculateHash();
        }
        String target = "0".repeat(header.getDifficulty());
        return hash.startsWith(target);
    }

    public void mineBlock() {
        System.out.println("Mining block with difficulty: " + header.getDifficulty());

        long startTime = System.currentTimeMillis();
        int attempts = 0;

        while (!isValidHash()) {
            header.setNonce(header.getNonce() + 1);
            calculateHash();
            attempts++;

            if (attempts % 10000 == 0) {
                System.out.printf("Attempts: %d, Current hash: %s%n",
                        attempts, hash.substring(0, 16));
            }
        }

        long endTime = System.currentTimeMillis();
        System.out.printf("Block mined! Hash: %s%n", hash);
        System.out.printf("Time taken: %d ms, Attempts: %d%n",
                (endTime - startTime), attempts);
    }

    public BlockHeader getHeader() { return header; }
    public void setHeader(BlockHeader header) {
        this.header = header;
        calculateHash();
    }

    public List<Transaction> getTransactions() { return new ArrayList<>(transactions); }
    public void setTransactions(List<Transaction> transactions) {
        this.transactions = new ArrayList<>(transactions);
        calculateMerkleRoot();
        calculateBlockSize();
        calculateHash();
    }

    public void addTransaction(Transaction tx) {
        transactions.add(tx);
        calculateMerkleRoot();
        calculateBlockSize();
        calculateHash();
    }

    public String getHash() {
        if (hash == null) calculateHash();
        return hash;
    }

    public int getBlockSize() { return blockSize; }
    public int getTransactionCount() { return transactions.size(); }

    public double getTotalFee() {
        return transactions.stream()
                .mapToDouble(Transaction::getFee)
                .sum();
    }

    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"header\": {\n");
        sb.append("    \"blockHash\": \"").append(getHash()).append("\",\n");
        sb.append("    \"prevBlockHash\": \"").append(header.getPrevBlockHash()).append("\",\n");
        sb.append("    \"difficulty\": ").append(header.getDifficulty()).append(",\n");
        sb.append("    \"nonce\": ").append(header.getNonce()).append("\n");
        sb.append("  },\n");
        sb.append("  \"transactions\": [\n");

        for (int i = 0; i < transactions.size(); i++) {
            sb.append("    { \"TxId\": \"").append(transactions.get(i).getTxid()).append("\" }");
            if (i < transactions.size() - 1) sb.append(",");
            sb.append("\n");
        }

        sb.append("  ]\n");
        sb.append("}");
        return sb.toString();
    }

    @Override
    public String toString() {
        return String.format(
                "Block{hash=%s, prevHash=%s, txs=%d, size=%d bytes}",
                hash != null ? hash.substring(0, 8) + "..." : "null",
                header.getPrevBlockHash() != null ?
                        header.getPrevBlockHash().substring(0, 8) + "..." : "null",
                transactions.size(),
                blockSize
        );
    }
}
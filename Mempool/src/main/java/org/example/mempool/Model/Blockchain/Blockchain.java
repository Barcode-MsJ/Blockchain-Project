package org.example.mempool.Model.Blockchain;

import org.example.mempool.Model.Mempool.Mempool;
import org.example.mempool.Model.Mempool.Transaction;

import java.util.ArrayList;
import java.util.List;

public class Blockchain {
    private List<Block> chain;
    private Mempool mempool;
    private int difficulty;
    private String lastBlockHash;

    public Blockchain() {
        this.chain = new ArrayList<>();
        this.mempool = new Mempool();
        this.difficulty = 5;
        this.lastBlockHash = "0".repeat(64);

        createGenesisBlock();
    }

    public Blockchain(int difficulty) {
        this();
        this.difficulty = difficulty;
    }

    private void createGenesisBlock() {
        Block genesisBlock = new Block("0".repeat(64), new ArrayList<>(), difficulty);
        genesisBlock.mineBlock();
        chain.add(genesisBlock);
        lastBlockHash = genesisBlock.getHash();

        System.out.println("Genesis block created: " + genesisBlock.getHash());
    }

    public Block addBlock(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            System.out.println("No transactions to mine");
            return null;
        }

        Block newBlock = new Block(lastBlockHash, transactions, difficulty);

        newBlock.mineBlock();

        if (!newBlock.isValidHash()) {
            System.err.println("Invalid block hash!");
            return null;
        }

        chain.add(newBlock);
        lastBlockHash = newBlock.getHash();

        for (Transaction tx : transactions) {
            mempool.removeTransaction(tx.getTxid());
        }

        System.out.println("New block added to blockchain: " + newBlock.getHash());
        return newBlock;
    }

    public Block mineBlockFromMempool() {
        List<Transaction> selectedTxs = mempool.selectTransactionsForBlock(10000);

        if (selectedTxs.isEmpty()) {
            System.out.println("No transactions in mempool to mine");
            return null;
        }

        System.out.println("Selected " + selectedTxs.size() + " transactions for mining");
        return addBlock(selectedTxs);
    }

    public boolean isValidChain() {
        for (int i = 1; i < chain.size(); i++) {
            Block currentBlock = chain.get(i);
            Block previousBlock = chain.get(i - 1);

            if (!currentBlock.isValidHash()) {
                System.err.println("Block " + i + " has invalid hash");
                return false;
            }

            if (!currentBlock.getHeader().getPrevBlockHash().equals(previousBlock.getHash())) {
                System.err.println("Block " + i + " has incorrect previous hash");
                return false;
            }

            List<String> txHashes = new ArrayList<>();
            for (Transaction tx : currentBlock.getTransactions()) {
                txHashes.add(tx.getTxid());
            }
            String calculatedMerkleRoot = MerkleTree.calculateMerkleRoot(txHashes);
            if (!currentBlock.getHeader().getMerkleRoot().equals(calculatedMerkleRoot)) {
                System.err.println("Block " + i + " has invalid merkle root");
                return false;
            }
        }

        return true;
    }

    public List<Block> getChain() { return new ArrayList<>(chain); }
    public Block getLastBlock() { return chain.isEmpty() ? null : chain.get(chain.size() - 1); }
    public int getBlockCount() { return chain.size(); }
    public int getHeight() { return chain.size() - 1; }

    public Mempool getMempool() { return mempool; }
    public void setMempool(Mempool mempool) { this.mempool = mempool; }

    public int getDifficulty() { return difficulty; }
    public void setDifficulty(int difficulty) {
        this.difficulty = difficulty;
        System.out.println("Difficulty set to: " + difficulty);
    }

    public String getLastBlockHash() { return lastBlockHash; }

    public Block getBlockByHash(String hash) {
        for (Block block : chain) {
            if (block.getHash().equals(hash)) {
                return block;
            }
        }
        return null;
    }

    public Block getBlockByHeight(int height) {
        if (height < 0 || height >= chain.size()) {
            return null;
        }
        return chain.get(height);
    }

    public double getTotalFees() {
        return chain.stream()
                .mapToDouble(Block::getTotalFee)
                .sum();
    }

    public void printBlockchainStatus() {
        System.out.println("=== Blockchain Status ===");
        System.out.println("Height: " + getHeight());
        System.out.println("Block count: " + getBlockCount());
        System.out.println("Difficulty: " + difficulty);
        System.out.println("Total fees: " + getTotalFees() + " BTC");
        System.out.println("Last block hash: " +
                (lastBlockHash != null ? lastBlockHash.substring(0, 16) + "..." : "null"));
        System.out.println("Chain valid: " + isValidChain());
        System.out.println("========================");
    }

    @Override
    public String toString() {
        return String.format(
                "Blockchain{height=%d, blocks=%d, difficulty=%d}",
                getHeight(), getBlockCount(), difficulty
        );
    }
}
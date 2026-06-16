package org.example.mempool.Model.miner;

import org.example.mempool.Model.Blockchain.*;
import org.example.mempool.Model.Mempool.*;
import org.example.mempool.Utils.*;

import java.util.List;
import java.util.ArrayList;

public class Miner {
    private Blockchain blockchain;
    private Mempool mempool;
    private MiningConfig config;
    private String minerAddress;
    private int blocksMined;
    private double totalReward;

    public Miner(Blockchain blockchain) {
        this.blockchain = blockchain;
        this.mempool = blockchain.getMempool();
        this.config = new MiningConfig();
        this.minerAddress = "02miner_" + HashUtil.sha256(System.currentTimeMillis() + "").substring(0, 40);
        this.blocksMined = 0;
        this.totalReward = 0.0;
    }

    public Miner(Blockchain blockchain, MiningConfig config) {
        this(blockchain);
        this.config = config;
    }

    public Block mineBlock() {
        System.out.println("=== Starting Mining Process ===");

        List<Transaction> selectedTransactions = selectTransactions();

        if (selectedTransactions.isEmpty()) {
            System.out.println("No transactions selected for mining");
            return null;
        }

        Transaction coinbaseTx = createCoinbaseTransaction(selectedTransactions);
        selectedTransactions.add(0, coinbaseTx);

        Block newBlock = new Block(
                blockchain.getLastBlockHash(),
                selectedTransactions,
                config.getDifficulty()
        );

        System.out.printf("Mining block with %d transactions (total size: %d bytes)%n",
                selectedTransactions.size(), newBlock.getBlockSize());

        MiningResult result = ProofOfWork.mineBlock(newBlock, config);

        if (result.isSuccess()) {
            blockchain.getChain().add(newBlock);
            blockchain.setDifficulty(config.getDifficulty());

            removeMinedTransactions(selectedTransactions);

            blocksMined++;
            totalReward += calculateBlockReward(selectedTransactions);

            System.out.println("=== Mining Completed Successfully ===");
            System.out.printf("Block mined: %s%n", newBlock.getHash().substring(0, 16));
            System.out.printf("Transactions: %d, Total fees: %.8f BTC%n",
                    selectedTransactions.size() - 1,
                    newBlock.getTotalFee()
            );
            System.out.printf("Mining time: %s, Hash rate: %s%n",
                    result.getFormattedTime(), result.getFormattedHashRate());
            System.out.println("=====================================");

            return newBlock;
        } else {
            System.err.println("Mining failed: " + result.getMessage());
            return null;
        }
    }

    private List<Transaction> selectTransactions() {
        List<Transaction> selected = new ArrayList<>();
        int currentSize = 0;

        List<Transaction> allTransactions = mempool.getTopologicalOrder();

        List<Transaction> filtered = new ArrayList<>();
        for (Transaction tx : allTransactions) {
            double ancestorFeeRate = mempool.getAncestorFeeRate(tx.getTxid());
            if (ancestorFeeRate >= config.getMinFeeRate()) {
                filtered.add(tx);
            }
        }

        for (Transaction tx : filtered) {
            if (!areDependenciesSatisfied(tx, selected)) {
                continue;
            }

            if (currentSize + tx.getSize() <= config.getBlockSizeLimit()) {
                selected.add(tx);
                currentSize += tx.getSize();
            } else {
                break;
            }
        }

        return selected;
    }

    private boolean areDependenciesSatisfied(Transaction tx, List<Transaction> selected) {
        for (String parentId : tx.getParentTxIds()) {
            boolean parentFound = false;
            for (Transaction selectedTx : selected) {
                if (selectedTx.getTxid().equals(parentId)) {
                    parentFound = true;
                    break;
                }
            }
            if (!parentFound) {
                return false;
            }
        }
        return true;
    }

    private Transaction createCoinbaseTransaction(List<Transaction> blockTransactions) {
        double blockReward = 6.25;
        double totalFees = blockTransactions.stream()
                .mapToDouble(Transaction::getFee)
                .sum();

        double reward = blockReward + totalFees;

        Transaction coinbase = new Transaction();
        coinbase.setTxid("coinbase_" + HashUtil.sha256(System.currentTimeMillis() + ""));

        coinbase.setInputs(new ArrayList<>());

        List<TxOutput> outputs = new ArrayList<>();
        outputs.add(new TxOutput(reward, minerAddress));
        coinbase.setOutputs(outputs);

        coinbase.calculateFee();
        coinbase.calculateSize();

        return coinbase;
    }

    private void removeMinedTransactions(List<Transaction> minedTransactions) {
        for (Transaction tx : minedTransactions) {
            if (tx.getTxid().startsWith("coinbase_")) {
                continue;
            }
            mempool.removeTransaction(tx.getTxid());
        }
    }

    private double calculateBlockReward(List<Transaction> blockTransactions) {
        double totalFees = blockTransactions.stream()
                .mapToDouble(Transaction::getFee)
                .sum();
        return 6.25 + totalFees;
    }

    public void setDifficulty(int difficulty) {
        if (difficulty < 1 || difficulty > 32) {
            System.err.println("Invalid difficulty. Must be between 1 and 32");
            return;
        }

        config.setDifficulty(difficulty);
        System.out.println("Mining difficulty set to: " + difficulty);
    }

    public void setMinFeeRate(double minFeeRate) {
        config.setMinFeeRate(minFeeRate);
        System.out.printf("Minimum fee rate set to: %.8f BTC/KB%n", minFeeRate);
    }

    public void simulateMining(int numBlocks) {
        System.out.printf("=== Simulating mining of %d blocks ===%n", numBlocks);

        for (int i = 0; i < numBlocks; i++) {
            System.out.printf("\nMining block %d/%d%n", i + 1, numBlocks);

            if (mempool.getTransactionCount() < 10) {
                addTestTransactions();
            }

            Block minedBlock = mineBlock();

            if (minedBlock == null) {
                System.err.println("Failed to mine block " + (i + 1));
                break;
            }

            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        System.out.println("\n=== Simulation Completed ===");
        printMinerStats();
    }

    private void addTestTransactions() {
        System.out.println("Adding test transactions to mempool...");

        for (int i = 0; i < 5; i++) {
            Transaction tx = new Transaction();
            tx.setTxid(HashUtil.sha256("test_tx_" + i + "_" + System.currentTimeMillis()));

            List<TxInput> inputs = new ArrayList<>();
            inputs.add(new TxInput(
                    "prev_" + i,
                    0,
                    "02test_pubkey_" + i,
                    "signature_" + i,
                    10.0 + i
            ));
            tx.setInputs(inputs);

            List<TxOutput> outputs = new ArrayList<>();
            outputs.add(new TxOutput(9.9 - (i * 0.1), "02test_output_" + i));
            tx.setOutputs(outputs);

            mempool.addTransaction(tx);
        }

        System.out.printf("Added %d test transactions to mempool%n", 5);
    }

    public void printMinerStats() {
        System.out.println("=== Miner Statistics ===");
        System.out.println("Miner address: " + minerAddress);
        System.out.println("Blocks mined: " + blocksMined);
        System.out.printf("Total reward: %.8f BTC%n", totalReward);
        System.out.println("Current difficulty: " + config.getDifficulty());
        System.out.println("Block size limit: " + config.getBlockSizeLimit() + " bytes");
        System.out.printf("Min fee rate: %.8f BTC/KB%n", config.getMinFeeRate());
        System.out.println("========================");
    }

    public Blockchain getBlockchain() { return blockchain; }
    public Mempool getMempool() { return mempool; }
    public MiningConfig getConfig() { return config; }
    public String getMinerAddress() { return minerAddress; }
    public int getBlocksMined() { return blocksMined; }
    public double getTotalReward() { return totalReward; }

    @Override
    public String toString() {
        return String.format(
                "Miner{address=%s, blocksMined=%d, totalReward=%.8f BTC}",
                minerAddress.substring(0, 16) + "...",
                blocksMined,
                totalReward
        );
    }
}
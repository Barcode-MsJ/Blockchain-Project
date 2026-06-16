package org.example.mempool.Model.Blockchain;

import org.example.mempool.Model.Mempool.Transaction;
import org.example.mempool.Model.Mempool.TxInput;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BlockValidator {

    public static boolean validateBlock(Block block, String expectedPrevHash) {
        if (!block.getHeader().getPrevBlockHash().equals(expectedPrevHash)) {
            System.err.println("Invalid previous block hash");
            return false;
        }

        String target = "0".repeat(block.getHeader().getDifficulty());
        if (!block.getHash().startsWith(target)) {
            System.err.println("Block hash does not meet difficulty requirement");
            return false;
        }

        List<String> txHashes = new ArrayList<>();
        for (Transaction tx : block.getTransactions()) {
            txHashes.add(tx.getTxid());
        }
        String calculatedMerkleRoot = MerkleTree.calculateMerkleRoot(txHashes);
        if (!block.getHeader().getMerkleRoot().equals(calculatedMerkleRoot)) {
            System.err.println("Invalid merkle root");
            return false;
        }

        Set<String> seenTxids = new HashSet<>();
        for (Transaction tx : block.getTransactions()) {
            if (seenTxids.contains(tx.getTxid())) {
                System.err.println("Duplicate transaction in block: " + tx.getTxid());
                return false;
            }
            seenTxids.add(tx.getTxid());
        }

        if (block.getBlockSize() > 10000) {
            System.err.println("Block size exceeds limit: " + block.getBlockSize());
            return false;
        }

        return true;
    }

    public static boolean validateBlockTransactions(List<Transaction> transactions) {
        Set<String> spentOutputs = new HashSet<>();

        for (Transaction tx : transactions) {
            for (TxInput input : tx.getInputs()) {
                String outputKey = input.getPrevTxId() + ":" + input.getPrevOutIndex();

                if (spentOutputs.contains(outputKey)) {
                    System.err.println("Double spending detected: " + outputKey);
                    return false;
                }
                spentOutputs.add(outputKey);
            }

            if (tx.getFee() < 0) {
                System.err.println("Transaction has negative fee: " + tx.getTxid());
                return false;
            }
        }

        return true;
    }
}
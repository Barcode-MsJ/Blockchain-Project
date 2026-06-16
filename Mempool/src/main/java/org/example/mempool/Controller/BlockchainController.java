package org.example.mempool.Controller;

import org.example.mempool.Model.Blockchain.Block;
import org.example.mempool.Model.Blockchain.Blockchain;
import org.example.mempool.Model.Mempool.Transaction;
import org.example.mempool.Model.miner.Miner;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;

public class BlockchainController {
    private Blockchain blockchain;
    private Miner miner;
    private MempoolController mempoolController;

    public BlockchainController(Blockchain blockchain) {
        this.blockchain = blockchain;
        this.miner = new Miner(blockchain);
        this.mempoolController = new MempoolController(blockchain.getMempool());
    }

    public JSONObject mineBlock() {
        try {
            Block minedBlock = miner.mineBlock();

            if (minedBlock == null) {
                return createErrorResponse("Failed to mine block (可能的原因: 无交易或PoW失败)");
            }

            return createBlockJson(minedBlock);

        } catch (Exception e) {
            return createErrorResponse("Mining error: " + e.getMessage());
        }
    }

    public JSONObject createBlockJson(Block block) {
        JSONObject response = new JSONObject();

        JSONObject header = new JSONObject();

        String blockHash = block.getHash();
        String formattedBlockHash = (blockHash.length() >= 8 ?
                blockHash.substring(0, 8).toUpperCase() : blockHash.toUpperCase()) + "...";
        header.put("blockHash", formattedBlockHash);

        String prevHash = block.getHeader().getPrevBlockHash();
        String formattedPrevHash;
        if (prevHash == null || prevHash.isEmpty() || prevHash.equals("0".repeat(64))) {
            formattedPrevHash = "0000...0000";
        } else {
            formattedPrevHash = (prevHash.length() >= 8 ?
                    prevHash.substring(0, 8) : prevHash) + "...";
        }
        header.put("prevBlockHash", formattedPrevHash);

        header.put("difficulty", block.getHeader().getDifficulty());
        header.put("nonce", block.getHeader().getNonce());

        response.put("header", header);

        JSONArray transactions = new JSONArray();
        List<Transaction> txList = block.getTransactions();

        for (Transaction tx : txList) {
            if (tx.getTxid() != null && !tx.getTxid().startsWith("coinbase_")) {
                JSONObject txJson = new JSONObject();
                txJson.put("TxId", tx.getTxid());
                transactions.put(txJson);
            }
        }

        response.put("transactions", transactions);

        return response;
    }

    public JSONObject setDifficulty(int difficulty) {
        try {
            if (difficulty < 1 || difficulty > 32) {
                return createErrorResponse("Difficulty must be between 1 and 32");
            }

            miner.setDifficulty(difficulty);
            blockchain.setDifficulty(difficulty);

            JSONObject response = new JSONObject();
            response.put("success", true);
            response.put("difficulty", difficulty);
            response.put("message", "Difficulty set to " + difficulty);

            return response;

        } catch (Exception e) {
            return createErrorResponse("Failed to set difficulty: " + e.getMessage());
        }
    }

    public JSONObject getBlockchainStatus() {
        try {
            JSONObject status = new JSONObject();
            status.put("height", blockchain.getHeight());
            status.put("blockCount", blockchain.getBlockCount());
            status.put("difficulty", blockchain.getDifficulty());
            status.put("totalFees", blockchain.getTotalFees());
            status.put("isValid", blockchain.isValidChain());
            status.put("lastBlockHash", blockchain.getLastBlockHash());

            JSONArray blocks = new JSONArray();
            for (int i = 0; i < blockchain.getBlockCount(); i++) {
                Block block = blockchain.getBlockByHeight(i);
                if (block != null) {
                    blocks.put(createBlockJson(block));
                }
            }
            status.put("blocks", blocks);

            JSONObject response = new JSONObject();
            response.put("success", true);
            response.put("status", status);

            return response;

        } catch (Exception e) {
            return createErrorResponse("Failed to get blockchain status: " + e.getMessage());
        }
    }


    public JSONObject getBlock(String blockHash) {
        try {
            Block block = blockchain.getBlockByHash(blockHash);

            if (block == null) {
                return createErrorResponse("Block not found: " + blockHash);
            }

            JSONObject response = new JSONObject();
            response.put("success", true);
            response.put("block", createBlockJson(block));

            return response;

        } catch (Exception e) {
            return createErrorResponse("Failed to get block: " + e.getMessage());
        }
    }

    public JSONObject validateBlockchain() {
        try {
            boolean isValid = blockchain.isValidChain();

            JSONObject response = new JSONObject();
            response.put("success", true);
            response.put("isValid", isValid);
            response.put("message", isValid ? "Blockchain is valid" : "Blockchain is invalid");

            return response;

        } catch (Exception e) {
            return createErrorResponse("Validation error: " + e.getMessage());
        }
    }

    private JSONObject createErrorResponse(String errorMessage) {
        JSONObject response = new JSONObject();
        response.put("success", false);
        response.put("error", errorMessage);
        return response;
    }

    public Blockchain getBlockchain() {
        return blockchain;
    }

    public Miner getMiner() {
        return miner;
    }

    public MempoolController getMempoolController() {
        return mempoolController;
    }
}
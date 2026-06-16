package org.example.mempool.Controller;

import org.example.mempool.Model.Mempool.Mempool;
import org.example.mempool.Model.Mempool.Transaction;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;

public class MempoolController {
    private Mempool mempool;
    private TransactionController txController;

    public MempoolController(Mempool mempool) {
        this.mempool = mempool;
        this.txController = new TransactionController();
    }

    public JSONObject addTransaction(JSONObject txJson) {
        try {
            if (!txController.validateTransactionFormat(txJson)) {
                return txController.createErrorResponse("Invalid transaction format");
            }

            Transaction transaction = txController.parseTransactionFromJson(txJson);

            boolean added = mempool.addTransaction(transaction);

            if (added) {
                return txController.createTransactionResponse(
                        transaction,
                        true,
                        "Transaction added to mempool"
                );
            } else {
                return txController.createErrorResponse(
                        "Failed to add transaction "
                );
            }

        } catch (IllegalArgumentException e) {
            return txController.createErrorResponse("Invalid transaction data: " + e.getMessage());
        } catch (Exception e) {
            return txController.createErrorResponse("Unexpected error: " + e.getMessage());
        }
    }

    public JSONObject evictMempool(int count) {
        try {
            if (count <= 0) {
                return txController.createErrorResponse("Count must be positive");
            }

            List<Transaction> evicted = mempool.evictTransactions(count);

            JSONObject response = new JSONObject();
            response.put("success", true);
            response.put("count", evicted.size());

            JSONArray txsArray = new JSONArray();
            for (Transaction tx : evicted) {
                JSONObject txJson = new JSONObject();
                txJson.put("txid", tx.getTxid());
                txJson.put("fee", tx.getFee());
                txJson.put("size", tx.getSize());
                txsArray.put(txJson);
            }
            response.put("txs", txsArray);

            return response;

        } catch (Exception e) {
            return txController.createErrorResponse("Eviction failed: " + e.getMessage());
        }
    }

    public JSONObject getMempoolStatus() {
        try {
            JSONObject status = new JSONObject();
            status.put("transactionCount", mempool.getTransactionCount());
            status.put("currentSize", mempool.getCurrentSizeBytes());
            status.put("maxSize", mempool.getMaxSizeBytes());
            status.put("orphanCount", mempool.getOrphanTransactions().size());

            JSONObject feeRates = new JSONObject();
            feeRates.put("minAncestorFeeRate", mempool.getAncestorFeeTree().getMinFeeRate());
            feeRates.put("maxAncestorFeeRate", mempool.getAncestorFeeTree().getMaxFeeRate());
            feeRates.put("minDescendantFeeRate", mempool.getDescendantFeeTree().getMinFeeRate());
            feeRates.put("maxDescendantFeeRate", mempool.getDescendantFeeTree().getMaxFeeRate());
            status.put("feeRates", feeRates);

            JSONArray transactions = new JSONArray();
            for (Transaction tx : mempool.getTopologicalOrder()) {
                JSONObject txJson = new JSONObject();
                txJson.put("txid", tx.getTxid());
                txJson.put("fee", tx.getFee());
                txJson.put("size", tx.getSize());
                txJson.put("ancestorFeeRate", mempool.getAncestorFeeRate(tx.getTxid()));
                txJson.put("descendantFeeRate", mempool.getDescendantFeeRate(tx.getTxid()));
                txJson.put("inputCount", tx.getInputs().size());
                txJson.put("outputCount", tx.getOutputs().size());
                transactions.put(txJson);
            }
            status.put("transactions", transactions);

            JSONObject response = new JSONObject();
            response.put("success", true);
            response.put("status", status);

            return response;

        } catch (Exception e) {
            return txController.createErrorResponse("Failed to get mempool status: " + e.getMessage());
        }
    }

    public JSONObject clearMempool() {
        try {
            mempool.clear();

            JSONObject response = new JSONObject();
            response.put("success", true);
            response.put("message", "Mempool cleared");

            return response;

        } catch (Exception e) {
            return txController.createErrorResponse("Failed to clear mempool: " + e.getMessage());
        }
    }

    public Mempool getMempool() {
        return mempool;
    }

    public TransactionController getTransactionController() {
        return txController;
    }
}
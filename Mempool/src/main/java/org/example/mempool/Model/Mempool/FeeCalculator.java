package org.example.mempool.Model.Mempool;

public class FeeCalculator {

    public static double calculateTransactionFee(Transaction tx) {
        double totalInput = tx.getInputs().stream()
                .mapToDouble(TxInput::getValue)
                .sum();
        double totalOutput = tx.getOutputs().stream()
                .mapToDouble(TxOutput::getValue)
                .sum();
        return totalInput - totalOutput;
    }

    public static double calculateAncestorFee(Mempool mempool, String txid) {
        if (!mempool.getTransactions().containsKey(txid)) {
            return 0.0;
        }

        double totalFee = mempool.getTransaction(txid).getFee();
        for (String ancestorId : mempool.getDag().getAncestors(txid)) {
            Transaction ancestor = mempool.getTransaction(ancestorId);
            if (ancestor != null) {
                totalFee += ancestor.getFee();
            }
        }
        return totalFee;
    }

    public static double calculateDescendantFee(Mempool mempool, String txid) {
        if (!mempool.getTransactions().containsKey(txid)) {
            return 0.0;
        }

        double totalFee = mempool.getTransaction(txid).getFee();
        for (String descendantId : mempool.getDag().getDescendants(txid)) {
            Transaction descendant = mempool.getTransaction(descendantId);
            if (descendant != null) {
                totalFee += descendant.getFee();
            }
        }
        return totalFee;
    }

    public static int calculateAncestorSize(Mempool mempool, String txid) {
        if (!mempool.getTransactions().containsKey(txid)) {
            return 0;
        }

        int totalSize = mempool.getTransaction(txid).getSize();
        for (String ancestorId : mempool.getDag().getAncestors(txid)) {
            Transaction ancestor = mempool.getTransaction(ancestorId);
            if (ancestor != null) {
                totalSize += ancestor.getSize();
            }
        }
        return totalSize;
    }

    public static int calculateDescendantSize(Mempool mempool, String txid) {
        if (!mempool.getTransactions().containsKey(txid)) {
            return 0;
        }

        int totalSize = mempool.getTransaction(txid).getSize();
        for (String descendantId : mempool.getDag().getDescendants(txid)) {
            Transaction descendant = mempool.getTransaction(descendantId);
            if (descendant != null) {
                totalSize += descendant.getSize();
            }
        }
        return totalSize;
    }
}
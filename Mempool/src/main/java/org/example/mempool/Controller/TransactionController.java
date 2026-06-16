package org.example.mempool.Controller;

import org.example.mempool.Model.Mempool.Transaction;
import org.example.mempool.Model.Mempool.TxInput;
import org.example.mempool.Model.Mempool.TxOutput;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class TransactionController {

    public Transaction parseTransactionFromJson(JSONObject json) {
        try {
            String txid = json.getString("txid");

            List<TxInput> inputs = new ArrayList<>();
            if (json.has("inputs")) {
                JSONArray inputsArray = json.getJSONArray("inputs");
                for (int i = 0; i < inputsArray.length(); i++) {
                    JSONObject inputJson = inputsArray.getJSONObject(i);
                    TxInput input = new TxInput();

                    if (inputJson.has("prevTxId")) {
                        input.setPrevTxId(inputJson.getString("prevTxId"));
                    }

                    if (inputJson.has("prevOutIndex")) {
                        input.setPrevOutIndex(inputJson.getInt("prevOutIndex"));
                    }

                    if (inputJson.has("publicKey")) {
                        input.setPublicKey(inputJson.getString("publicKey"));
                    }

                    if (inputJson.has("signature")) {
                        input.setSignature(inputJson.getString("signature"));
                    }

                    if (inputJson.has("value")) {
                        try {
                            input.setValue(inputJson.getDouble("value"));
                        } catch (Exception e) {
                            input.setValue(0.0);
                        }
                    } else {
                        input.setValue(0.0);
                    }

                    inputs.add(input);
                }
            }

            List<TxOutput> outputs = new ArrayList<>();
            if (json.has("outputs")) {
                JSONArray outputsArray = json.getJSONArray("outputs");
                for (int i = 0; i < outputsArray.length(); i++) {
                    JSONObject outputJson = outputsArray.getJSONObject(i);
                    TxOutput output = new TxOutput();

                    if (outputJson.has("value")) {
                        try {
                            output.setValue(outputJson.getDouble("value"));
                        } catch (Exception e) {
                            output.setValue(0.0);
                        }
                    } else {
                        output.setValue(0.0);
                    }

                    if (outputJson.has("publicKey")) {
                        output.setPublicKey(outputJson.getString("publicKey"));
                    } else {
                        output.setPublicKey("");
                    }

                    outputs.add(output);
                }
            }

            if (outputs.isEmpty()) {
                outputs.add(new TxOutput(0.0, ""));
            }

            Transaction transaction = new Transaction(txid, inputs, outputs);
            return transaction;

        } catch (Exception e) {
            System.err.println("Error parsing transaction JSON: " + e.getMessage());
            e.printStackTrace();
            throw new IllegalArgumentException("Invalid transaction JSON: " + e.getMessage(), e);
        }
    }

    public boolean validateTransactionFormat(JSONObject json) {
        try {
            if (!json.has("txid")) {
                System.out.println("DEBUG: Missing txid");
                return false;
            }

            String txid = json.getString("txid");
            if (txid == null || txid.trim().isEmpty()) {
                System.out.println("DEBUG: txid is empty");
                return false;
            }

            if (json.has("inputs")) {
                try {
                    JSONArray inputs = json.getJSONArray("inputs");
                    for (int i = 0; i < inputs.length(); i++) {
                        JSONObject input = inputs.getJSONObject(i);
                        if (!input.has("prevTxId")) {
                            System.out.println("DEBUG: Input missing prevTxId");
                            return false;
                        }
                    }
                } catch (Exception e) {
                    System.out.println("DEBUG: Inputs array error: " + e.getMessage());
                    return false;
                }
            }

            if (!json.has("outputs")) {
                System.out.println("DEBUG: Missing outputs");
                return false;
            }

            try {
                JSONArray outputs = json.getJSONArray("outputs");
                if (outputs.length() == 0) {
                    System.out.println("DEBUG: No outputs in array");
                    return false;
                }

                for (int i = 0; i < outputs.length(); i++) {
                    JSONObject output = outputs.getJSONObject(i);

                    if (!output.has("value")) {
                        System.out.println("DEBUG: Output missing value");
                        return false;
                    }

                    try {
                        double value = output.getDouble("value");
                        if (value < 0) {
                            System.out.println("DEBUG: Output value negative: " + value);
                            return false;
                        }
                    } catch (Exception e) {
                        System.out.println("DEBUG: Output value not a number");
                        return false;
                    }

                }
            } catch (Exception e) {
                System.out.println("DEBUG: Outputs array error: " + e.getMessage());
                return false;
            }

            System.out.println("DEBUG: Transaction validation PASSED: " + txid);
            return true;

        } catch (Exception e) {
            System.out.println("DEBUG: Validation exception: " + e.getMessage());
            return false;
        }
    }

    public JSONObject createTransactionResponse(Transaction tx, boolean success, String message) {
        JSONObject response = new JSONObject();
        response.put("success", success);
        response.put("txid", tx.getTxid());
        response.put("fee", tx.getFee());
        response.put("size", tx.getSize());
        response.put("message", message);
        return response;
    }

    public JSONObject createErrorResponse(String errorMessage) {
        JSONObject response = new JSONObject();
        response.put("success", false);
        response.put("error", errorMessage);
        return response;
    }
}
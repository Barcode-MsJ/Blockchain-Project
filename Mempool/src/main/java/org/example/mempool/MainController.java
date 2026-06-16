package org.example.mempool;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import org.example.mempool.Controller.BlockchainController;
import org.example.mempool.Controller.MempoolController;
import org.example.mempool.Model.Blockchain.Blockchain;
import org.example.mempool.Model.Mempool.Transaction;
import org.json.JSONObject;
import java.util.List;

public class MainController {

    @FXML private TableView<Transaction> mempoolTable;
    @FXML private TableColumn<Transaction, String> txidColumn;
    @FXML private TableColumn<Transaction, Double> feeColumn;
    @FXML private TableColumn<Transaction, Double> ancestorRateColumn;
    @FXML private TableColumn<Transaction, Integer> sizeColumn;

    @FXML private TextArea jsonInputArea;
    @FXML private TextArea outputArea;
    @FXML private Canvas dagCanvas;

    @FXML private Label blockHeightLabel;
    @FXML private Label difficultyLabel;
    @FXML private Label mempoolCountLabel;
    @FXML private Label mempoolSizeLabel;

    @FXML private TextField evictCountField;
    @FXML private TextField difficultyField;

    @FXML private ListView<String> transactionList;
    @FXML private ListView<String> blockList;

    private Blockchain blockchain;
    private BlockchainController blockchainController;
    private MempoolController mempoolController;

    private ObservableList<Transaction> mempoolData;


    @FXML
    public void initialize() {
        try {
            blockchain = new Blockchain();
            blockchainController = new BlockchainController(blockchain);
            mempoolController = blockchainController.getMempoolController();

            mempoolData = FXCollections.observableArrayList();
            mempoolTable.setItems(mempoolData);

            setupTableColumns();

            updateUI();
            drawDAG();

            outputArea.appendText("✅ Blockchain System initialized successfully!\n");
            outputArea.appendText("✅ Mempool ready for transactions.\n");
            outputArea.appendText("✅ Mining difficulty: " + blockchain.getDifficulty() + "\n");

        } catch (Exception e) {
            outputArea.appendText("❌ Initialization failed: " + e.getMessage() + "\n");
            e.printStackTrace();
        }
    }

    private void setupTableColumns() {
        txidColumn.setCellValueFactory(cellData ->
                javafx.beans.binding.Bindings.createStringBinding(
                        () -> {
                            String txid = cellData.getValue().getTxid();
                            return txid.length() > 16 ? txid.substring(0, 16) + "..." : txid;
                        }
                )
        );

        feeColumn.setCellValueFactory(cellData ->
                javafx.beans.binding.Bindings.createObjectBinding(
                        () -> cellData.getValue().getFee()
                )
        );

        ancestorRateColumn.setCellValueFactory(cellData ->
                javafx.beans.binding.Bindings.createObjectBinding(
                        () -> {
                            try {
                                return mempoolController.getMempool().getAncestorFeeRate(cellData.getValue().getTxid());
                            } catch (Exception e) {
                                return 0.0;
                            }
                        }
                )
        );

        sizeColumn.setCellValueFactory(cellData ->
                javafx.beans.binding.Bindings.createObjectBinding(
                        () -> cellData.getValue().getSize()
                )
        );
    }


    @FXML
    private void handleAddTransaction() {
        try {
            String jsonText = jsonInputArea.getText().trim();
            if (jsonText.isEmpty()) {
                showAlert("Input Error", "Please enter transaction JSON", Alert.AlertType.WARNING);
                return;
            }

            JSONObject json = new JSONObject(jsonText);

            JSONObject result = mempoolController.addTransaction(json);

            if (result.getBoolean("success")) {
                String txid = result.getString("txid");
                double fee = result.getDouble("fee");

                outputArea.appendText("✅ Transaction added: " + txid.substring(0, 16) + "...\n");
                outputArea.appendText("   Fee: " + fee + " BTC, Size: " + result.getInt("size") + " bytes\n");

                updateMempoolTable();
                updateUI();
                drawDAG();

                jsonInputArea.clear();

            } else {
                outputArea.appendText("❌ Failed to add transaction: " + result.getString("error") + "\n");
            }

        } catch (org.json.JSONException e) {
            outputArea.appendText("❌ Invalid JSON format: " + e.getMessage() + "\n");
        } catch (Exception e) {
            outputArea.appendText("❌ Error: " + e.getMessage() + "\n");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleMineBlock() {
        try {
            outputArea.appendText("⛏️ Starting mining process...\n");

            JSONObject result = blockchainController.mineBlock();

            if (result.has("header") && result.has("transactions")) {
                outputArea.appendText("✅ Block mined successfully!\n");

                String formattedJson = result.toString(2);
                outputArea.appendText(formattedJson + "\n");

                JSONObject header = result.getJSONObject("header");
                int txCount = result.getJSONArray("transactions").length();

                outputArea.appendText("📊 Summary:\n");
                outputArea.appendText("   Block hash: " + header.getString("blockHash") + "\n");
                outputArea.appendText("   Previous: " + header.getString("prevBlockHash") + "\n");
                outputArea.appendText("   Difficulty: " + header.getInt("difficulty") + "\n");
                outputArea.appendText("   Nonce: " + header.getLong("nonce") + "\n");
                outputArea.appendText("   Transactions: " + txCount + "\n");

            } else if (result.has("success") && !result.getBoolean("success")) {
                outputArea.appendText("❌ Mining failed: " + result.getString("error") + "\n");
            } else {
                outputArea.appendText("❌ Unexpected response format\n");
            }

            updateUI();
            updateMempoolTable();
            drawDAG();

        } catch (Exception e) {
            outputArea.appendText("❌ Mining error: " + e.getMessage() + "\n");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleEvictMempool() {
        try {
            String countText = evictCountField.getText().trim();
            if (countText.isEmpty()) {
                showAlert("Input Error", "Please enter eviction count", Alert.AlertType.WARNING);
                return;
            }

            int count = Integer.parseInt(countText);
            if (count <= 0) {
                showAlert("Input Error", "Count must be positive", Alert.AlertType.WARNING);
                return;
            }

            JSONObject result = mempoolController.evictMempool(count);

            if (result.getBoolean("success")) {
                int evictedCount = result.getInt("count");
                outputArea.appendText("🗑️ Evicted " + evictedCount + " transactions\n");

                if (evictedCount > 0) {
                    outputArea.appendText("Evicted transactions:\n");
                    for (Object txObj : result.getJSONArray("txs")) {
                        JSONObject tx = (JSONObject) txObj;
                        outputArea.appendText("   " + tx.getString("txid").substring(0, 16) + "...\n");
                    }
                }

                updateUI();
                updateMempoolTable();
                drawDAG();

                evictCountField.clear();

            } else {
                outputArea.appendText("❌ Eviction failed: " + result.getString("error") + "\n");
            }

        } catch (NumberFormatException e) {
            outputArea.appendText("❌ Please enter a valid number\n");
        } catch (Exception e) {
            outputArea.appendText("❌ Error: " + e.getMessage() + "\n");
        }
    }

    @FXML
    private void handleSetDifficulty() {
        try {
            String diffText = difficultyField.getText().trim();
            if (diffText.isEmpty()) {
                showAlert("Input Error", "Please enter difficulty", Alert.AlertType.WARNING);
                return;
            }

            int difficulty = Integer.parseInt(diffText);
            if (difficulty < 1 || difficulty > 32) {
                showAlert("Input Error", "Difficulty must be between 1 and 32", Alert.AlertType.WARNING);
                return;
            }

            JSONObject result = blockchainController.setDifficulty(difficulty);

            if (result.getBoolean("success")) {
                outputArea.appendText("⚙️ Difficulty set to " + difficulty + "\n");
                updateUI();
                difficultyField.clear();
            } else {
                outputArea.appendText("❌ Failed to set difficulty: " + result.getString("error") + "\n");
            }

        } catch (NumberFormatException e) {
            outputArea.appendText("❌ Please enter a valid number\n");
        } catch (Exception e) {
            outputArea.appendText("❌ Error: " + e.getMessage() + "\n");
        }
    }

    @FXML
    private void handleClearMempool() {
        try {
            JSONObject result = mempoolController.clearMempool();

            if (result.getBoolean("success")) {
                outputArea.appendText("🧹 Mempool cleared\n");
                updateUI();
                updateMempoolTable();
                drawDAG();
            } else {
                outputArea.appendText("❌ Failed to clear mempool: " + result.getString("error") + "\n");
            }

        } catch (Exception e) {
            outputArea.appendText("❌ Error: " + e.getMessage() + "\n");
        }
    }

    @FXML
    private void handleShowBlockchainStatus() {
        try {
            JSONObject result = blockchainController.getBlockchainStatus();

            if (result.getBoolean("success")) {
                JSONObject status = result.getJSONObject("status");
                outputArea.appendText("\n=== Blockchain Status ===\n");
                outputArea.appendText("Height: " + status.getInt("height") + "\n");
                outputArea.appendText("Total blocks: " + status.getInt("blockCount") + "\n");
                outputArea.appendText("Difficulty: " + status.getInt("difficulty") + "\n");
                outputArea.appendText("Total fees: " + status.getDouble("totalFees") + " BTC\n");
                outputArea.appendText("Valid: " + (status.getBoolean("isValid") ? "✅ Yes" : "❌ No") + "\n");
                outputArea.appendText("Last block: " +
                        status.getString("lastBlockHash").substring(0, 16) + "...\n");
                outputArea.appendText("========================\n");
            }

        } catch (Exception e) {
            outputArea.appendText("❌ Error getting blockchain status: " + e.getMessage() + "\n");
        }
    }

    @FXML
    private void handleValidateBlockchain() {
        try {
            JSONObject result = blockchainController.validateBlockchain();

            if (result.getBoolean("success")) {
                boolean isValid = result.getBoolean("isValid");
                String message = result.getString("message");

                if (isValid) {
                    outputArea.appendText("✅ " + message + "\n");
                } else {
                    outputArea.appendText("❌ " + message + "\n");
                }
            }

        } catch (Exception e) {
            outputArea.appendText("❌ Validation error: " + e.getMessage() + "\n");
        }
    }


    private void updateUI() {
        try {
            blockHeightLabel.setText("Height: " + blockchain.getHeight());
            difficultyLabel.setText("Difficulty: " + blockchain.getDifficulty());

            int mempoolCount = mempoolController.getMempool().getTransactionCount();
            int mempoolSize = mempoolController.getMempool().getCurrentSizeBytes();

            mempoolCountLabel.setText("Transactions: " + mempoolCount);
            mempoolSizeLabel.setText("Size: " + mempoolSize + " bytes");

            updateTransactionList();
            updateBlockList();

        } catch (Exception e) {
            System.err.println("Error updating UI: " + e.getMessage());
        }
    }

    private void updateMempoolTable() {
        try {
            mempoolData.clear();
            List<Transaction> transactions = mempoolController.getMempool().getTopologicalOrder();
            mempoolData.addAll(transactions);
        } catch (Exception e) {
            System.err.println("Error updating mempool table: " + e.getMessage());
        }
    }

    private void updateTransactionList() {
        try {
            transactionList.getItems().clear();
            List<Transaction> transactions = mempoolController.getMempool().getTopologicalOrder();

            for (Transaction tx : transactions) {
                String display = String.format("%s - Fee: %.4f - Size: %d",
                        tx.getTxid().substring(0, 12),
                        tx.getFee(),
                        tx.getSize()
                );
                transactionList.getItems().add(display);
            }
        } catch (Exception e) {
            System.err.println("Error updating transaction list: " + e.getMessage());
        }
    }

    private void updateBlockList() {
        try {
            blockList.getItems().clear();

            for (int i = 0; i < blockchain.getBlockCount(); i++) {
                String blockHash = blockchain.getBlockByHeight(i).getHash();
                String display = String.format("Block %d - %s",
                        i,
                        blockHash.substring(0, 12) + "..."
                );
                blockList.getItems().add(display);
            }
        } catch (Exception e) {
            System.err.println("Error updating block list: " + e.getMessage());
        }
    }

    private void drawDAG() {
        try {
            GraphicsContext gc = dagCanvas.getGraphicsContext2D();
            gc.clearRect(0, 0, dagCanvas.getWidth(), dagCanvas.getHeight());

            gc.setFill(Color.WHITE);
            gc.fillRect(0, 0, dagCanvas.getWidth(), dagCanvas.getHeight());

            gc.setStroke(Color.LIGHTGRAY);
            gc.setLineWidth(1);
            gc.strokeRect(0, 0, dagCanvas.getWidth(), dagCanvas.getHeight());

            gc.setFill(Color.BLACK);
            gc.fillText("DAG Visualization", 10, 20);

            int txCount = mempoolController.getMempool().getTransactionCount();
            gc.fillText("Transactions: " + txCount, 10, 40);

            if (txCount > 0) {
                drawSimpleDAG(gc, txCount);
            }

        } catch (Exception e) {
            System.err.println("Error drawing DAG: " + e.getMessage());
        }
    }

    private void drawSimpleDAG(GraphicsContext gc, int txCount) {
        double centerX = dagCanvas.getWidth() / 2;
        double centerY = dagCanvas.getHeight() / 2;
        double radius = Math.min(dagCanvas.getWidth(), dagCanvas.getHeight()) / 3;

        gc.setFill(Color.rgb(52, 152, 219));
        for (int i = 0; i < Math.min(txCount, 10); i++) {
            double angle = 2 * Math.PI * i / Math.min(txCount, 10);
            double x = centerX + radius * Math.cos(angle);
            double y = centerY + radius * Math.sin(angle);

            gc.fillOval(x - 15, y - 15, 30, 30);

            gc.setFill(Color.WHITE);
            gc.fillText(String.valueOf(i + 1), x - 5, y + 5);
            gc.setFill(Color.rgb(52, 152, 219));
        }
    }


    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void handleLoadSampleJson() {
        String sampleJson =
                "{\n" +
                        "  \"txid\": \"sample1234567890abcdef1234567890abcdef1234567890abcdef1234567890\",\n" +
                        "  \"inputs\": [\n" +
                        "    {\n" +
                        "      \"prevTxId\": \"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\",\n" +
                        "      \"prevOutIndex\": 0,\n" +
                        "      \"publicKey\": \"02aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\",\n" +
                        "      \"signature\": \"30440220aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\",\n" +
                        "      \"value\": 10.0\n" +
                        "    }\n" +
                        "  ],\n" +
                        "  \"outputs\": [\n" +
                        "    { \"value\": 9.9, \"publicKey\": \"02bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb\" }\n" +
                        "  ]\n" +
                        "}";

        jsonInputArea.setText(sampleJson);
        outputArea.appendText("✓ Sample JSON loaded\n");
    }

    @FXML
    private void handleClearJsonInput() {
        jsonInputArea.clear();
        outputArea.appendText("✓ Input cleared\n");
    }

    @FXML
    private void handleExit() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Exit");
        alert.setHeaderText("Exit Application");
        alert.setContentText("Are you sure you want to exit?");

        if (alert.showAndWait().get() == ButtonType.OK) {
            System.exit(0);
        }
    }

    @FXML
    private void handleAbout() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("About");
        alert.setHeaderText("Blockchain System - Final Project");
        alert.setContentText(
                "📚 Data Structures Course - Fall 1404-05\n" +
                        "🏛️ University of Isfahan - Dr. Ramazani\n" +
                        "\n" +
                        "💻 Project: Blockchain Miner System\n" +
                        "\n" +
                        "✨ Features:\n" +
                        "• Mempool with DAG structure\n" +
                        "• Fee rate trees (ancestor/descendant)\n" +
                        "• Greedy transaction selection\n" +
                        "• Proof of Work mining\n" +
                        "• Merkle tree implementation\n" +
                        "\n" +
                        "👨‍💻 Developers: [Your Name Here]\n" +
                        "\n" +
                        "📅 " + java.time.LocalDate.now()
        );

        alert.showAndWait();
    }

    @FXML
    private void handleRefreshUI() {
        updateUI();
        updateMempoolTable();
        drawDAG();
        outputArea.appendText("✓ UI refreshed\n");
    }


    public Blockchain getBlockchain() {
        return blockchain;
    }

    public BlockchainController getBlockchainController() {
        return blockchainController;
    }

    public MempoolController getMempoolController() {
        return mempoolController;
    }
}